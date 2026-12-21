package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseRepository
import com.example.data.local.WarehouseDatabase
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseSeedLoader
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.PositionType
import com.example.data.preferences.CartPreferences
import com.example.routing.FloorZoneTypeDefinition
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiMapDatabaseRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: WarehouseDatabase
    private lateinit var repository: WarehouseRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, WarehouseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WarehouseRepository(db.warehouseDao(), CartPreferences(context), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun eachWarehouseMapMaintainsIsolatedCatalogCustomMetadataAndCart() = runBlocking {
        repository.ensureSeeded()

        val customLayout = WarehouseFloorplan.createEmptyLayout(48, 24).copy(
            zones = listOf(
                WarehouseZoneBlock(
                    id = "horiz_rack",
                    label = "BEV RACK",
                    subLabel = "Aisle 1",
                    xStart = 4,
                    yStart = 6,
                    xEnd = 16,
                    yEnd = 7,
                    kind = ZoneKind.RACK,
                    orientation = ElementOrientation.HORIZONTAL,
                    showEndcaps = true,
                ),
                WarehouseZoneBlock(
                    id = "div_wall",
                    label = "FIRE WALL",
                    subLabel = "Barrier",
                    xStart = 20,
                    yStart = 2,
                    xEnd = 20,
                    yEnd = 14,
                    kind = ZoneKind.WALL,
                ),
            ),
            standardAisleTags = listOf("Row East-1", "Row East-2"),
            departments = listOf(
                FloorDepartmentDefinition(
                    id = "custom_bev",
                    displayName = "Cold Beverages",
                    shortCode = "BEV",
                    defaultAisleHint = "Row East-1",
                    isPerishableDefault = true,
                ),
            ),
            customZoneTypes = listOf(
                FloorZoneTypeDefinition(
                    id = "staging_bay",
                    name = "Pallet Staging",
                    baseKind = ZoneKind.CHECKOUT,
                    defaultLabel = "STAGE",
                    blocksPath = false,
                ),
            ),
            defaultStartLocationId = "start_east_desk",
            startLocations = listOf(
                FloorStartLocation(
                    id = "start_east_desk",
                    label = "East Staging Gate",
                    x = 18,
                    y = 12,
                    linkedDepartmentId = "custom_bev",
                ),
            ),
        )
        val map2Id = repository.createMap(
            name = "Westside Express #208",
            storeCode = "EXP-208",
            layout = customLayout,
            catalogSeedOption = CatalogSeedOption.EMPTY,
        )

        val seed = WarehouseSeedLoader.loadDebugSeed(context)!!
        val seedItem = seed.items.first { it.aisle == "Aisle 5" }
        val sharedUpc = seedItem.upc
        val map1Item = repository.lookupBarcode(1L, sharedUpc)
        assertNotNull(map1Item)
        assertEquals("Aisle 5", map1Item!!.aisle)

        // Initially absent in empty Map 2
        assertNull(repository.lookupBarcode(map2Id, sharedUpc))

        // Add the same UPC at custom department & horizontal endcap in Map 2
        repository.saveWarehouseItem(
            WarehouseItemEntity(
                mapId = map2Id,
                upc = sharedUpc,
                sku = "990042",
                name = "Sparkling Water 35pk",
                brand = "Club Bev",
                unitSize = "35 Cans",
                department = "Cold Beverages",
                departmentCode = "BEV",
                aisle = "Row East-1",
                shelfNumber = "Left Endcap",
                bayCode = "E1-L",
                positionType = PositionType.LEFT_ENDCAP,
                endcapLabel = "Left Endcap",
                gridX = 3,
                gridY = 6,
                isPerishable = true,
                isBulky = true,
                isCustom = true,
                updatedAt = System.currentTimeMillis(),
            ),
        )

        val map1After = repository.lookupBarcode(1L, sharedUpc)
        val map2After = repository.lookupBarcode(map2Id, sharedUpc)
        assertEquals("Aisle 5", map1After!!.aisle)
        assertEquals("Row East-1", map2After!!.aisle)
        assertEquals("Cold Beverages", map2After.department)
        assertEquals("BEV", map2After.departmentCode)

        // Verify per-map custom floorplan metadata round-trips from Room
        val savedMap2 = repository.allMaps.first().first { it.id == map2Id }
        val decodedMap2Layout = WarehouseFloorplan.decodeLayout(savedMap2.layoutJson)
        assertEquals(48, decodedMap2Layout.gridWidth)
        assertEquals(24, decodedMap2Layout.gridHeight)
        assertEquals(listOf("Row East-1", "Row East-2"), decodedMap2Layout.standardAisleTags)
        assertEquals(listOf("Cold Beverages"), decodedMap2Layout.departments.map { it.displayName })
        assertEquals(listOf("Pallet Staging"), decodedMap2Layout.customZoneTypes.map { it.name })

        // Verify cart queues remain completely isolated per map
        repository.addToCart(1L, sharedUpc, incrementBy = 2)
        repository.addToCart(map2Id, sharedUpc, incrementBy = 1)
        val cart1 = repository.observeCartItems(1L).first()
        val cart2 = repository.observeCartItems(map2Id).first()
        assertEquals(1, cart1.size)
        assertEquals(2, cart1.first().cartEntry.quantity)
        assertEquals(1, cart2.size)
        assertEquals(1, cart2.first().cartEntry.quantity)

        // Updating map 2 floor layout snaps items off newly placed obstacles automatically
        val layoutWithRackOverItem = customLayout.copy(
            zones = customLayout.zones + WarehouseZoneBlock(
                id = "blocker",
                label = "NEW WALL",
                subLabel = "Blocked",
                xStart = 3,
                yStart = 6,
                xEnd = 3,
                yEnd = 6,
                kind = ZoneKind.WALL,
            ),
        )
        repository.saveMapLayout(map2Id, layoutWithRackOverItem)
        val relocated = repository.lookupBarcode(map2Id, sharedUpc)!!
        assertTrue(
            "Item should snap to a nearby walkable cell when its previous pin is covered by a wall",
            WarehouseFloorplan.isWalkable(layoutWithRackOverItem, relocated.gridX, relocated.gridY),
        )

        // Verify start locations & XML round-trip through repository
        val exportedXml = repository.buildWarehouseXml(
            mapId = map2Id,
            includeFloorplan = true,
            includeCatalog = true,
        )!!
        val parsedBundle = com.example.data.WarehouseXmlCodec.parseFromXml(exportedXml)
        val parsedLayout = parsedBundle.layout!!
        assertEquals(listOf("East Staging Gate"), parsedLayout.startLocations.map { it.label })
        assertEquals("start_east_desk", parsedLayout.defaultStartLocationId)

        val importedMapId = repository.importXmlBundle(
            bundle = parsedBundle,
            createNewMap = true,
            targetMapId = null,
            customMapName = "Imported Eastside #305",
            customStoreCode = "EXP-305",
        )!!
        val importedItem = repository.lookupBarcode(importedMapId, sharedUpc)
        assertNotNull(importedItem)
        assertEquals("Row East-1", importedItem!!.aisle)
        val importedMapEntity = repository.allMaps.first().first { it.id == importedMapId }
        val importedLayout = WarehouseFloorplan.decodeLayout(importedMapEntity.layoutJson)
        assertEquals(listOf("East Staging Gate"), importedLayout.startLocations.map { it.label })
    }
}
