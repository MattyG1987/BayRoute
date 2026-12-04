package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseRepository
import com.example.data.local.WarehouseDatabase
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.Department
import com.example.data.model.PositionType
import com.example.data.preferences.CartPreferences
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

    private lateinit var db: WarehouseDatabase
    private lateinit var repository: WarehouseRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WarehouseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WarehouseRepository(db.warehouseDao(), CartPreferences(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun eachWarehouseMapMaintainsIsolatedCatalogLocationsAndCart() = runBlocking {
        repository.ensureSeeded()

        val compactLayout = WarehouseFloorplan.createCompactLayout()
        val map2Id = repository.createMap(
            name = "Westside Express #208",
            storeCode = "EXP-208",
            layout = compactLayout,
            catalogSeedOption = CatalogSeedOption.EMPTY,
        )

        val seedItem = com.example.data.local.WarehouseSeedCatalog.initialItems.first { it.aisle == "Aisle 5" }
        val sharedUpc = seedItem.upc
        val map1Item = repository.lookupBarcode(1L, sharedUpc)
        assertNotNull(map1Item)
        assertEquals("Aisle 5", map1Item!!.aisle)

        // Initially absent in empty Map 2
        assertNull(repository.lookupBarcode(map2Id, sharedUpc))

        // Add the exact same UPC at a completely different aisle & grid coordinate in Map 2
        repository.saveWarehouseItem(
            WarehouseItemEntity(
                mapId = map2Id,
                upc = sharedUpc,
                sku = "990042",
                name = "Sparkling Water 35pk",
                brand = "Club Bev",
                unitSize = "35 Cans",
                department = Department.BEVERAGES,
                aisle = "Aisle 1",
                shelfNumber = "Endcap North",
                bayCode = "E1-N",
                positionType = PositionType.BACK_ENDCAP,
                endcapLabel = "North Endcap",
                gridX = 2,
                gridY = 6,
                isPerishable = false,
                isBulky = true,
                isCustom = true,
                updatedAt = System.currentTimeMillis(),
            ),
        )

        val map1After = repository.lookupBarcode(1L, sharedUpc)
        val map2After = repository.lookupBarcode(map2Id, sharedUpc)
        assertEquals("Aisle 5", map1After!!.aisle)
        assertEquals("Aisle 1", map2After!!.aisle)
        assertEquals(2, map2After.gridX)
        assertEquals(6, map2After.gridY)

        // Verify cart queues remain completely isolated per map
        repository.addToCart(1L, sharedUpc, incrementBy = 2)
        repository.addToCart(map2Id, sharedUpc, incrementBy = 1)
        val cart1 = repository.observeCartItems(1L).first()
        val cart2 = repository.observeCartItems(map2Id).first()
        assertEquals(1, cart1.size)
        assertEquals(2, cart1.first().cartEntry.quantity)
        assertEquals("Aisle 5", cart1.first().item.aisle)
        assertEquals(1, cart2.size)
        assertEquals(1, cart2.first().cartEntry.quantity)
        assertEquals("Aisle 1", cart2.first().item.aisle)

        // Updating map 2 floor layout snaps items off newly placed obstacles automatically
        val layoutWithRackOverItem = compactLayout.copy(
            zones = compactLayout.zones + WarehouseZoneBlock(
                id = "blocker",
                label = "NEW RACK",
                subLabel = "Blocked",
                xStart = 2,
                yStart = 6,
                xEnd = 2,
                yEnd = 6,
                kind = ZoneKind.RACK,
            ),
        )
        repository.saveMapLayout(map2Id, layoutWithRackOverItem)
        val relocated = repository.lookupBarcode(map2Id, sharedUpc)!!
        assertTrue(
            "Item should snap to a nearby walkable cell when its previous pin is covered by a rack",
            WarehouseFloorplan.isWalkable(layoutWithRackOverItem, relocated.gridX, relocated.gridY),
        )
    }
}
