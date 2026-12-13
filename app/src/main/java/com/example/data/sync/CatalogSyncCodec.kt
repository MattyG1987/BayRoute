package com.example.data.sync

import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.security.BluetoothSyncCrypto
import com.example.security.SecurityValidators
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets

enum class CatalogSyncMode(val label: String, val description: String) {
    SMART_MERGE(
        label = "Two-Way Smart Merge",
        description = "Merges both catalogs by UPC keeping newest edits, then updates both phones.",
    ),
    SEND_MERGE_ONLY(
        label = "Send & Update Receiver",
        description = "Sends this floorplan catalog to the coworker phone keeping newest items by UPC.",
    ),
    PUSH_OVERWRITE(
        label = "Send & Replace Target",
        description = "Replaces the coworker floorplan catalog with this device's exact item list.",
    ),
}

@Serializable
data class SyncItemDto(
    val upc: String,
    val sku: String,
    val name: String,
    val brand: String,
    val unitSize: String,
    val department: String,
    val departmentCode: String = "",
    val aisle: String,
    val shelfNumber: String,
    val bayCode: String,
    val positionType: String = PositionType.AISLE_SHELF.name,
    val endcapLabel: String? = null,
    val gridX: Int,
    val gridY: Int,
    val isPerishable: Boolean = false,
    val isBulky: Boolean = false,
    val isCustom: Boolean = true,
    val updatedAt: Long,
)

