package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WarehouseDao {

    // === Warehouse Maps ===

    @Query("SELECT * FROM warehouse_maps ORDER BY id ASC")
    fun observeAllMaps(): Flow<List<WarehouseMapEntity>>

    @Query("SELECT * FROM warehouse_maps ORDER BY id ASC")
    suspend fun getAllMaps(): List<WarehouseMapEntity>

    @Query("SELECT * FROM warehouse_maps WHERE id = :mapId LIMIT 1")
    fun observeMapById(mapId: Long): Flow<WarehouseMapEntity?>

    @Query("SELECT * FROM warehouse_maps WHERE id = :mapId LIMIT 1")
    suspend fun getMapById(mapId: Long): WarehouseMapEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMap(map: WarehouseMapEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMapIgnore(map: WarehouseMapEntity): Long

    @Update
    suspend fun updateMap(map: WarehouseMapEntity)

    @Query("DELETE FROM warehouse_maps WHERE id = :mapId")
    suspend fun deleteMap(mapId: Long)

    @Query("SELECT COUNT(*) FROM warehouse_maps")
    suspend fun countMaps(): Int

    @Query("SELECT mapId, COUNT(*) AS itemCount FROM warehouse_items GROUP BY mapId")
    fun observeMapItemCounts(): Flow<List<MapItemCount>>

    // === Per-Map Warehouse Catalog & Location Data ===

    @Query(
        """
        SELECT * FROM warehouse_items
        WHERE mapId = :mapId
        ORDER BY aisle ASC, shelfNumber ASC, name ASC
        """,
    )
    fun observeAllItemsForMap(mapId: Long): Flow<List<WarehouseItemEntity>>

    @Query("SELECT * FROM warehouse_items WHERE mapId = :mapId ORDER BY aisle ASC, name ASC")
    suspend fun getAllItemsForMap(mapId: Long): List<WarehouseItemEntity>

    @Query(
        """
        SELECT * FROM warehouse_items
        WHERE mapId = :mapId
          AND (
               upc LIKE '%' || :query || '%'
            OR sku LIKE '%' || :query || '%'
            OR name LIKE '%' || :query || '%'
            OR brand LIKE '%' || :query || '%'
            OR aisle LIKE '%' || :query || '%'
            OR department LIKE '%' || :query || '%'
            OR bayCode LIKE '%' || :query || '%'
            OR COALESCE(endcapLabel, '') LIKE '%' || :query || '%'
          )
        ORDER BY
            CASE WHEN upc = :query OR sku = :query THEN 0 ELSE 1 END,
            aisle ASC,
            name ASC
        """,
    )
    fun searchItemsForMap(mapId: Long, query: String): Flow<List<WarehouseItemEntity>>

    @Query("SELECT * FROM warehouse_items WHERE mapId = :mapId AND upc = :upc LIMIT 1")
    suspend fun getItemByUpc(mapId: Long, upc: String): WarehouseItemEntity?

    @Query("SELECT * FROM warehouse_items WHERE mapId = :mapId AND (upc = :code OR sku = :code) LIMIT 1")
    suspend fun getItemByUpcOrSku(mapId: Long, code: String): WarehouseItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: WarehouseItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllItems(items: List<WarehouseItemEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<WarehouseItemEntity>)

    @Query(
        """
        UPDATE warehouse_items
        SET gridX = :gridX, gridY = :gridY, updatedAt = :updatedAt
        WHERE mapId = :mapId AND upc = :upc
        """,
    )
    suspend fun updateItemCoordinates(mapId: Long, upc: String, gridX: Int, gridY: Int, updatedAt: Long)

    @Query("DELETE FROM warehouse_items WHERE mapId = :mapId AND upc = :upc AND isCustom = 1")
    suspend fun deleteCustomItem(mapId: Long, upc: String)

    @Query("DELETE FROM warehouse_items WHERE mapId = :mapId")
    suspend fun deleteAllItemsForMap(mapId: Long)

    @Query("DELETE FROM warehouse_items WHERE mapId = :mapId AND upc NOT IN (:upcs)")
    suspend fun deleteItemsNotIn(mapId: Long, upcs: List<String>)

    @Query("SELECT COUNT(*) FROM warehouse_items WHERE mapId = :mapId")
    suspend fun countItemsForMap(mapId: Long): Int

    // === Per-Map 6-Wheel Cart Return Queue ===

    @Query(
        """
        SELECT
            c.id AS id,
            c.mapId AS mapId,
            c.upc AS upc,
            c.quantity AS quantity,
            c.isReturned AS isReturned,
            c.note AS note,
            c.addedAt AS addedAt,
            c.returnedAt AS returnedAt,
            i.mapId AS item_mapId,
            i.upc AS item_upc,
            i.sku AS item_sku,
            i.name AS item_name,
            i.brand AS item_brand,
            i.unitSize AS item_unitSize,
            i.department AS item_department,
            i.departmentCode AS item_departmentCode,
            i.aisle AS item_aisle,
            i.shelfNumber AS item_shelfNumber,
            i.bayCode AS item_bayCode,
            i.positionType AS item_positionType,
            i.endcapLabel AS item_endcapLabel,
            i.gridX AS item_gridX,
            i.gridY AS item_gridY,
            i.isPerishable AS item_isPerishable,
            i.isBulky AS item_isBulky,
            i.isCustom AS item_isCustom,
            i.updatedAt AS item_updatedAt
        FROM cart_return_items c
        INNER JOIN warehouse_items i ON c.mapId = i.mapId AND c.upc = i.upc
        WHERE c.mapId = :mapId
        ORDER BY c.isReturned ASC, c.addedAt DESC
        """,
    )
    fun observeCartWithItemsForMap(mapId: Long): Flow<List<CartReturnWithItem>>

    @Query("SELECT * FROM cart_return_items WHERE mapId = :mapId AND upc = :upc LIMIT 1")
    suspend fun getCartEntryByUpc(mapId: Long, upc: String): CartReturnEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartEntry(entry: CartReturnEntity)

    @Query("UPDATE cart_return_items SET isReturned = :isReturned, returnedAt = :returnedAt WHERE id = :id")
    suspend fun updateCartReturned(id: Long, isReturned: Boolean, returnedAt: Long?)

    @Query("UPDATE cart_return_items SET quantity = :quantity WHERE id = :id")
    suspend fun updateCartQuantity(id: Long, quantity: Int)

    @Query("DELETE FROM cart_return_items WHERE id = :id")
    suspend fun deleteCartEntry(id: Long)

    @Query("DELETE FROM cart_return_items WHERE mapId = :mapId AND isReturned = 1")
    suspend fun clearReturnedCartItemsForMap(mapId: Long)

    @Query("DELETE FROM cart_return_items WHERE mapId = :mapId")
    suspend fun clearAllCartItemsForMap(mapId: Long)
}
