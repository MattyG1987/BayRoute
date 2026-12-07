package com.example

import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseSeedLoader
import com.example.data.local.WarehouseTestSeedPayload
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.routing.FloorplanImageAnalyzer
import com.example.routing.StartOptionSource
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class WarehousePathfinderTest {

    private fun loadSeedPayload(): WarehouseTestSeedPayload {
        val file = listOf(
            File("src/debug/assets/test_warehouse_seed.json"),
            File("app/src/debug/assets/test_warehouse_seed.json"),
        ).firstOrNull { it.exists() }
            ?: error("Could not find src/debug/assets/test_warehouse_seed.json")
        return WarehouseSeedLoader.parseSeedJson(file.readText())
            ?: error("Could not parse test_warehouse_seed.json")
    }

    @Test
    fun allDebugJsonSeedItemsHaveWalkableCoordinates() {
        val seed = loadSeedPayload()
        assertTrue("Debug seed should include sample items", seed.items.isNotEmpty())
        seed.items.map { it.toEntity() }.forEach { item ->
            assertTrue(
                "Item ${item.name} (${item.upc}) at (${item.gridX}, ${item.gridY}) is blocked!",
                WarehouseFloorplan.isWalkable(seed.layout, item.gridX, item.gridY),
            )
        }
    }

    @Test
    fun suggestCoordinatesAlwaysReturnsWalkableCellForCustomLayout() {
        val seed = loadSeedPayload()
        val aisles = WarehouseFloorplan.availableAislesFor(seed.layout)
        val depts = seed.layout.departments.map { it.displayName }
        aisles.forEach { aisle ->
            PositionType.entries.forEach { pos ->
                depts.forEach { dept ->
                    val point = WarehouseFloorplan.suggestCoordinates(seed.layout, aisle, pos, dept)
                    assertTrue(
                        "Suggested point ($point) for $aisle / $pos / $dept must be walkable",
                        WarehouseFloorplan.isWalkable(seed.layout, point.x, point.y),
                    )
                }
            }
        }
    }

    @Test
    fun shortestPathFollowsWalkableAdjacentCells() {
        val seed = loadSeedPayload()
        val startOption = WarehouseFloorplan.resolveActiveStartOption(
            layout = seed.layout,
            selectedStartId = "saved:start_registers",
        )
        val start = startOption.point
        val freezerItem = seed.items.first { it.department.contains("Frozen", ignoreCase = true) }.toEntity()
        val goal = GridPoint(freezerItem.gridX, freezerItem.gridY)

        val path = WarehousePathfinder.findShortestPath(seed.layout, start, goal)
        assertTrue("Path should contain multiple steps", path.size > 5)
        assertEquals(start, path.first())
        assertEquals(goal, path.last())

        for (i in path.indices) {
            val pt = path[i]
            assertTrue("Step $pt must be walkable", WarehouseFloorplan.isWalkable(seed.layout, pt.x, pt.y))
            if (i > 0) {
                val prev = path[i - 1]
                val manhattan = abs(pt.x - prev.x) + abs(pt.y - prev.y)
                assertEquals("Adjacent path steps must differ by 1 cell", 1, manhattan)
            }
        }
    }

    @Test
    fun optimalCartRouteResumesFromLastReturnedItemInsteadOfRestartingFromStartZone() {
        val seed = loadSeedPayload()
        val entities = seed.items.map { it.toEntity() }
        val water = entities.first { it.aisle == "Aisle 5" }
        val coffee = entities.first { it.aisle == "Aisle 3" }
        val olderReturned = entities.first { it.aisle == "Aisle 1" }
        val lastReturned = entities.first { it.aisle == "Aisle 8" }

        val cartEntries = listOf(
            CartReturnWithItem(CartReturnEntity(id = 1, upc = water.upc, quantity = 2, isReturned = false), water),
            CartReturnWithItem(CartReturnEntity(id = 2, upc = coffee.upc, quantity = 1, isReturned = false), coffee),
            CartReturnWithItem(
                CartReturnEntity(id = 3, upc = olderReturned.upc, quantity = 1, isReturned = true, returnedAt = 1000L),
                olderReturned,
            ),
            CartReturnWithItem(
                CartReturnEntity(id = 4, upc = lastReturned.upc, quantity = 1, isReturned = true, returnedAt = 5000L),
                lastReturned,
            ),
        )

        val startOption = WarehouseFloorplan.resolveActiveStartOption(
            layout = seed.layout,
            selectedStartId = null,
        )
        val plan = WarehousePathfinder.buildOptimalCartRoute(
            layout = seed.layout,
            startOption = startOption,
            cartItems = cartEntries,
            coldPriorityFirst = true,
        )

        val expectedOrigin = WarehouseFloorplan.nearestWalkable(
            seed.layout,
            GridPoint(lastReturned.gridX, lastReturned.gridY),
        )
        assertEquals(lastReturned.name, plan.resumedFromItemName)
        assertEquals(expectedOrigin, plan.currentOrigin)
        assertEquals(2, plan.stops.size)
        assertEquals(expectedOrigin, plan.fullPath.first())
        assertFalse(
            "Already-returned items must be excluded from pending stops",
            plan.stops.flatMap { it.items }.any { it.item.upc == lastReturned.upc },
        )
    }

    @Test
    fun horizontalRackSupportsLeftAndRightEndcapsAndNonSquareLargeResize() {
        val horizontalRack = WarehouseZoneBlock(
            id = "h_rack_1",
            label = "Aisle 1 / 2",
            subLabel = "Horiz Rack",
            xStart = 8,
            yStart = 8,
            xEnd = 24,
            yEnd = 10,
            kind = ZoneKind.RACK,
            orientation = ElementOrientation.HORIZONTAL,
            showEndcaps = true,
            blocksPath = true,
        )
        val wall = WarehouseZoneBlock(
            id = "wall_mid",
            label = "WALL 1",
            subLabel = "Divider",
            xStart = 12,
            yStart = 13,
            xEnd = 20,
            yEnd = 13,
            kind = ZoneKind.WALL,
            blocksPath = true,
        )
        val wideLayout = WarehouseFloorplan.createEmptyLayout(64, 28).copy(
            zones = listOf(horizontalRack, wall),
            standardAisleTags = listOf("Aisle 1", "Aisle 2"),
        )

        val encoded = WarehouseFloorplan.encodeLayout(wideLayout)
        val decoded = WarehouseFloorplan.decodeLayout(encoded)
        assertEquals(64, decoded.gridWidth)
        assertEquals(28, decoded.gridHeight)
        assertEquals(ElementOrientation.HORIZONTAL, decoded.zones.first().effectiveOrientation())
        assertEquals(listOf("Aisle 1", "Aisle 2"), decoded.standardAisleTags)

        val leftEndcapPoint = WarehouseFloorplan.suggestCoordinates(
            decoded,
            aisle = "Aisle 1",
            positionType = PositionType.LEFT_ENDCAP,
            departmentName = "Grocery",
        )
        val rightEndcapPoint = WarehouseFloorplan.suggestCoordinates(
            decoded,
            aisle = "Aisle 1",
            positionType = PositionType.RIGHT_ENDCAP,
            departmentName = "Grocery",
        )
        assertTrue(WarehouseFloorplan.isWalkable(decoded, leftEndcapPoint.x, leftEndcapPoint.y))
        assertTrue(WarehouseFloorplan.isWalkable(decoded, rightEndcapPoint.x, rightEndcapPoint.y))
        assertTrue("Left endcap should be on the left side of the rack", leftEndcapPoint.x < rightEndcapPoint.x)
    }

    @Test
    fun pathfinderRoutesAroundCustomPlacedWallObstacle() {
        val base = WarehouseFloorplan.createEmptyLayout(width = 24, height = 20)
        val withWall = base.copy(
            zones = listOf(
                WarehouseZoneBlock(
                    id = "interior_wall",
                    label = "WALL 1",
                    subLabel = "Divider",
                    xStart = 11,
                    yStart = 4,
                    xEnd = 11,
                    yEnd = 15,
                    kind = ZoneKind.WALL,
                    blocksPath = true,
                ),
            ),
        )
        val start = GridPoint(6, 10)
        val goal = GridPoint(16, 10)
        val path = WarehousePathfinder.findShortestPath(withWall, start, goal)

        assertTrue("Path should detour around interior wall", path.size > 12)
        assertEquals(start, path.first())
        assertEquals(goal, path.last())
        assertTrue(
            "No step in path may intersect structural wall",
            path.all { pt -> WarehouseFloorplan.isWalkable(withWall, pt.x, pt.y) },
        )
    }

    @Test
    fun floorplanImageAnalyzerDetectsWallsAndHorizontalVerticalRacks() {
        val w = 24
        val h = 20
        val occupied = Array(h) { BooleanArray(w) }

        // Thin horizontal top structural wall (x = 3..14, y = 2 -> 12x1 thin wall)
        for (x in 3..14) occupied[2][x] = true

        // Horizontal rack block (x = 4..11, y = 6..7 -> 8x2)
        for (y in 6..7) {
            for (x in 4..11) occupied[y][x] = true
        }

        // Vertical rack block (x = 16..17, y = 6..13 -> 2x8)
        for (y in 6..13) {
            for (x in 16..17) occupied[y][x] = true
        }

        val result = FloorplanImageAnalyzer.analyzeOccupancyGrid(occupied, w, h)
        assertEquals(1, result.wallCount)
        assertEquals(2, result.rackCount)
        assertEquals(1, result.horizontalRackCount)
        assertEquals(1, result.verticalRackCount)
        assertTrue(result.aisleAnchors.size >= 2)
    }

    @Test
    fun startOptionsSyncWithSavedStartsDepartmentsFloorElementsAndSelections() {
        val customRack = WarehouseZoneBlock(
            id = "rack_custom",
            label = "Bulk Coffee Rack",
            subLabel = "Aisle C1",
            xStart = 8,
            yStart = 8,
            xEnd = 14,
            yEnd = 9,
            kind = ZoneKind.RACK,
            orientation = ElementOrientation.HORIZONTAL,
        )
        val wallBlock = WarehouseZoneBlock(
            id = "wall_only",
            label = "Exterior Wall",
            subLabel = "",
            xStart = 2,
            yStart = 2,
            xEnd = 6,
            yEnd = 2,
            kind = ZoneKind.WALL,
        )
        val customDept = FloorDepartmentDefinition(
            id = "dept_bakery",
            displayName = "Artisan Bakery",
            shortCode = "BAKE",
            defaultAisleHint = "Bulk Coffee Rack",
            isPerishableDefault = true,
        )
        val savedStart = FloorStartLocation(
            id = "start_dock",
            label = "Loading Dock Door 3",
            x = 18,
            y = 16,
        )
        val layout = WarehouseFloorplan.createEmptyLayout(24, 20).copy(
            zones = listOf(customRack, wallBlock),
            departments = listOf(customDept),
            startLocations = listOf(savedStart),
            defaultStartLocationId = savedStart.id,
        )

        val options = WarehouseFloorplan.resolveStartOptions(
            layout = layout,
            departments = layout.departments,
            selectedFloorPoint = GridPoint(10, 11),
            selectedZoneId = customRack.id,
        )

        assertTrue(options.any { it.source == StartOptionSource.SELECTED_POSITION && it.label.contains("Bulk Coffee Rack") })
        assertTrue(options.any { it.source == StartOptionSource.SAVED_START && it.label == "Loading Dock Door 3" })
        assertTrue(options.any { it.source == StartOptionSource.DEPARTMENT && it.label.contains("Artisan Bakery") })
        assertTrue(options.any { it.source == StartOptionSource.FLOOR_ELEMENT && it.label == "Bulk Coffee Rack" })
        assertFalse(
            "Structural walls should not appear as start location elements",
            options.any { it.id == "zone:${wallBlock.id}" },
        )

        val defaultActive = WarehouseFloorplan.resolveActiveStartOption(
            layout = layout,
            selectedStartId = null,
            departments = layout.departments,
        )
        assertEquals("saved:${savedStart.id}", defaultActive.id)
        assertEquals(GridPoint(18, 16), defaultActive.point)
    }
}
