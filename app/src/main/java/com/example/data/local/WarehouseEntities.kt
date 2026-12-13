package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.PositionType

const val DEFAULT_WAREHOUSE_MAP_ID = 1L

@Entity(tableName = "warehouse_maps")
data class WarehouseMapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val storeCode: String,
    val gridWidth: Int = 26,
    val gridHeight: Int = 32,
    val layoutJson: String,
    val linkedSheetId: String? = null,
    val linkedSheetName: String? = null,
    val linkedSheetUrl: String? = null,
    val lastSheetSyncAt: Long? = null,
    val lastBluetoothSyncAt: Long? = null,
    val lastSyncedPeerName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class MapItemCount(
    val mapId: Long,
    val itemCount: Int,
)

@Entity(
    tableName = "warehouse_items",
    primaryKeys = ["mapId", "upc"],
    foreignKeys = [
        ForeignKey(
            entity = WarehouseMapEntity::class,
            parentColumns = ["id"],
            childColumns = ["mapId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mapId"]),
        Index(value = ["sku"]),
        Index(value = ["aisle"]),
        Index(value = ["department"]),
    ],
)
data class WarehouseItemEntity(
    val mapId: Long = DEFAULT_WAREHOUSE_MAP_ID,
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
    val positionType: PositionType,
    val endcapLabel: String? = null,
    val gridX: Int,
    val gridY: Int,
    val isPerishable: Boolean = false,
    val isBulky: Boolean = false,
    val isCustom: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "cart_return_items",
    foreignKeys = [
        ForeignKey(
            entity = WarehouseItemEntity::class,
            parentColumns = ["mapId", "upc"],
            childColumns = ["mapId", "upc"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mapId"]),
        Index(value = ["mapId", "upc"], unique = true),
    ],
)
data class CartReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mapId: Long = DEFAULT_WAREHOUSE_MAP_ID,
    val upc: String,
    val quantity: Int = 1,
    val isReturned: Boolean = false,
    val note: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val returnedAt: Long? = null,
)

data class CartReturnWithItem(
    @Embedded val cartEntry: CartReturnEntity,
    @Embedded(prefix = "item_") val item: WarehouseItemEntity,
)
