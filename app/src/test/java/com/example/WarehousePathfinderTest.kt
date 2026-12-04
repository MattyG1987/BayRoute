package com.example

import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseSeedCatalog
import com.example.data.model.Department
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.data.model.StartZone
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WarehousePathfinderTest {

    @Test
    fun allSeedCatalogItemsHaveWalkableCoordinates() {
        WarehouseSeedCatalog.initialItems.forEach { item ->
            assertTrue(
                "Item ${item.name} (${item.upc}) at (${item.gridX}, ${item.gridY}) is blocked!",
                WarehouseFloorplan.isWalkable(item.gridX, item.gridY),
            )
        }
    }

    @Test
    fun suggestCoordinatesAlwaysReturnsWalkableCell() {
        WarehouseFloorplan.availableAisles.forEach { aisle ->
            PositionType.entries.forEach { pos ->
                Department.entries.forEach { dept ->
                    val point = WarehouseFloorplan.suggestCoordinates(aisle, pos, dept)
                    assertTrue(
                        "Suggested point ($point) for $aisle / $pos / $dept must be walkable",
                        WarehouseFloorplan.isWalkable(point.x, point.y),
                    )
                }
            }
        }
    }

    @Test
    fun shortestPathFollowsWalkableAdjacentCells() {
        val start = GridPoint(StartZone.FRONT_REGISTERS.gridX, StartZone.FRONT_REGISTERS.gridY)
        val freezerItem = WarehouseSeedCatalog.initialItems.first { it.department == Department.FREEZER }
        val goal = GridPoint(freezerItem.gridX, freezerItem.gridY)

        val path = WarehousePathfinder.findShortestPath(start, goal)
        assertTrue("Path should contain multiple steps", path.size > 5)
        assertEquals(start, path.first())
        assertEquals(goal, path.last())

        for (i in path.indices) {
            val pt = path[i]
            assertTrue("Step $pt must be walkable", WarehouseFloorplan.isWalkable(pt.x, pt.y))
            if (i > 0) {
                val prev = path[i - 1]
                val manhattan = abs(pt.x - prev.x) + abs(pt.y - prev.y)
                assertEquals("Adjacent path steps must differ by 1 cell", 1, manhattan)
            }
        }
    }

    @Test
    fun optimalCartRoutePrioritizesColdChainAndGroupsSharedStops() {
        val water = WarehouseSeedCatalog.initialItems.first { it.aisle == "Aisle 5" }
        val eggs = WarehouseSeedCatalog.initialItems.first { it.department == Department.PRODUCE_COOLER }
        val coffee = WarehouseSeedCatalog.initialItems.first { it.aisle == "Aisle 3" }
        val returnedItem = WarehouseSeedCatalog.initialItems.first { it.aisle == "Aisle 8" }

        val cartEntries = listOf(
            CartReturnWithItem(CartReturnEntity(id = 1, upc = water.upc, quantity = 2, isReturned = false), water),
            CartReturnWithItem(CartReturnEntity(id = 2, upc = eggs.upc, quantity = 1, isReturned = false), eggs),
            CartReturnWithItem(CartReturnEntity(id = 3, upc = coffee.upc, quantity = 1, isReturned = false), coffee),
            CartReturnWithItem(CartReturnEntity(id = 4, upc = returnedItem.upc, quantity = 1, isReturned = true), returnedItem),
        )

        val plan = WarehousePathfinder.buildOptimalCartRoute(
            startZone = StartZone.FRONT_REGISTERS,
            cartItems = cartEntries,
            coldPriorityFirst = true,
        )

        assertEquals(3, plan.stops.size)
        assertTrue("Cold-chain item should be Stop #1 when coldPriorityFirst=true", plan.stops.first().items.any { it.item.isPerishable })
        assertFalse("Already-returned items should be excluded from route stops", plan.stops.flatMap { it.items }.any { it.item.upc == returnedItem.upc })
        assertTrue("Full path should be non-empty", plan.fullPath.isNotEmpty())
    }

    @Test
    fun floorplanLayoutJsonRoundTripAndResizePreserveZones() {
        val compact = WarehouseFloorplan.createCompactLayout()
        val encoded = WarehouseFloorplan.encodeLayout(compact)
        val decoded = WarehouseFloorplan.decodeLayout(encoded)
        assertEquals(compact.gridWidth, decoded.gridWidth)
        assertEquals(compact.gridHeight, decoded.gridHeight)
        assertEquals(compact.zones, decoded.zones)
        assertEquals(compact.aisleAnchors, decoded.aisleAnchors)

        val resized = WarehouseFloorplan.resizeLayout(compact, newWidth = 18, newHeight = 20)
        assertEquals(18, resized.gridWidth)
        assertEquals(20, resized.gridHeight)
        assertTrue(resized.zones.all { it.xEnd <= 16 && it.yEnd <= 18 })
    }

    @Test
    fun pathfinderRoutesAroundCustomPlacedRackObstacle() {
        val base = WarehouseFloorplan.createBlankLayout(width = 20, height = 24)
        val withObstacle = base.copy(
            zones = base.zones + com.example.routing.WarehouseZoneBlock(
                id = "custom_wall",
                label = "NEW RACK",
                subLabel = "A1 / A2",
                xStart = 8,
                yStart = 8,
                xEnd = 12,
                yEnd = 16,
                kind = com.example.routing.ZoneKind.RACK,
            ),
        )
        val start = GridPoint(5, 12)
        val goal = GridPoint(15, 12)
        val path = WarehousePathfinder.findShortestPath(withObstacle, start, goal)

        assertTrue("Path should navigate around custom rack", path.size > 10)
        assertEquals(start, path.first())
        assertEquals(goal, path.last())
        assertTrue(
            "No step in path may intersect custom rack",
            path.all { pt -> WarehouseFloorplan.isWalkable(withObstacle, pt.x, pt.y) },
        )
    }
}
