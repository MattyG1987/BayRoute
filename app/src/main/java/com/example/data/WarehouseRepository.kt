package com.example.data

import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.local.WarehouseDao
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.local.WarehouseSeedCatalog
import com.example.data.model.GridPoint
import com.example.data.model.StartZone
import com.example.data.preferences.CartPreferences
import com.example.data.preferences.CartUserSettings
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.scanner.BarcodeCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class CatalogSeedOption(val label: String, val description: String) {
    EMPTY("Empty Catalog", "Start fresh and scan/add items for this location"),
    SAMPLE_CLUB("Seed Sample Club SKUs", "Pre-load 52 wholesale items mapped onto this layout"),
    CLONE_ACTIVE("Clone Current Warehouse", "Copy all items & shelf tags from the active warehouse"),
}

class WarehouseRepository(
    private val dao: WarehouseDao,
    private val preferences: CartPreferences,
) {
    val allMaps: Flow<List<WarehouseMapEntity>> = dao.observeAllMaps()
    val mapItemCounts: Flow<Map<Long, Int>> = dao.observeMapItemCounts().map { list ->
        list.associate { it.mapId to it.itemCount }
    }
    val userSettings: Flow<CartUserSettings> = preferences.settingsFlow

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.countMaps() == 0) {
            val defaultLayout = WarehouseFloorplan.defaultLayout
            dao.insertMapIgnore(
                WarehouseMapEntity(
                    id = DEFAULT_WAREHOUSE_MAP_ID,
                    name = "Main Wholesale Club #104",
                    storeCode = "CLUB-104",
                    gridWidth = defaultLayout.gridWidth,
                    gridHeight = defaultLayout.gridHeight,
                    layoutJson = WarehouseFloorplan.encodeLayout(defaultLayout),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            dao.insertAllIgnore(
                WarehouseSeedCatalog.initialItems.map { it.copy(mapId = DEFAULT_WAREHOUSE_MAP_ID) },
            )
        } else if (dao.getMapById(DEFAULT_WAREHOUSE_MAP_ID) != null && dao.countItemsForMap(DEFAULT_WAREHOUSE_MAP_ID) == 0) {
            dao.insertAllIgnore(
                WarehouseSeedCatalog.initialItems.map { it.copy(mapId = DEFAULT_WAREHOUSE_MAP_ID) },
            )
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
        val newMapId = dao.insertMap(
            WarehouseMapEntity(
                name = name.trim(),
                storeCode = storeCode.trim().ifEmpty { "CLUB-NEW" }.uppercase(),
                gridWidth = layout.gridWidth,
                gridHeight = layout.gridHeight,
                layoutJson = WarehouseFloorplan.encodeLayout(layout),
                createdAt = now,
                updatedAt = now,
            ),
        )

        val seededItems: List<WarehouseItemEntity> = when (catalogSeedOption) {
            CatalogSeedOption.EMPTY -> emptyList()
            CatalogSeedOption.SAMPLE_CLUB -> {
                WarehouseSeedCatalog.initialItems.map { item ->
                    val coords = WarehouseFloorplan.suggestCoordinates(
                        layout = layout,
                        aisle = item.aisle,
                        positionType = item.positionType,
                        department = item.department,
                    )
                    item.copy(
                        mapId = newMapId,
                        gridX = coords.x,
                        gridY = coords.y,
                        updatedAt = now,
                    )
                }
            }
            CatalogSeedOption.CLONE_ACTIVE -> {
                val sourceId = cloneFromMapId ?: DEFAULT_WAREHOUSE_MAP_ID
                dao.getAllItemsForMap(sourceId).map { item ->
                    val safeCoords = WarehouseFloorplan.nearestWalkable(
                        layout = layout,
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
        // Ensure existing items in this map snap to valid walkable cells if zones moved/resized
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
