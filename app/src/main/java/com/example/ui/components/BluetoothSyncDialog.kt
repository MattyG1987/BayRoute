package com.example.ui.components

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseMapEntity
import com.example.data.sync.BluetoothCatalogSyncManager
import com.example.data.sync.BluetoothPeerDevice
import com.example.data.sync.BluetoothSyncUiState
import com.example.data.sync.CatalogSyncMode
import com.example.data.sync.PendingIncomingSyncRequest
import com.example.security.SecurityValidators
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.ReturnEmeraldBgLight
import java.text.DateFormat
import java.util.Date

@Composable
fun BluetoothSyncDialog(
    map: WarehouseMapEntity,
    itemCount: Int,
    syncState: BluetoothSyncUiState,
    defaultIncludeFloorplan: Boolean,
    onDismiss: () -> Unit,
    onRefreshStatus: () -> Unit,
    onStartHosting: (Long) -> Unit,
    onStopHosting: () -> Unit,
    onRotatePin: () -> Unit,
    onApproveIncoming: (Boolean) -> Unit,
    onConnectAndSync: (
        mapId: Long,
        peerAddress: String,
        pairingPin: String,
        mode: CatalogSyncMode,
        includeFloorplan: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedPeer by remember { mutableStateOf<BluetoothPeerDevice?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(CatalogSyncMode.SMART_MERGE) }
    var includeFloorplan by remember(defaultIncludeFloorplan) { mutableStateOf(defaultIncludeFloorplan) }

    val connectPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onRefreshStatus()
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshStatus()
    }

    LaunchedEffect(Unit) {
        onRefreshStatus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 540.dp)
            .testTag("bluetooth_sync_dialog"),
        icon = {
            Icon(
                imageVector = if (syncState.isHosting || syncState.isTransferring) {
                    Icons.Rounded.BluetoothConnected
                } else {
                    Icons.Rounded.Bluetooth
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Column {
                Text("Bluetooth Sync")
                Text(
                    text = "${map.name} • $itemCount items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = ReturnEmeraldBgLight.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ReturnEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = ReturnEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Offline encrypted sync • 6-digit one-time code",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                map.lastBluetoothSyncAt?.let { syncedMs ->
                    Text(
                        text = "Last sync: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(syncedMs))}" +
                            if (!map.lastSyncedPeerName.isNullOrBlank()) " (${map.lastSyncedPeerName})" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = ReturnEmerald,
                    )
                }

                if (!syncState.isBluetoothSupported) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Bluetooth unavailable. Use XML export/import in Floor Maps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    if (!syncState.hasRequiredPermissions) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Bluetooth Access Needed", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Needed to connect to paired devices offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        connectPermissionLauncher.launch(
                                            BluetoothCatalogSyncManager.requiredConnectPermissions(),
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bluetooth_grant_permission_button"),
                                ) {
                                    Text("Allow Bluetooth")
                                }
                            }
                        }
                    } else if (!syncState.isBluetoothEnabled) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Bluetooth Off", style = MaterialTheme.typography.titleSmall)
                                Button(
                                    onClick = {
                                        enableBluetoothLauncher.launch(
                                            Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Turn On Bluetooth")
                                }
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("bt_mode_host_tab"),
                        ) {
                            Text("Receive")
                        }
                        SegmentedButton(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("bt_mode_send_tab"),
                        ) {
                            Text("Send")
                        }
                    }

                    if (activeTab == 0) {
                        Text(
                            text = "Pair phones once in Android Bluetooth settings, then share this 6-digit code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (syncState.isHosting) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text("Sync Code", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val formattedPin = if (syncState.hostingPin.length == 6) {
                                            "${syncState.hostingPin.substring(0, 3)} ${syncState.hostingPin.substring(3)}"
                                        } else {
                                            syncState.hostingPin
                                        }
                                        Text(
                                            text = formattedPin,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.testTag("bt_hosting_pin_text"),
                                        )
                                        IconButton(onClick = onRotatePin) {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = "New code",
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${syncState.localDeviceName} • ${map.storeCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("BT Settings", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = onStopHosting,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                                    modifier = Modifier.testTag("bt_stop_listening_button"),
                                ) {
                                    Text("Stop")
                                }
                            }
                        } else {
                            Button(
                                onClick = { onStartHosting(map.id) },
                                enabled = syncState.hasRequiredPermissions && syncState.isBluetoothEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bt_start_listening_button"),
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Listening")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Paired Devices",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                    }
                                },
                                modifier = Modifier.testTag("bt_open_settings_button"),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pair Device")
                            }
                        }

                        if (syncState.pairedDevices.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No paired devices yet. Tap Pair Device, then reopen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                syncState.pairedDevices.forEach { peer ->
                                    val isSelected = selectedPeer?.address.equals(peer.address, ignoreCase = true)
                                    Surface(
                                        onClick = { selectedPeer = peer },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = peer.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = peer.address,
                                                    style = MonoCodeStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected device",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CatalogSyncMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = { selectedMode = mode },
                                    label = { Text(mode.label) },
                                )
                            }
                        }
                        Text(
                            text = selectedMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Include floorplan layout", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = includeFloorplan,
                                onCheckedChange = { includeFloorplan = it },
                            )
                        }

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = SecurityValidators.normalizePairingPin(it) },
                            label = { Text("6-Digit Code") },
                            placeholder = { Text("482915") },
                            singleLine = true,
                            textStyle = MonoCodeStyle,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bluetooth_pin_input"),
                        )

                        Button(
                            onClick = {
                                val target = selectedPeer ?: return@Button
                                onConnectAndSync(
                                    map.id,
                                    target.address,
                                    pinInput,
                                    selectedMode,
                                    includeFloorplan,
                                )
                            },
                            enabled = !syncState.isTransferring &&
                                syncState.hasRequiredPermissions &&
                                syncState.isBluetoothEnabled &&
                                selectedPeer != null &&
                                SecurityValidators.isValidPairingPin(pinInput),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bluetooth_connect_sync_button"),
                        ) {
                            if (syncState.isTransferring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing...")
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sync Now")
                            }
                        }
                    }
                }

                syncState.pendingIncomingRequest?.let { req ->
                    IncomingBluetoothApprovalCard(
                        request = req,
                        onApprove = { onApproveIncoming(true) },
                        onReject = { onApproveIncoming(false) },
                    )
                }

                syncState.statusMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                syncState.lastError?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun IncomingBluetoothApprovalCard(
    request: PendingIncomingSyncRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("incoming_bt_approval_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Approve Incoming Bluetooth Sync?",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = "${request.peerDeviceName} • ${request.sourceMapName}\n" +
                    "${request.itemCount} items • ${request.mergeMode.label}" +
                    if (request.includeFloorplan) " • +Floorplan" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reject")
                }
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("incoming_bt_accept_button"),
                ) {
                    Text("Accept")
                }
            }
        }
    }
}

@Composable
fun IncomingBluetoothApprovalDialog(
    request: PendingIncomingSyncRequest,
    targetMapName: String,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onReject,
        modifier = Modifier
            .widthIn(max = 440.dp)
            .testTag("incoming_bt_approval_dialog"),
        icon = {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("Approve Incoming Bluetooth Sync?") },
        text = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "From: ${request.peerDeviceName}\n" +
                        "Source: ${request.sourceMapName} (${request.sourceStoreCode})\n" +
                        "Into: $targetMapName\n" +
                        "${request.itemCount} items • ${request.mergeMode.label}" +
                        if (request.includeFloorplan) "\nIncludes floorplan" else "",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                modifier = Modifier.testTag("incoming_bt_dialog_accept_button"),
            ) {
                Text("Accept")
            }
        },
        dismissButton = {
            TextButton(onClick = onReject) {
                Text("Reject")
            }
        },
    )
}
