package com.example.data.sync

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.security.BluetoothSyncCrypto
import com.example.security.SecurityValidators
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.UUID

data class BluetoothPeerDevice(
    val name: String,
    val address: String,
    val isBonded: Boolean,
)

data class PendingIncomingSyncRequest(
    val peerDeviceName: String,
    val peerAddress: String,
    val sourceMapName: String,
    val sourceStoreCode: String,
    val itemCount: Int,
    val includeFloorplan: Boolean,
    val mergeMode: CatalogSyncMode,
    val hmacVerified: Boolean,
)

data class BluetoothSyncUiState(
    val isBluetoothSupported: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val hasRequiredPermissions: Boolean = false,
    val localDeviceName: String = "BayRoute Device",
    val pairedDevices: List<BluetoothPeerDevice> = emptyList(),
    val discoveredDevices: List<BluetoothPeerDevice> = emptyList(),
    val isDiscovering: Boolean = false,
    val isHosting: Boolean = false,
    val hostingPin: String = "",
    val failedPinAttempts: Int = 0,
    val isTransferring: Boolean = false,
    val pendingIncomingRequest: PendingIncomingSyncRequest? = null,
    val statusMessage: String? = null,
    val lastError: String? = null,
    val lastSummary: BluetoothSyncSummary? = null,
)

class BluetoothCatalogSyncManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    companion object {
        private const val SERVICE_NAME = "BayRouteEncryptedCatalogSync"
        val SERVICE_UUID: UUID = UUID.fromString("6d2f8b20-4c9a-4e2c-9a67-3e72b90c41a1")
        private const val MAX_CONTROL_FRAME_BYTES = 128 * 1024
        private const val APPROVAL_TIMEOUT_MS = 60_000L
        private const val MAX_FAILED_PIN_ATTEMPTS = 3

