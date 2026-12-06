package com.example.data.local

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorLayout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SeedItemPayload(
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
    val positionType: PositionType = PositionType.AISLE_SHELF,
    val endcapLabel: String? = null,
    val gridX: Int = 1,
    val gridY: Int = 1,
    val isPerishable: Boolean = false,
    val isBulky: Boolean = false,
) {
    fun toEntity(mapId: Long = DEFAULT_WAREHOUSE_MAP_ID): WarehouseItemEntity {
        return WarehouseItemEntity(
            mapId = mapId,
            upc = upc,
            sku = sku,
            name = name,
            brand = brand,
            unitSize = unitSize,
            department = department,
            departmentCode = departmentCode.ifBlank {
                department.trim().take(4).uppercase()
            },
            aisle = aisle,
            shelfNumber = shelfNumber,
            bayCode = bayCode,
            positionType = positionType,
            endcapLabel = endcapLabel,
            gridX = gridX,
            gridY = gridY,
            isPerishable = isPerishable,
            isBulky = isBulky,
            isCustom = false,
        )
    }
}

@Serializable
data class WarehouseTestSeedPayload(
    val mapName: String,
    val storeCode: String,
    val layout: WarehouseFloorLayout,
    val items: List<SeedItemPayload>,
)

object WarehouseSeedLoader {
    const val SEED_ASSET_NAME = "test_warehouse_seed.json"

    private val codec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun isDebugSeedAvailable(context: Context): Boolean {
        if (!BuildConfig.DEBUG) return false
        return runCatching {
            context.assets.open(SEED_ASSET_NAME).close()
            true
        }.getOrDefault(false)
    }

    fun loadDebugSeed(context: Context): WarehouseTestSeedPayload? {
        if (!BuildConfig.DEBUG) return null
        return runCatching {
            context.assets.open(SEED_ASSET_NAME).bufferedReader().use { reader ->
                parseSeedJson(reader.readText())
            }
        }.getOrNull()
    }

    fun parseSeedJson(rawJson: String): WarehouseTestSeedPayload? {
        return runCatching {
            codec.decodeFromString(WarehouseTestSeedPayload.serializer(), rawJson)
        }.getOrNull()
    }
}
