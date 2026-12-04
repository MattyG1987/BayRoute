package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Department
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WarehouseConverters {
    @TypeConverter
    fun fromDepartment(value: Department): String = value.name

    @TypeConverter
    fun toDepartment(value: String): Department =
        runCatching { Department.valueOf(value) }.getOrDefault(Department.DRY_GROCERY)

    @TypeConverter
    fun fromPositionType(value: PositionType): String = value.name

    @TypeConverter
    fun toPositionType(value: String): PositionType =
        runCatching { PositionType.valueOf(value) }.getOrDefault(PositionType.AISLE_SHELF)
}

@Database(
    entities = [
        WarehouseMapEntity::class,
        WarehouseItemEntity::class,
        CartReturnEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(WarehouseConverters::class)
abstract class WarehouseDatabase : RoomDatabase() {
    abstract fun warehouseDao(): WarehouseDao

    companion object {
        @Volatile
        private var INSTANCE: WarehouseDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                val defaultLayout = WarehouseFloorplan.defaultLayout
                val layoutJson = WarehouseFloorplan.encodeLayout(defaultLayout)

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `warehouse_maps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `storeCode` TEXT NOT NULL,
                        `gridWidth` INTEGER NOT NULL,
                        `gridHeight` INTEGER NOT NULL,
                        `layoutJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )

                val mapValues = ContentValues().apply {
                    put("id", DEFAULT_WAREHOUSE_MAP_ID)
                    put("name", "Main Wholesale Club #104")
                    put("storeCode", "CLUB-104")
                    put("gridWidth", defaultLayout.gridWidth)
                    put("gridHeight", defaultLayout.gridHeight)
                    put("layoutJson", layoutJson)
                    put("createdAt", now)
                    put("updatedAt", now)
                }
                db.insert("warehouse_maps", SQLiteDatabase.CONFLICT_IGNORE, mapValues)

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `warehouse_items_new` (
                        `mapId` INTEGER NOT NULL,
                        `upc` TEXT NOT NULL,
                        `sku` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `brand` TEXT NOT NULL,
                        `unitSize` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `aisle` TEXT NOT NULL,
                        `shelfNumber` TEXT NOT NULL,
                        `bayCode` TEXT NOT NULL,
                        `positionType` TEXT NOT NULL,
                        `endcapLabel` TEXT,
                        `gridX` INTEGER NOT NULL,
                        `gridY` INTEGER NOT NULL,
                        `isPerishable` INTEGER NOT NULL,
                        `isBulky` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`mapId`, `upc`),
                        FOREIGN KEY(`mapId`) REFERENCES `warehouse_maps`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `warehouse_items_new` (
                        `mapId`, `upc`, `sku`, `name`, `brand`, `unitSize`, `department`,
                        `aisle`, `shelfNumber`, `bayCode`, `positionType`, `endcapLabel`,
                        `gridX`, `gridY`, `isPerishable`, `isBulky`, `isCustom`, `updatedAt`
                    )
                    SELECT
                        $DEFAULT_WAREHOUSE_MAP_ID, `upc`, `sku`, `name`, `brand`, `unitSize`, `department`,
                        `aisle`, `shelfNumber`, `bayCode`, `positionType`, `endcapLabel`,
                        `gridX`, `gridY`, `isPerishable`, `isBulky`, `isCustom`, `updatedAt`
                    FROM `warehouse_items`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `warehouse_items`")
                db.execSQL("ALTER TABLE `warehouse_items_new` RENAME TO `warehouse_items`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_mapId` ON `warehouse_items` (`mapId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_sku` ON `warehouse_items` (`sku`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_aisle` ON `warehouse_items` (`aisle`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_department` ON `warehouse_items` (`department`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cart_return_items_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `mapId` INTEGER NOT NULL,
                        `upc` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `isReturned` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        `returnedAt` INTEGER,
                        FOREIGN KEY(`mapId`, `upc`) REFERENCES `warehouse_items`(`mapId`, `upc`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `cart_return_items_new` (
                        `id`, `mapId`, `upc`, `quantity`, `isReturned`, `note`, `addedAt`, `returnedAt`
                    )
                    SELECT
                        `id`, $DEFAULT_WAREHOUSE_MAP_ID, `upc`, `quantity`, `isReturned`, `note`, `addedAt`, `returnedAt`
                    FROM `cart_return_items`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `cart_return_items`")
                db.execSQL("ALTER TABLE `cart_return_items_new` RENAME TO `cart_return_items`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cart_return_items_mapId` ON `cart_return_items` (`mapId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_cart_return_items_mapId_upc` ON `cart_return_items` (`mapId`, `upc`)")
            }
        }

        fun getInstance(context: Context): WarehouseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): WarehouseDatabase {
            lateinit var db: WarehouseDatabase
            db = Room.databaseBuilder(
                context.applicationContext,
                WarehouseDatabase::class.java,
                "bayroute_warehouse.db",
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(
                    object : Callback() {
                        override fun onCreate(supportDb: SupportSQLiteDatabase) {
                            super.onCreate(supportDb)
                            CoroutineScope(Dispatchers.IO).launch {
                                val now = System.currentTimeMillis()
                                val defaultLayout = WarehouseFloorplan.defaultLayout
                                db.warehouseDao().insertMapIgnore(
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
                                db.warehouseDao().insertAllIgnore(
                                    WarehouseSeedCatalog.initialItems.map {
                                        it.copy(mapId = DEFAULT_WAREHOUSE_MAP_ID)
                                    },
                                )
                            }
                        }
                    },
                )
                .build()
            return db
        }
    }
}