        fun requiredConnectPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                    android.Manifest.permission.BLUETOOTH_ADVERTISE,
                )
            } else {
                arrayOf(
                    android.Manifest.permission.BLUETOOTH,
                    android.Manifest.permission.BLUETOOTH_ADMIN,
                )
            }
        }

        fun requiredDiscoveryPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                    android.Manifest.permission.BLUETOOTH_ADVERTISE,
                )
            } else {
                arrayOf(
                    android.Manifest.permission.BLUETOOTH,
                    android.Manifest.permission.BLUETOOTH_ADMIN,
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                )
            }
        }
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow(BluetoothSyncUiState())
    val state: StateFlow<BluetoothSyncUiState> = _state.asStateFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var serverJob: Job? = null
    private var discoveryReceiverRegistered = false
    private var pendingApprovalDeferred: CompletableDeferred<Boolean>? = null

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasConnectPermission()) {
                        val addr = device.address.orEmpty()
                        if (!SecurityValidators.isValidBluetoothAddress(addr)) return
                        val peer = BluetoothPeerDevice(
                            name = SecurityValidators.sanitizeTextField(
                                device.name ?: "Nearby Device ($addr)",
                                64,
                            ),
                            address = addr,
                            isBonded = device.bondState == BluetoothDevice.BOND_BONDED,
                        )
                        val existing = _state.value.discoveredDevices
                        if (existing.none { it.address.equals(addr, ignoreCase = true) }) {
                            _state.value = _state.value.copy(
                                discoveredDevices = existing + peer,
                            )
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _state.value = _state.value.copy(isDiscovering = false)
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshStatus()
                }
            }
        }
    }

    fun hasConnectPermission(): Boolean {
        return requiredConnectPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasDiscoveryPermission(): Boolean {
        return requiredDiscoveryPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        val btAdapter = adapter
        if (btAdapter == null) {
            _state.value = _state.value.copy(
                isBluetoothSupported = false,
                isBluetoothEnabled = false,
                hasRequiredPermissions = false,
                pairedDevices = emptyList(),
            )
            return
        }
        val canConnect = hasConnectPermission()
        val paired = if (canConnect && btAdapter.isEnabled) {
            runCatching {
                btAdapter.bondedDevices.orEmpty()
                    .filter { SecurityValidators.isValidBluetoothAddress(it.address.orEmpty()) }
                    .map { dev ->
                        BluetoothPeerDevice(
                            name = SecurityValidators.sanitizeTextField(dev.name ?: dev.address, 64),
                            address = dev.address,
                            isBonded = true,
                        )
                    }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val localName = if (canConnect) {
            runCatching { SecurityValidators.sanitizeTextField(btAdapter.name ?: "BayRoute Device", 64) }
                .getOrDefault("BayRoute Device")
        } else {
            "BayRoute Device"
        }

        _state.value = _state.value.copy(
            isBluetoothSupported = true,
            isBluetoothEnabled = btAdapter.isEnabled,
            hasRequiredPermissions = canConnect,
            localDeviceName = localName,
            pairedDevices = paired,
        )
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        refreshStatus()
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled) {
            _state.value = _state.value.copy(lastError = "Turn on Bluetooth before scanning nearby devices.")
            return
        }
        if (!hasDiscoveryPermission()) {
            _state.value = _state.value.copy(lastError = "Bluetooth permission is required to scan nearby devices.")
            return
        }
        ensureReceiverRegistered()
        if (btAdapter.isDiscovering) {
            btAdapter.cancelDiscovery()
        }
        val started = runCatching { btAdapter.startDiscovery() }.getOrDefault(false)
        _state.value = _state.value.copy(
            isDiscovering = started,
            discoveredDevices = emptyList(),
            lastError = if (started) null else "Could not start nearby Bluetooth discovery.",
            statusMessage = if (started) "Scanning nearby Bluetooth devices..." else null,
        )
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (hasDiscoveryPermission()) {
            runCatching {
                if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
            }
        }
        _state.value = _state.value.copy(isDiscovering = false)
    }

    private fun ensureReceiverRegistered() {
        if (discoveryReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            discoveryReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        discoveryReceiverRegistered = true
    }

    fun approveIncomingSync(approved: Boolean) {
        pendingApprovalDeferred?.complete(approved)
        _state.value = _state.value.copy(pendingIncomingRequest = null)
    }

    fun rotateHostingPin() {
        if (!_state.value.isHosting) return
        val nextPin = BluetoothSyncCrypto.generateSixDigitPin()
        _state.value = _state.value.copy(
            hostingPin = nextPin,
            failedPinAttempts = 0,
            statusMessage = "Security code rotated. Share $nextPin with sender.",
            lastError = null,
        )
    }

    @SuppressLint("MissingPermission")
    fun startHosting(
        hostMapName: String,
        hostStoreCode: String,
        requireApproval: Boolean,
        onApplyVerifiedIncoming: suspend (
            peerName: String,
            payload: BluetoothSyncPayload,
        ) -> Pair<BluetoothSyncSummary, BluetoothSyncPayload?>,
    ) {
        refreshStatus()
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            _state.value = _state.value.copy(lastError = "Turn on Bluetooth to listen for catalog syncs.")
            return
        }
        if (!hasConnectPermission()) {
            _state.value = _state.value.copy(lastError = "Grant Bluetooth permissions to accept encrypted syncs.")
            return
        }

        stopHosting()
        val sessionPin = BluetoothSyncCrypto.generateSixDigitPin()
        _state.value = _state.value.copy(
            isHosting = true,
            hostingPin = sessionPin,
            failedPinAttempts = 0,
            lastError = null,
            statusMessage = "Listening on encrypted Bluetooth RFCOMM. Share code $sessionPin with your coworker.",
        )

        serverJob = scope.launch(Dispatchers.IO) {
            var listener: BluetoothServerSocket? = null
            try {
                // Uses listenUsingRfcommWithServiceRecord (enforces link-layer encryption & pairing)
                listener = btAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                serverSocket = listener

                while (isActive) {
                    val socket: BluetoothSocket = try {
                        listener.accept()
                    } catch (_: IOException) {
                        break
                    }

                    handleHostConnection(
                        socket = socket,
                        btAdapter = btAdapter,
                        hostMapName = hostMapName,
                        hostStoreCode = hostStoreCode,
                        requireApproval = requireApproval,
                        onApplyVerifiedIncoming = onApplyVerifiedIncoming,
                    )
                }
            } catch (err: Exception) {
                if (isActive) {
                    _state.value = _state.value.copy(
                        isHosting = false,
                        hostingPin = "",
                        lastError = SecurityValidators.redactSensitive(err.message),
                    )
                }
            } finally {
                runCatching { listener?.close() }
                if (serverSocket == listener) serverSocket = null
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun handleHostConnection(
        socket: BluetoothSocket,
        btAdapter: BluetoothAdapter,
        hostMapName: String,
        hostStoreCode: String,
        requireApproval: Boolean,
        onApplyVerifiedIncoming: suspend (
            peerName: String,
            payload: BluetoothSyncPayload,
        ) -> Pair<BluetoothSyncSummary, BluetoothSyncPayload?>,
    ) {
        val peerAddress = socket.remoteDevice?.address.orEmpty()
        val peerName = runCatching {
            SecurityValidators.sanitizeTextField(
                socket.remoteDevice?.name ?: "Coworker Device",
                64,
            )
        }.getOrDefault("Coworker Device")

        try {
            socket.use { activeSocket ->
                val input = DataInputStream(activeSocket.inputStream)
                val output = DataOutputStream(activeSocket.outputStream)

                val currentPin = _state.value.hostingPin
                val hostNonceHex = BluetoothSyncCrypto.generateNonceHex()
                val localDeviceName = runCatching {
                    SecurityValidators.sanitizeTextField(btAdapter.name ?: "BayRoute Host", 64)
                }.getOrDefault("BayRoute Host")

                val challenge = HandshakeChallenge(
                    protocolVersion = 1,
                    hostNonceHex = hostNonceHex,
                    hostDeviceName = localDeviceName,
                    hostMapName = hostMapName,
                    hostStoreCode = hostStoreCode,
                )
                writeFrame(output, CatalogSyncCodec.encodeFrameJson(challenge))

                val helloBytes = readFrame(input, MAX_CONTROL_FRAME_BYTES)
                val hello = CatalogSyncCodec.decodeHello(helloBytes)

                if (hello.protocolVersion != 1 || hello.clientNonceHex.length < 16) {
                    writeFrame(
                        output,
                        CatalogSyncCodec.encodeAck(HandshakeAck(false, "Incompatible sync protocol")),
                    )
                    return
                }

                val sessionKey = BluetoothSyncCrypto.deriveSessionKey(
                    pin = currentPin,
                    hostNonceHex = hostNonceHex,
                    clientNonceHex = hello.clientNonceHex,
                )
                val expectedClientInput = CatalogSyncCodec.handshakeSignatureInput(
                    roleTag = "CLIENT",
                    hostNonceHex = hostNonceHex,
                    clientNonceHex = hello.clientNonceHex,
                    mapName = hello.mapName,
                    storeCode = hello.storeCode,
                )

                if (!BluetoothSyncCrypto.verifyHmacHex(sessionKey, expectedClientInput, hello.clientHmacHex)) {
                    val attempts = _state.value.failedPinAttempts + 1
                    val rotated = attempts >= MAX_FAILED_PIN_ATTEMPTS
                    val nextPin = if (rotated) BluetoothSyncCrypto.generateSixDigitPin() else currentPin
                    _state.value = _state.value.copy(
                        failedPinAttempts = if (rotated) 0 else attempts,
                        hostingPin = nextPin,
                        lastError = if (rotated) {
                            "3 invalid security code attempts from $peerName. PIN rotated to $nextPin."
                        } else {
                            "Rejected $peerName: invalid 6-digit security code ($attempts/$MAX_FAILED_PIN_ATTEMPTS)."
                        },
                    )
                    writeFrame(
                        output,
                        CatalogSyncCodec.encodeAck(
                            HandshakeAck(false, "Invalid 6-digit security code"),
                        ),
                    )
                    return
                }

                // Mutual authentication: prove host also knows PIN
                val hostSigInput = CatalogSyncCodec.handshakeSignatureInput(
                    roleTag = "HOST",
                    hostNonceHex = hostNonceHex,
                    clientNonceHex = hello.clientNonceHex,
                    mapName = hostMapName,
                    storeCode = hostStoreCode,
                )
                val hostHmac = BluetoothSyncCrypto.computeHmacHex(sessionKey, hostSigInput)
                writeFrame(output, CatalogSyncCodec.encodeAck(HandshakeAck(true, null, hostHmac)))

                _state.value = _state.value.copy(
                    isTransferring = true,
                    failedPinAttempts = 0,
                    statusMessage = "Receiving encrypted catalog from $peerName...",
                    lastError = null,
                )

                val envelopeBytes = readFrame(input, SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES + 64 * 1024)
                val envelope = CatalogSyncCodec.decodeEnvelope(envelopeBytes)
                val payload = CatalogSyncCodec.verifyAndDecodePayload(envelope, sessionKey)

                val mode = CatalogSyncMode.entries.firstOrNull { it.name == payload.mergeMode }
                    ?: CatalogSyncMode.SMART_MERGE

                val approved = if (requireApproval) {
                    val deferred = CompletableDeferred<Boolean>()
                    pendingApprovalDeferred = deferred
                    _state.value = _state.value.copy(
                        pendingIncomingRequest = PendingIncomingSyncRequest(
                            peerDeviceName = payload.senderDeviceName.ifBlank { peerName },
                            peerAddress = peerAddress,
                            sourceMapName = payload.mapName,
                            sourceStoreCode = payload.storeCode,
                            itemCount = payload.items.size,
                            includeFloorplan = payload.includeFloorplan,
                            mergeMode = mode,
                            hmacVerified = true,
                        ),
                    )
                    val userChoice = withTimeoutOrNull(APPROVAL_TIMEOUT_MS) { deferred.await() } ?: false
                    pendingApprovalDeferred = null
                    _state.value = _state.value.copy(pendingIncomingRequest = null)
                    userChoice
                } else {
                    true
                }

                if (!approved) {
                    writeFrame(
                        output,
                        CatalogSyncCodec.encodeCompletion(
                            SyncCompletionAck(
                                accepted = false,
                                summaryMessage = "Transfer declined by receiving device",
                            ),
                        ),
                    )
                    _state.value = _state.value.copy(
                        isTransferring = false,
                        statusMessage = "Declined incoming sync from $peerName",
                    )
                    return
                }

                val (summary, returnPayload) = onApplyVerifiedIncoming(peerName, payload)
                var returnJson: String? = null
                var returnSha: String? = null
                var returnHmac: String? = null
                if (returnPayload != null) {
                    val returnEnvelope = CatalogSyncCodec.signPayload(returnPayload, sessionKey)
                    returnJson = returnEnvelope.payloadJson
                    returnSha = returnEnvelope.payloadSha256Hex
                    returnHmac = returnEnvelope.payloadHmacHex
                }

                writeFrame(
                    output,
                    CatalogSyncCodec.encodeCompletion(
                        SyncCompletionAck(
                            accepted = true,
                            summaryMessage = "Synced ${summary.mergedTotalCount} catalog items",
                            mergedTotalCount = summary.mergedTotalCount,
                            updatedLocalCount = summary.receivedCount,
                            returnPayloadJson = returnJson,
                            returnSha256Hex = returnSha,
                            returnHmacHex = returnHmac,
                        ),
                    ),
                )

                _state.value = _state.value.copy(
                    isTransferring = false,
                    lastSummary = summary,
                    statusMessage = "Verified Bluetooth sync with $peerName (${summary.mergedTotalCount} items)",
                    lastError = null,
                )
            }
        } catch (err: Exception) {
            pendingApprovalDeferred?.cancel()
            pendingApprovalDeferred = null
            _state.value = _state.value.copy(
                isTransferring = false,
                pendingIncomingRequest = null,
                lastError = SecurityValidators.redactSensitive(err.message),
            )
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectAndSyncWithPeer(
        peerAddress: String,
        pairingPin: String,
        localMapName: String,
        localStoreCode: String,
        payload: BluetoothSyncPayload,
        onApplyReturnPayload: suspend (peerName: String, returned: BluetoothSyncPayload) -> Unit,
    ): Result<BluetoothSyncSummary> = withContext(Dispatchers.IO) {
        val btAdapter = adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth hardware not available"))
        if (!btAdapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Enable Bluetooth first"))
        }
        if (!hasConnectPermission()) {
            return@withContext Result.failure(IllegalStateException("Bluetooth Connect permission required"))
        }
        if (!SecurityValidators.isValidBluetoothAddress(peerAddress)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Bluetooth device address"))
        }
        val cleanPin = SecurityValidators.normalizePairingPin(pairingPin)
        if (!SecurityValidators.isValidPairingPin(cleanPin)) {
            return@withContext Result.failure(IllegalArgumentException("Enter the 6-digit security code shown on the coworker's screen"))
        }

        stopDiscovery()
        _state.value = _state.value.copy(
            isTransferring = true,
            lastError = null,
            statusMessage = "Connecting over encrypted Bluetooth...",
        )

        var socket: BluetoothSocket? = null
        return@withContext runCatching {
            val device = btAdapter.getRemoteDevice(peerAddress)
            val peerDisplayName = SecurityValidators.sanitizeTextField(device.name ?: peerAddress, 64)
            socket = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
            val activeSocket = socket!!
            activeSocket.connect()

            val input = DataInputStream(activeSocket.inputStream)
            val output = DataOutputStream(activeSocket.outputStream)

            val challenge = CatalogSyncCodec.decodeChallenge(readFrame(input, MAX_CONTROL_FRAME_BYTES))
            if (challenge.protocolVersion != 1 || challenge.hostNonceHex.length < 16) {
                error("Peer is running an incompatible BayRoute sync version")
            }

            val clientNonceHex = BluetoothSyncCrypto.generateNonceHex()
            val sessionKey = BluetoothSyncCrypto.deriveSessionKey(
                pin = cleanPin,
                hostNonceHex = challenge.hostNonceHex,
                clientNonceHex = clientNonceHex,
            )

            val clientSigInput = CatalogSyncCodec.handshakeSignatureInput(
                roleTag = "CLIENT",
                hostNonceHex = challenge.hostNonceHex,
                clientNonceHex = clientNonceHex,
                mapName = localMapName,
                storeCode = localStoreCode,
            )
            val clientHmac = BluetoothSyncCrypto.computeHmacHex(sessionKey, clientSigInput)

            val localDeviceName = SecurityValidators.sanitizeTextField(
                runCatching { btAdapter.name }.getOrNull() ?: "BayRoute Sender",
                64,
            )
            val hello = HandshakeHello(
                protocolVersion = 1,
                clientNonceHex = clientNonceHex,
                clientDeviceName = localDeviceName,
                mapName = localMapName,
                storeCode = localStoreCode,
                itemCount = payload.items.size,
                includeFloorplan = payload.includeFloorplan,
                mergeMode = payload.mergeMode,
                clientHmacHex = clientHmac,
            )
            writeFrame(output, CatalogSyncCodec.encodeHello(hello))

            val ack = CatalogSyncCodec.decodeAck(readFrame(input, MAX_CONTROL_FRAME_BYTES))
            if (!ack.accepted) {
                error(ack.errorMessage ?: "Peer rejected security code")
            }

            // Verify peer also proved knowledge of the 6-digit PIN
            val expectedHostSig = CatalogSyncCodec.handshakeSignatureInput(
                roleTag = "HOST",
                hostNonceHex = challenge.hostNonceHex,
                clientNonceHex = clientNonceHex,
                mapName = challenge.hostMapName,
                storeCode = challenge.hostStoreCode,
            )
            require(BluetoothSyncCrypto.verifyHmacHex(sessionKey, expectedHostSig, ack.hostHmacHex)) {
                "Peer authentication verification failed"
            }

            _state.value = _state.value.copy(
                statusMessage = "Sending ${payload.items.size} signed items to $peerDisplayName...",
            )

            val envelope = CatalogSyncCodec.signPayload(payload, sessionKey)
            writeFrame(output, CatalogSyncCodec.encodeEnvelope(envelope))

            val completion = CatalogSyncCodec.decodeCompletion(
                readFrame(input, SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES + 64 * 1024),
            )
            if (!completion.accepted) {
                error(completion.summaryMessage)
            }

            val returned = CatalogSyncCodec.verifyAndDecodeReturnPayload(completion, sessionKey)
            var receivedCount = 0
            if (returned != null) {
                receivedCount = returned.items.size
                onApplyReturnPayload(peerDisplayName, returned)
            }

            val summary = BluetoothSyncSummary(
                peerName = peerDisplayName,
                sentCount = payload.items.size,
                receivedCount = receivedCount,
                mergedTotalCount = completion.mergedTotalCount.coerceAtLeast(payload.items.size),
                floorplanUpdated = returned?.includeFloorplan == true,
                syncedAt = System.currentTimeMillis(),
            )
            _state.value = _state.value.copy(
                isTransferring = false,
                lastSummary = summary,
                statusMessage = "Synced ${summary.mergedTotalCount} items with $peerDisplayName",
                lastError = null,
            )
            summary
        }.onFailure { err ->
            _state.value = _state.value.copy(
                isTransferring = false,
                lastError = SecurityValidators.redactSensitive(err.message),
            )
        }.also {
            runCatching { socket?.close() }
        }
    }

    fun stopHosting() {
        pendingApprovalDeferred?.cancel()
        pendingApprovalDeferred = null
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = _state.value.copy(
            isHosting = false,
            hostingPin = "",
            pendingIncomingRequest = null,
            statusMessage = null,
        )
    }

    fun dispose() {
        stopDiscovery()
        stopHosting()
        if (discoveryReceiverRegistered) {
            runCatching { context.unregisterReceiver(discoveryReceiver) }
            discoveryReceiverRegistered = false
        }
    }

    private fun writeFrame(output: DataOutputStream, bytes: ByteArray) {
        require(bytes.size <= SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES + 64 * 1024) {
            "Outgoing frame exceeds safety limit"
        }
        output.writeInt(bytes.size)
        output.write(bytes)
        output.flush()
    }

    private fun readFrame(input: DataInputStream, maxBytes: Int): ByteArray {
        val length = input.readInt()
        require(length in 1..maxBytes) {
            "Rejected out-of-bounds Bluetooth frame length ($length bytes)"
        }
        val buffer = ByteArray(length)
        input.readFully(buffer)
        return buffer
    }
}
