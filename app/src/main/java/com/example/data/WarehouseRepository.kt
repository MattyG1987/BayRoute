package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.local.WarehouseDao
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.local.WarehouseSeedLoader
import com.example.data.model.GridPoint
import com.example.data.preferences.CartPreferences
import com.example.data.preferences.CartUserSettings
import com.example.data.sync.BluetoothSyncPayload
import com.example.data.sync.BluetoothSyncSummary
import com.example.data.sync.CatalogSyncCodec
import com.example.data.sync.CatalogSyncMode
import com.example.routing.FloorplanDetectionResult
import com.example.routing.FloorplanImageAnalyzer
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.scanner.BarcodeCodec
import com.example.security.SecurityValidators
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

enum class CatalogSeedOption(val label: String, val description: String) {
    EMPTY("Blank Custom Map", "Start clean with customizable zones, aisles, departments & zero test data"),
    CLONE_ACTIVE("Clone Current Warehouse", "Copy catalog items, departments & location data from active map"),
    SAMPLE_CLUB("Load Debug JSON Seed", "Populate sample test layout & 52 SKUs from debug JSON file"),
}

class WarehouseRepository(
    private val dao: WarehouseDao,
    private val preferences: CartPreferences,
    private val context: Context? = null,
) {
    val allMaps: Flow<List<WarehouseMapEntity>> = dao.observeAllMaps()
    val mapItemCounts: Flow<Map<Long, Int>> = dao.observeMapItemCounts().map { list ->
        list.associate { it.mapId to it.itemCount }
    }
    val userSettings: Flow<CartUserSettings> = preferences.settingsFlow

    fun isDebugSeedAvailable(): Boolean {
        return context?.let { WarehouseSeedLoader.isDebugSeedAvailable(it) } ?: false
    }

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.countMaps() == 0) {
            val debugSeed = context?.let { WarehouseSeedLoader.loadDebugSeed(it) }
            if (debugSeed != null) {
                dao.insertMapIgnore(
                    WarehouseMapEntity(
                        id = DEFAULT_WAREHOUSE_MAP_ID,
                        name = debugSeed.mapName,
                        storeCode = debugSeed.storeCode,
                        gridWidth = debugSeed.layout.gridWidth,
                        gridHeight = debugSeed.layout.gridHeight,
                        layoutJson = WarehouseFloorplan.encodeLayout(debugSeed.layout),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                dao.insertAllIgnore(
                    debugSeed.items.map { it.toEntity(DEFAULT_WAREHOUSE_MAP_ID) },
                )
            } else {
                val blankLayout = WarehouseFloorplan.blankLayout
                dao.insertMapIgnore(
                    WarehouseMapEntity(
                        id = DEFAULT_WAREHOUSE_MAP_ID,
                        name = "Main Warehouse",
                        storeCode = "WH-01",
                        gridWidth = blankLayout.gridWidth,
                        gridHeight = blankLayout.gridHeight,
                        layoutJson = WarehouseFloorplan.encodeLayout(blankLayout),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
        }

        val currentPrefId = preferences.settingsFlow.first().activeMapId
        val maps = dao.getAllMaps()
        if (maps.isNotEmpty() && maps.none { it.id == currentPrefId }) {
            preferences.setActiveMapId(maps.first().id)
        }
    }

    fun observeMap(mapId: Long): Flow<WarehouseMapEntity?> = dao.observeMapById(mapId)

    suspend fun getMap(mapId: Long): WarehouseMapEntity? = dao.getMapById(mapId)

    suspend fun createMap(
        name: String,
        storeCode: String,
        layout: WarehouseFloorLayout,
        catalogSeedOption: CatalogSeedOption,
        cloneFromMapId: Long? = null,
    ): Long {
        val now = System.currentTimeMillis()
        val debugSeed = if (catalogSeedOption == CatalogSeedOption.SAMPLE_CLUB) {
            context?.let { WarehouseSeedLoader.loadDebugSeed(it) }
        } else {
            null
        }

        val effectiveLayout = if (catalogSeedOption == CatalogSeedOption.SAMPLE_CLUB && debugSeed != null) {
            val seedLayout = debugSeed.layout
            if (layout.zones.isEmpty()) {
                WarehouseFloorplan.scaleLayout(seedLayout, layout.gridWidth, layout.gridHeight)
            } else {
                layout.copy(
                    customZoneTypes = layout.customZoneTypes.ifEmpty { seedLayout.customZoneTypes },
                    standardAisleTags = layout.standardAisleTags.ifEmpty { seedLayout.standardAisleTags },
                    departments = layout.departments.ifEmpty { seedLayout.departments },
                )
            }
        } else if (catalogSeedOption == CatalogSeedOption.CLONE_ACTIVE) {
            val sourceMap = cloneFromMapId?.let { dao.getMapById(it) }
            val sourceLayout = sourceMap?.let { WarehouseFloorplan.decodeLayout(it.layoutJson) }
            if (sourceLayout != null) {
                layout.copy(
                    customZoneTypes = layout.customZoneTypes.ifEmpty { sourceLayout.customZoneTypes },
                    standardAisleTags = layout.standardAisleTags.ifEmpty { sourceLayout.standardAisleTags },
                    departments = layout.departments.ifEmpty { sourceLayout.departments },
                )
            } else {
                layout
            }
        } else {
            layout
        }

        val newMapId = dao.insertMap(
            WarehouseMapEntity(
                name = name.trim(),
                storeCode = storeCode.trim().ifEmpty { "WH-NEW" }.uppercase(),
                gridWidth = effectiveLayout.gridWidth,
                gridHeight = effectiveLayout.gridHeight,
                layoutJson = WarehouseFloorplan.encodeLayout(effectiveLayout),
                createdAt = now,
                updatedAt = now,
            ),
        )

        val seededItems: List<WarehouseItemEntity> = when (catalogSeedOption) {
            CatalogSeedOption.EMPTY -> emptyList()
            CatalogSeedOption.SAMPLE_CLUB -> {
                debugSeed?.items?.map { seedItem ->
                    val coords = WarehouseFloorplan.suggestCoordinates(
                        layout = effectiveLayout,
                        aisle = seedItem.aisle,
                        positionType = seedItem.positionType,
                        departmentName = seedItem.department,
                    )
                    seedItem.toEntity(newMapId).copy(
                        gridX = coords.x,
                        gridY = coords.y,
                        updatedAt = now,
                    )
                } ?: emptyList()
            }
            CatalogSeedOption.CLONE_ACTIVE -> {
                val sourceId = cloneFromMapId ?: DEFAULT_WAREHOUSE_MAP_ID
                dao.getAllItemsForMap(sourceId).map { item ->
                    val safeCoords = WarehouseFloorplan.nearestWalkable(
                        layout = effectiveLayout,
                        target = GridPoint(item.gridX, item.gridY),
                    )
                    item.copy(
                        mapId = newMapId,
                        gridX = safeCoords.x,
                        gridY = safeCoords.y,
                        updatedAt = now,
                    )
                }
            }
        }

        if (seededItems.isNotEmpty()) {
            dao.insertAllIgnore(seededItems)
        }
        return newMapId
    }

    suspend fun copyFloorplanBackgroundImage(mapId: Long, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext null
        runCatching {
            ctx.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { afd ->
                if (afd.length > SecurityValidators.MAX_IMAGE_BYTES) {
                    error("Image file exceeds 20 MB limit")
                }
            }
            val dir = File(ctx.filesDir, "floorplans").apply { mkdirs() }
            // Clean previous floorplan background files for this map
            dir.listFiles { file -> file.name.startsWith("bg_map_${mapId}_") }?.forEach { it.delete() }

            val targetFile = File(dir, "bg_map_${mapId}_${System.currentTimeMillis()}.jpg")
            require(targetFile.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
                "Invalid floorplan storage path"
            }
            val decoded = ctx.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@runCatching null

            // Cap image size cleanly at 1600px max dimension for crisp rendering & low memory
            val maxDim = maxOf(decoded.width, decoded.height)
            val scaledBitmap = if (maxDim > 1600) {
                val scale = 1600f / maxDim
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            FileOutputStream(targetFile).use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            scaledBitmap.recycle()
            targetFile.absolutePath
        }.getOrNull()
    }

    suspend fun analyzeFloorplanImage(
        imagePath: String,
        gridWidth: Int,
        gridHeight: Int,
        sensitivity: Float = 0.55f,
    ): FloorplanDetectionResult? = withContext(Dispatchers.Default) {
        FloorplanImageAnalyzer.analyzeBitmapFile(
            imagePath = imagePath,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            sensitivity = sensitivity,
        )
    }

    suspend fun updateMapMetadata(mapId: Long, name: String, storeCode: String) {
        val current = dao.getMapById(mapId) ?: return
        dao.updateMap(
            current.copy(
                name = name.trim(),
                storeCode = storeCode.trim().ifEmpty { current.storeCode }.uppercase(),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun saveMapLayout(mapId: Long, layout: WarehouseFloorLayout) {
        val current = dao.getMapById(mapId) ?: return
        val now = System.currentTimeMillis()
        dao.updateMap(
            current.copy(
                gridWidth = layout.gridWidth,
                gridHeight = layout.gridHeight,
                layoutJson = WarehouseFloorplan.encodeLayout(layout),
                updatedAt = now,
            ),
        )
        val existingItems = dao.getAllItemsForMap(mapId)
        existingItems.forEach { item ->
            if (!WarehouseFloorplan.isWalkable(layout, item.gridX, item.gridY)) {
                val safe = WarehouseFloorplan.nearestWalkable(layout, GridPoint(item.gridX, item.gridY))
                dao.updateItemCoordinates(mapId, item.upc, safe.x, safe.y, now)
            }
        }
    }

    suspend fun deleteMap(mapId: Long): Long? {
        if (dao.countMaps() <= 1) return null
        dao.deleteMap(mapId)
        val remaining = dao.getAllMaps()
        val fallbackId = remaining.firstOrNull()?.id
        if (fallbackId != null && preferences.settingsFlow.first().activeMapId == mapId) {
            preferences.setActiveMapId(fallbackId)
        }
        return fallbackId
    }

    suspend fun buildWarehouseXml(
        mapId: Long,
        layoutOverride: WarehouseFloorLayout? = null,
        includeFloorplan: Boolean = true,
        includeCatalog: Boolean = true,
    ): String? = withContext(Dispatchers.IO) {
        val map = dao.getMapById(mapId) ?: return@withContext null
        val layout = layoutOverride ?: WarehouseFloorplan.decodeLayout(map.layoutJson)
        val items = if (includeCatalog) dao.getAllItemsForMap(mapId) else emptyList()
        WarehouseXmlCodec.exportToXml(
            mapName = map.name,
            storeCode = map.storeCode,
            layout = if (includeFloorplan) layout else null,
            items = items,
            includeFloorplan = includeFloorplan,
            includeCatalog = includeCatalog,
        )
    }

    suspend fun writeXmlToUri(uri: Uri, xmlContent: String): Boolean = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext false
        runCatching {
            ctx.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(xmlContent)
                writer.flush()
            } != null
        }.getOrDefault(false)
    }

    suspend fun readXmlFromUri(uri: Uri): Result<WarehouseXmlBundle> = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context unavailable"))
        runCatching {
            ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length > SecurityValidators.MAX_XML_BYTES) {
                    error("XML file exceeds 10 MB safety limit")
                }
            }
            val xmlText = ctx.contentResolver.openInputStream(uri)?.use { stream ->
                val maxAllowed = SecurityValidators.MAX_XML_BYTES.toInt()
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var totalRead = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > maxAllowed) {
                        error("XML file exceeds 10 MB safety limit")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString("UTF-8")
            } ?: error("Unable to read selected XML file")
            WarehouseXmlCodec.parseFromXml(xmlText)
        }
    }

    suspend fun importXmlBundle(
        bundle: WarehouseXmlBundle,
        createNewMap: Boolean,
        targetMapId: Long?,
        customMapName: String? = null,
        customStoreCode: String? = null,
        applyFloorplan: Boolean = true,
        applyCatalog: Boolean = true,
    ): Long? {
        val now = System.currentTimeMillis()
        if (createNewMap || targetMapId == null) {
            val layout = if (applyFloorplan && bundle.layout != null) {
                bundle.layout
            } else {
                WarehouseFloorplan.blankLayout
            }
            val mapName = customMapName?.trim()?.takeIf { it.isNotEmpty() }
                ?: bundle.mapName?.takeIf { it.isNotBlank() }
                ?: "Imported Warehouse"
            val storeCode = customStoreCode?.trim()?.takeIf { it.isNotEmpty() }
                ?: bundle.storeCode?.takeIf { it.isNotBlank() }
                ?: "XML-IMP"
            val newId = dao.insertMap(
                WarehouseMapEntity(
                    name = mapName,
                    storeCode = storeCode.uppercase(),
                    gridWidth = layout.gridWidth,
                    gridHeight = layout.gridHeight,
                    layoutJson = WarehouseFloorplan.encodeLayout(layout),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            if (applyCatalog && bundle.items.isNotEmpty()) {
                val mappedItems = bundle.items.map { item ->
                    val safe = WarehouseFloorplan.nearestWalkable(layout, GridPoint(item.gridX, item.gridY))
                    item.copy(mapId = newId, gridX = safe.x, gridY = safe.y, updatedAt = now)
                }
                dao.upsertAllItems(mappedItems)
            }
            return newId
        } else {
            val currentMap = dao.getMapById(targetMapId) ?: return null
            val currentLayout = WarehouseFloorplan.decodeLayout(currentMap.layoutJson)
            val nextLayout = if (applyFloorplan && bundle.layout != null) {
                bundle.layout.copy(
                    backgroundImagePath = currentLayout.backgroundImagePath,
                )
            } else {
                currentLayout
            }
            if (applyFloorplan && bundle.layout != null) {
                saveMapLayout(targetMapId, nextLayout)
            }
            if (applyCatalog && bundle.items.isNotEmpty()) {
                val mappedItems = bundle.items.map { item ->
                    val safe = WarehouseFloorplan.nearestWalkable(nextLayout, GridPoint(item.gridX, item.gridY))
                    item.copy(mapId = targetMapId, gridX = safe.x, gridY = safe.y, updatedAt = now)
                }
                dao.upsertAllItems(mappedItems)
            }
            return targetMapId
        }
    }

    // === Local Bluetooth Floorplan Catalog Sync ===

    suspend fun buildBluetoothSyncPayload(
        mapId: Long,
        senderDeviceName: String,
        includeFloorplan: Boolean,
        mergeMode: CatalogSyncMode,
    ): BluetoothSyncPayload? {
        val map = dao.getMapById(mapId) ?: return null
        val layout = WarehouseFloorplan.decodeLayout(map.layoutJson)
        val items = dao.getAllItemsForMap(mapId)
        return CatalogSyncCodec.buildPayload(
            senderDeviceName = senderDeviceName,
            map = map,
            layout = layout,
            items = items,
            includeFloorplan = includeFloorplan,
            mergeMode = mergeMode,
        )
    }

    suspend fun applyIncomingBluetoothSync(
        mapId: Long,
        peerName: String,
        localDeviceName: String,
        payload: BluetoothSyncPayload,
    ): Pair<BluetoothSyncSummary, BluetoothSyncPayload?> {
        val map = dao.getMapById(mapId) ?: error("Target warehouse floorplan not found")
        val currentLayout = WarehouseFloorplan.decodeLayout(map.layoutJson)

        var floorplanUpdated = false
        val nextLayout = if (payload.includeFloorplan && !payload.layoutJson.isNullOrBlank()) {
            val remoteLayout = WarehouseFloorplan.decodeLayout(payload.layoutJson)
            val sanitized = CatalogSyncCodec.sanitizeLayoutForTransfer(remoteLayout).copy(
                backgroundImagePath = currentLayout.backgroundImagePath,
            )
            saveMapLayout(mapId, sanitized)
            floorplanUpdated = true
            sanitized
        } else {
            currentLayout
        }

        val mode = CatalogSyncMode.entries.firstOrNull { it.name == payload.mergeMode }
            ?: CatalogSyncMode.SMART_MERGE
        val incomingEntities = CatalogSyncCodec.toEntities(payload, mapId, nextLayout)
        val localItems = dao.getAllItemsForMap(mapId)
        val merged = CatalogSyncCodec.mergeCatalogItems(
            localItems = localItems,
            remoteItems = incomingEntities,
            layout = nextLayout,
            mode = mode,
        )

        if (mode == CatalogSyncMode.PUSH_OVERWRITE) {
            if (merged.isEmpty()) {
                dao.deleteAllItemsForMap(mapId)
            } else {
                dao.deleteItemsNotIn(mapId, merged.map { it.upc })
                dao.upsertAllItems(merged)
            }
        } else if (merged.isNotEmpty()) {
            dao.upsertAllItems(merged)
        }

        val now = System.currentTimeMillis()
        val updatedMap = dao.getMapById(mapId) ?: map
        dao.updateMap(
            updatedMap.copy(
                lastBluetoothSyncAt = now,
                lastSyncedPeerName = SecurityValidators.sanitizeTextField(peerName, 64),
                updatedAt = now,
            ),
        )

        val returnPayload = if (mode == CatalogSyncMode.SMART_MERGE) {
            CatalogSyncCodec.buildPayload(
                senderDeviceName = localDeviceName,
                map = updatedMap,
                layout = nextLayout,
                items = merged,
                includeFloorplan = false,
                mergeMode = CatalogSyncMode.SMART_MERGE,
            )
        } else {
            null
        }

        val summary = BluetoothSyncSummary(
            peerName = SecurityValidators.sanitizeTextField(peerName, 64),
            sentCount = returnPayload?.items?.size ?: 0,
            receivedCount = incomingEntities.size,
            mergedTotalCount = merged.size,
            floorplanUpdated = floorplanUpdated,
            syncedAt = now,
        )
        return summary to returnPayload
    }

    suspend fun applyBluetoothReturnCatalog(
        mapId: Long,
        peerName: String,
        returned: BluetoothSyncPayload,
    ) {
        val map = dao.getMapById(mapId) ?: return
        val currentLayout = WarehouseFloorplan.decodeLayout(map.layoutJson)
        val entities = CatalogSyncCodec.toEntities(returned, mapId, currentLayout)
        val localItems = dao.getAllItemsForMap(mapId)
        val merged = CatalogSyncCodec.mergeCatalogItems(
            localItems = localItems,
            remoteItems = entities,
            layout = currentLayout,
            mode = CatalogSyncMode.SMART_MERGE,
        )
        if (merged.isNotEmpty()) {
            dao.upsertAllItems(merged)
        }
        val now = System.currentTimeMillis()
        dao.updateMap(
            map.copy(
                lastBluetoothSyncAt = now,
                lastSyncedPeerName = SecurityValidators.sanitizeTextField(peerName, 64),
                updatedAt = now,
            ),
        )
    }

    fun observeAllItems(mapId: Long): Flow<List<WarehouseItemEntity>> =
        dao.observeAllItemsForMap(mapId)

    fun observeCartItems(mapId: Long): Flow<List<CartReturnWithItem>> =
        dao.observeCartWithItemsForMap(mapId)

    fun searchItems(mapId: Long, query: String): Flow<List<WarehouseItemEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) dao.observeAllItemsForMap(mapId) else dao.searchItemsForMap(mapId, trimmed)
    }

    suspend fun lookupBarcode(mapId: Long, rawCode: String): WarehouseItemEntity? {
        val candidates = BarcodeCodec.expandLookupCandidates(rawCode)
        for (candidate in candidates) {
            dao.getItemByUpcOrSku(mapId, candidate)?.let { return it }
        }
        return null
    }

    suspend fun saveWarehouseItem(item: WarehouseItemEntity) {
        dao.upsertItem(item)
    }

    suspend fun updateItemCoordinates(mapId: Long, upc: String, gridX: Int, gridY: Int) {
        dao.updateItemCoordinates(mapId, upc, gridX, gridY, System.currentTimeMillis())
    }

    suspend fun deleteCustomItem(mapId: Long, upc: String) {
        dao.deleteCustomItem(mapId, upc)
    }

    suspend fun addToCart(mapId: Long, upc: String, incrementBy: Int = 1): Int {
        val existing = dao.getCartEntryByUpc(mapId, upc)
        return if (existing == null) {
            dao.upsertCartEntry(
                CartReturnEntity(
                    mapId = mapId,
                    upc = upc,
                    quantity = incrementBy.coerceAtLeast(1),
                    isReturned = false,
                    addedAt = System.currentTimeMillis(),
                ),
            )
            incrementBy.coerceAtLeast(1)
        } else {
            val newQty = if (existing.isReturned) incrementBy.coerceAtLeast(1) else existing.quantity + incrementBy
            dao.upsertCartEntry(
                existing.copy(
                    quantity = newQty.coerceAtLeast(1),
                    isReturned = false,
                    returnedAt = null,
                    addedAt = System.currentTimeMillis(),
                ),
            )
            newQty
        }
    }

    suspend fun setCartItemReturned(entryId: Long, returned: Boolean) {
        dao.updateCartReturned(
            id = entryId,
            isReturned = returned,
            returnedAt = if (returned) System.currentTimeMillis() else null,
        )
    }

    suspend fun updateCartQuantity(entryId: Long, quantity: Int) {
        if (quantity <= 0) {
            dao.deleteCartEntry(entryId)
        } else {
            dao.updateCartQuantity(entryId, quantity)
        }
    }

    suspend fun removeCartEntry(entryId: Long) {
        dao.deleteCartEntry(entryId)
    }

    suspend fun clearReturnedCartItems(mapId: Long) {
        dao.clearReturnedCartItemsForMap(mapId)
    }

    suspend fun clearAllCartItems(mapId: Long) {
        dao.clearAllCartItemsForMap(mapId)
    }

    suspend fun setActiveMapId(mapId: Long) {
        preferences.setActiveMapId(mapId)
    }

    suspend fun setContinuousScanToCart(enabled: Boolean) {
        preferences.setContinuousScanToCart(enabled)
    }

    suspend fun setColdPriorityFirst(enabled: Boolean) {
        preferences.setColdPriorityFirst(enabled)
    }

    suspend fun setSelectedStartId(startId: String) {
        preferences.setSelectedStartId(startId)
    }

    suspend fun setDarkModeOverride(dark: Boolean?) {
        preferences.setDarkModeOverride(dark)
    }

    suspend fun setRouteFlowColorHex(hex: String) {
        preferences.setRouteFlowColorHex(hex)
    }

    suspend fun setControlScale(scale: Float) {
        preferences.setControlScale(scale)
    }

    suspend fun setMenuScale(scale: Float) {
        preferences.setMenuScale(scale)
    }

    suspend fun resetUiScaling() {
        preferences.resetUiScaling()
    }

    suspend fun setRequireBluetoothApproval(enabled: Boolean) {
        preferences.setRequireBluetoothApproval(enabled)
    }

    suspend fun setIncludeFloorplanInBluetoothSync(enabled: Boolean) {
        preferences.setIncludeFloorplanInBluetoothSync(enabled)
    }
}