@Serializable
data class BluetoothSyncPayload(
    val protocolVersion: Int = 1,
    val senderDeviceName: String,
    val mapName: String,
    val storeCode: String,
    val includeFloorplan: Boolean = false,
    val layoutJson: String? = null,
    val mergeMode: String = CatalogSyncMode.SMART_MERGE.name,
    val items: List<SyncItemDto> = emptyList(),
    val sentAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
data class HandshakeChallenge(
    val protocolVersion: Int = 1,
    val hostNonceHex: String,
    val hostDeviceName: String,
    val hostMapName: String,
    val hostStoreCode: String,
)

@Serializable
data class HandshakeHello(
    val protocolVersion: Int = 1,
    val clientNonceHex: String,
    val clientDeviceName: String,
    val mapName: String,
    val storeCode: String,
    val itemCount: Int,
    val includeFloorplan: Boolean,
    val mergeMode: String,
    val clientHmacHex: String,
)

@Serializable
data class HandshakeAck(
    val accepted: Boolean,
    val errorMessage: String? = null,
    val hostHmacHex: String = "",
)

@Serializable
data class AuthenticatedPayloadEnvelope(
    val payloadJson: String,
    val payloadSha256Hex: String,
    val payloadHmacHex: String,
)

@Serializable
data class SyncCompletionAck(
    val accepted: Boolean,
    val summaryMessage: String,
    val mergedTotalCount: Int = 0,
    val updatedLocalCount: Int = 0,
    val returnPayloadJson: String? = null,
    val returnSha256Hex: String? = null,
    val returnHmacHex: String? = null,
)

data class BluetoothSyncSummary(
    val peerName: String,
    val sentCount: Int,
    val receivedCount: Int,
    val mergedTotalCount: Int,
    val floorplanUpdated: Boolean,
    val syncedAt: Long,
)

object CatalogSyncCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun sanitizeLayoutForTransfer(layout: WarehouseFloorLayout): WarehouseFloorLayout {
        // Strip local filesystem background image URIs so private device paths never cross devices
        return layout.copy(backgroundImagePath = null)
    }

    fun buildPayload(
        senderDeviceName: String,
        map: WarehouseMapEntity,
        layout: WarehouseFloorLayout,
        items: List<WarehouseItemEntity>,
        includeFloorplan: Boolean,
        mergeMode: CatalogSyncMode,
    ): BluetoothSyncPayload {
        val safeItems = items.take(SecurityValidators.MAX_SYNC_ITEMS).map { item ->
            SyncItemDto(
                upc = SecurityValidators.sanitizeTextField(item.upc, 64),
                sku = SecurityValidators.sanitizeTextField(item.sku, 64),
                name = SecurityValidators.sanitizeTextField(item.name, 200),
                brand = SecurityValidators.sanitizeTextField(item.brand, 120),
                unitSize = SecurityValidators.sanitizeTextField(item.unitSize, 80),
                department = SecurityValidators.sanitizeTextField(item.department, 100),
                departmentCode = SecurityValidators.sanitizeTextField(item.departmentCode, 16),
                aisle = SecurityValidators.sanitizeTextField(item.aisle, 100),
                shelfNumber = SecurityValidators.sanitizeTextField(item.shelfNumber, 100),
                bayCode = SecurityValidators.sanitizeTextField(item.bayCode, 64),
                positionType = item.positionType.name,
                endcapLabel = item.endcapLabel?.let { SecurityValidators.sanitizeTextField(it, 120) },
                gridX = item.gridX.coerceAtLeast(1),
                gridY = item.gridY.coerceAtLeast(1),
                isPerishable = item.isPerishable,
                isBulky = item.isBulky,
                isCustom = item.isCustom,
                updatedAt = item.updatedAt,
            )
        }
        val cleanLayoutJson = if (includeFloorplan) {
            WarehouseFloorplan.encodeLayout(sanitizeLayoutForTransfer(layout))
        } else {
            null
        }
        return BluetoothSyncPayload(
            protocolVersion = 1,
            senderDeviceName = SecurityValidators.sanitizeTextField(senderDeviceName, 80).ifEmpty { "BayRoute Device" },
            mapName = SecurityValidators.sanitizeTextField(map.name, 100).ifEmpty { "Warehouse" },
            storeCode = SecurityValidators.sanitizeTextField(map.storeCode, 32).ifEmpty { "WH-01" },
            includeFloorplan = includeFloorplan,
            layoutJson = cleanLayoutJson,
            mergeMode = mergeMode.name,
            items = safeItems,
            sentAtEpochMs = System.currentTimeMillis(),
        )
    }

    fun signPayload(payload: BluetoothSyncPayload, sessionKey: ByteArray): AuthenticatedPayloadEnvelope {
        val rawJson = json.encodeToString(payload)
        val rawBytes = rawJson.toByteArray(StandardCharsets.UTF_8)
        require(rawBytes.size <= SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES) {
            "Sync payload exceeds 8 MB Bluetooth transfer limit"
        }
        return AuthenticatedPayloadEnvelope(
            payloadJson = rawJson,
            payloadSha256Hex = BluetoothSyncCrypto.sha256Hex(rawBytes),
            payloadHmacHex = BluetoothSyncCrypto.computeHmacHex(sessionKey, rawBytes),
        )
    }

    fun verifyAndDecodePayload(
        envelope: AuthenticatedPayloadEnvelope,
        sessionKey: ByteArray,
    ): BluetoothSyncPayload {
        val rawBytes = envelope.payloadJson.toByteArray(StandardCharsets.UTF_8)
        require(rawBytes.size <= SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES) {
            "Incoming sync payload exceeds 8 MB safety limit"
        }
        require(BluetoothSyncCrypto.sha256Hex(rawBytes).equals(envelope.payloadSha256Hex, ignoreCase = true)) {
            "Payload integrity checksum mismatch"
        }
        require(BluetoothSyncCrypto.verifyHmacHex(sessionKey, rawBytes, envelope.payloadHmacHex)) {
            "HMAC authentication failed for incoming catalog payload"
        }
        val decoded = json.decodeFromString<BluetoothSyncPayload>(envelope.payloadJson)
        require(decoded.protocolVersion == 1) { "Unsupported BayRoute sync protocol version" }
        require(decoded.items.size <= SecurityValidators.MAX_SYNC_ITEMS) {
            "Incoming catalog exceeds ${SecurityValidators.MAX_SYNC_ITEMS} item safety limit"
        }
        return decoded
    }

    fun verifyAndDecodeReturnPayload(
        ack: SyncCompletionAck,
        sessionKey: ByteArray,
    ): BluetoothSyncPayload? {
        val rawJson = ack.returnPayloadJson ?: return null
        val sha = ack.returnSha256Hex ?: error("Missing return checksum")
        val hmac = ack.returnHmacHex ?: error("Missing return authentication tag")
        val rawBytes = rawJson.toByteArray(StandardCharsets.UTF_8)
        require(rawBytes.size <= SecurityValidators.MAX_BLUETOOTH_PAYLOAD_BYTES) {
            "Return sync payload exceeds 8 MB safety limit"
        }
        require(BluetoothSyncCrypto.sha256Hex(rawBytes).equals(sha, ignoreCase = true)) {
            "Return payload checksum mismatch"
        }
        require(BluetoothSyncCrypto.verifyHmacHex(sessionKey, rawBytes, hmac)) {
            "HMAC authentication failed for merged return catalog"
        }
        return json.decodeFromString<BluetoothSyncPayload>(rawJson)
    }

    fun toEntities(
        payload: BluetoothSyncPayload,
        targetMapId: Long,
        targetLayout: WarehouseFloorLayout,
    ): List<WarehouseItemEntity> {
        val now = System.currentTimeMillis()
        return payload.items.mapNotNull { dto ->
            val upc = SecurityValidators.sanitizeTextField(dto.upc, 64)
            val name = SecurityValidators.sanitizeTextField(dto.name, 200)
            if (upc.isEmpty() || name.isEmpty()) return@mapNotNull null

            val posType = PositionType.entries.firstOrNull {
                it.name.equals(dto.positionType, ignoreCase = true)
            } ?: PositionType.AISLE_SHELF
            val dept = SecurityValidators.sanitizeTextField(dto.department, 100).ifEmpty { "General" }
            val deptCode = SecurityValidators.sanitizeTextField(dto.departmentCode, 16)
                .ifEmpty { dept.take(4).uppercase() }
            val aisle = SecurityValidators.sanitizeTextField(dto.aisle, 100).ifEmpty { "Aisle 1" }
            val safePoint = WarehouseFloorplan.nearestWalkable(targetLayout, GridPoint(dto.gridX, dto.gridY))

            WarehouseItemEntity(
                mapId = targetMapId,
                upc = upc,
                sku = SecurityValidators.sanitizeTextField(dto.sku, 64).ifEmpty { upc.takeLast(7) },
                name = name,
                brand = SecurityValidators.sanitizeTextField(dto.brand, 120).ifEmpty { "Warehouse Select" },
                unitSize = SecurityValidators.sanitizeTextField(dto.unitSize, 80).ifEmpty { "Single Unit" },
                department = dept,
                departmentCode = deptCode,
                aisle = aisle,
                shelfNumber = SecurityValidators.sanitizeTextField(dto.shelfNumber, 100).ifEmpty { "Shelf 2 (Mid)" },
                bayCode = SecurityValidators.sanitizeTextField(dto.bayCode, 64).ifEmpty { "BAY-01" },
                positionType = posType,
                endcapLabel = dto.endcapLabel?.let { SecurityValidators.sanitizeTextField(it, 120) }?.takeIf { it.isNotEmpty() },
                gridX = safePoint.x,
                gridY = safePoint.y,
                isPerishable = dto.isPerishable,
                isBulky = dto.isBulky,
                isCustom = dto.isCustom,
                updatedAt = if (dto.updatedAt > 0L) dto.updatedAt else now,
            )
        }
    }

    fun mergeCatalogItems(
        localItems: List<WarehouseItemEntity>,
        remoteItems: List<WarehouseItemEntity>,
        layout: WarehouseFloorLayout,
        mode: CatalogSyncMode,
    ): List<WarehouseItemEntity> {
        fun clampToLayout(item: WarehouseItemEntity): WarehouseItemEntity {
            val safe = WarehouseFloorplan.nearestWalkable(layout, GridPoint(item.gridX, item.gridY))
            return item.copy(gridX = safe.x, gridY = safe.y)
        }

        return when (mode) {
            CatalogSyncMode.PUSH_OVERWRITE -> remoteItems.map(::clampToLayout)
            CatalogSyncMode.SMART_MERGE, CatalogSyncMode.SEND_MERGE_ONLY -> {
                val merged = LinkedHashMap<String, WarehouseItemEntity>()
                localItems.forEach { merged[it.upc] = it }
                remoteItems.forEach { remote ->
                    val existing = merged[remote.upc]
                    if (existing == null || remote.updatedAt >= existing.updatedAt) {
                        merged[remote.upc] = clampToLayout(remote)
                    }
                }
                merged.values.toList()
            }
        }
    }

    fun handshakeSignatureInput(
        roleTag: String,
        hostNonceHex: String,
        clientNonceHex: String,
        mapName: String,
        storeCode: String,
    ): String {
        return "$roleTag|$hostNonceHex|$clientNonceHex|$mapName|$storeCode"
    }

    fun encodeFrameJson(value: HandshakeChallenge): ByteArray =
        json.encodeToString(value).toByteArray(StandardCharsets.UTF_8)

    fun decodeChallenge(bytes: ByteArray): HandshakeChallenge =
        json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))

    fun encodeHello(value: HandshakeHello): ByteArray =
        json.encodeToString(value).toByteArray(StandardCharsets.UTF_8)

    fun decodeHello(bytes: ByteArray): HandshakeHello =
        json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))

    fun encodeAck(value: HandshakeAck): ByteArray =
        json.encodeToString(value).toByteArray(StandardCharsets.UTF_8)

    fun decodeAck(bytes: ByteArray): HandshakeAck =
        json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))

    fun encodeEnvelope(value: AuthenticatedPayloadEnvelope): ByteArray =
        json.encodeToString(value).toByteArray(StandardCharsets.UTF_8)

    fun decodeEnvelope(bytes: ByteArray): AuthenticatedPayloadEnvelope =
        json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))

    fun encodeCompletion(value: SyncCompletionAck): ByteArray =
        json.encodeToString(value).toByteArray(StandardCharsets.UTF_8)

    fun decodeCompletion(bytes: ByteArray): SyncCompletionAck =
        json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))
}
