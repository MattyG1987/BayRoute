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
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WarehouseConverters {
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
    version = 6,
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
                val blankLayout = WarehouseFloorplan.blankLayout
                val layoutJson = WarehouseFloorplan.encodeLayout(blankLayout)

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
                    put("name", "Warehouse #1")
                    put("storeCode", "WH-1")
                    put("gridWidth", blankLayout.gridWidth)
                    put("gridHeight", blankLayout.gridHeight)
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

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `warehouse_items` ADD COLUMN `departmentCode` TEXT NOT NULL DEFAULT ''",
                )
                val legacyMap = mapOf(
                    "PRODUCE_COOLER" to ("Walk-In Produce & Dairy" to "COOL"),
                    "FREEZER" to ("Frozen Foods" to "FRZ"),
                    "BAKERY_DELI" to ("Bakery, Meat & Deli" to "DELI"),
                    "BEVERAGES" to ("Beverages & Water" to "BEV"),
                    "DRY_GROCERY" to ("Dry Grocery & Canned" to "GROC"),
                    "SNACKS_CANDY" to ("Snacks, Coffee & Candy" to "SNCK"),
                    "HEALTH_BEAUTY" to ("Health, Beauty & Pharmacy" to "HBC"),
                    "APPAREL_HOME" to ("Apparel & Home Goods" to "HOME"),
                    "PAPER_CLEANING" to ("Paper & Cleaning" to "PAPR"),
                    "HARDLINES_AUTO" to ("Hardware, Auto & Tools" to "AUTO"),
                    "ELECTRONICS" to ("Electronics & Office" to "ELEC"),
                    "SEASONAL_PATIO" to ("Seasonal & Action Alley" to "SEAS"),
                )
                legacyMap.forEach { (enumName, pair) ->
                    db.execSQL(
                        "UPDATE `warehouse_items` SET `department` = ?, `departmentCode` = ? WHERE `department` = ?",
                        arrayOf(pair.first, pair.second, enumName),
                    )
                }
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `linkedSheetId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `linkedSheetName` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `linkedSheetUrl` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `lastSheetSyncAt` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `lastBluetoothSyncAt` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `warehouse_maps` ADD COLUMN `lastSyncedPeerName` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Back up child tables before dropping parent to avoid ON DELETE CASCADE data loss
                db.execSQL("CREATE TEMP TABLE `temp_warehouse_items` AS SELECT * FROM `warehouse_items`")
                db.execSQL("CREATE TEMP TABLE `temp_cart_return_items` AS SELECT * FROM `cart_return_items`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `warehouse_maps_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `storeCode` TEXT NOT NULL,
                        `gridWidth` INTEGER NOT NULL,
                        `gridHeight` INTEGER NOT NULL,
                        `layoutJson` TEXT NOT NULL,
                        `lastBluetoothSyncAt` INTEGER,
                        `lastSyncedPeerName` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `warehouse_maps_new` (
                        `id`, `name`, `storeCode`, `gridWidth`, `gridHeight`,
                        `layoutJson`, `lastBluetoothSyncAt`, `lastSyncedPeerName`,
                        `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `name`, `storeCode`, `gridWidth`, `gridHeight`,
                        `layoutJson`, `lastBluetoothSyncAt`, `lastSyncedPeerName`,
                        `createdAt`, `updatedAt`
                    FROM `warehouse_maps`
                    """.trimIndent(),
                )

                db.execSQL("DROP TABLE `cart_return_items`")
                db.execSQL("DROP TABLE `warehouse_items`")
                db.execSQL("DROP TABLE `warehouse_maps`")
                db.execSQL("ALTER TABLE `warehouse_maps_new` RENAME TO `warehouse_maps`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `warehouse_items` (
                        `mapId` INTEGER NOT NULL,
                        `upc` TEXT NOT NULL,
                        `sku` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `brand` TEXT NOT NULL,
                        `unitSize` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `departmentCode` TEXT NOT NULL,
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
                    INSERT INTO `warehouse_items` (
                        `mapId`, `upc`, `sku`, `name`, `brand`, `unitSize`, `department`, `departmentCode`,
                        `aisle`, `shelfNumber`, `bayCode`, `positionType`, `endcapLabel`,
                        `gridX`, `gridY`, `isPerishable`, `isBulky`, `isCustom`, `updatedAt`
                    )
                    SELECT
                        `mapId`, `upc`, `sku`, `name`, `brand`, `unitSize`, `department`, `departmentCode`,
                        `aisle`, `shelfNumber`, `bayCode`, `positionType`, `endcapLabel`,
                        `gridX`, `gridY`, `isPerishable`, `isBulky`, `isCustom`, `updatedAt`
                    FROM `temp_warehouse_items`
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_mapId` ON `warehouse_items` (`mapId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_sku` ON `warehouse_items` (`sku`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_aisle` ON `warehouse_items` (`aisle`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouse_items_department` ON `warehouse_items` (`department`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cart_return_items` (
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
                    INSERT INTO `cart_return_items` (
                        `id`, `mapId`, `upc`, `quantity`, `isReturned`, `note`, `addedAt`, `returnedAt`
                    )
                    SELECT
                        `id`, `mapId`, `upc`, `quantity`, `isReturned`, `note`, `addedAt`, `returnedAt`
                    FROM `temp_cart_return_items`
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cart_return_items_mapId` ON `cart_return_items` (`mapId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_cart_return_items_mapId_upc` ON `cart_return_items` (`mapId`, `upc`)")

                db.execSQL("DROP TABLE `temp_cart_return_items`")
                db.execSQL("DROP TABLE `temp_warehouse_items`")
            }
        }

        fun getInstance(context: Context): WarehouseDatabase {
            val appCtx = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(appCtx).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): WarehouseDatabase {
            lateinit var db: WarehouseDatabase
            db = Room.databaseBuilder(
                appContext,
                WarehouseDatabase::class.java,
                "bayroute_warehouse.db",
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .addCallback(
                    object : Callback() {
                        override fun onCreate(supportDb: SupportSQLiteDatabase) {
                            super.onCreate(supportDb)
                            CoroutineScope(Dispatchers.IO).launch {
                                val now = System.currentTimeMillis()
                                val debugSeed = WarehouseSeedLoader.loadDebugSeed(appContext)
                                if (debugSeed != null) {
                                    db.warehouseDao().insertMapIgnore(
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
                                    db.warehouseDao().insertAllIgnore(
                                        debugSeed.items.map { it.toEntity(DEFAULT_WAREHOUSE_MAP_ID) },
                                    )
                                } else {
                                    val blankLayout = WarehouseFloorplan.blankLayout
                                    db.warehouseDao().insertMapIgnore(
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
                        }
                    },
                )
                .build()
            return db
        }
    }
}
