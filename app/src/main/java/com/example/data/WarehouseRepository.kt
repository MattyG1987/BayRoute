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
import com.example.data.model.StartZone
import com.example.data.preferences.CartPreferences
import com.example.data.preferences.CartUserSettings
import com.example.routing.FloorplanDetectionResult
import com.example.routing.FloorplanImageAnalyzer
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.scanner.BarcodeCodec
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
            val dir = File(ctx.filesDir, "floorplans").apply { mkdirs() }
            // Clean previous floorplan background files for this map
            dir.listFiles { file -> file.name.startsWith("bg_map_${mapId}_") }?.forEach { it.delete() }

            val targetFile = File(dir, "bg_map_${mapId}_${System.currentTimeMillis()}.jpg")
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

    suspend fun setStartZone(zone: StartZone) {
        preferences.setStartZone(zone)
    }

    suspend fun setDarkModeOverride(dark: Boolean?) {
        preferences.setDarkModeOverride(dark)
    }
}
