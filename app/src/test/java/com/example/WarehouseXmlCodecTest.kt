package com.example

import com.example.data.WarehouseXmlCodec
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.PositionType
import com.example.routing.AisleLabelAnchor
import com.example.routing.FloorZoneTypeDefinition
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WarehouseXmlCodecTest {

    @Test
    fun fullFloorplanAndCatalogRoundTripsThroughXml() {
        val layout = WarehouseFloorplan.createEmptyLayout(52, 30).copy(
            defaultStartLocationId = "start_dock_1",
            startLocations = listOf(
                FloorStartLocation(
                    id = "start_dock_1",
                    label = "Receiving Dock & Carts",
                    x = 4,
                    y = 26,
                    linkedZoneId = "zone_dock",
                    linkedDepartmentId = "dept_cold",
                ),
                FloorStartLocation(
                    id = "start_front",
                    label = "Front Door",
                    x = 24,
                    y = 28,
                ),
            ),
            departments = listOf(
                FloorDepartmentDefinition(
                    id = "dept_cold",
                    displayName = "Dairy & Deli <Fresh>",
                    shortCode = "COLD",
                    defaultAisleHint = "Cooler Row",
                    isPerishableDefault = true,
                ),
            ),
            standardAisleTags = listOf("Cooler Row", "Aisle W1"),
            customZoneTypes = listOf(
                FloorZoneTypeDefinition(
                    id = "zt_pallet",
                    name = "Wide Horizontal Rack",
                    baseKind = ZoneKind.RACK,
                    defaultLabel = "HRACK",
                    defaultSubLabel = "Cross Aisle",
                    defaultWidth = 8,
                    defaultHeight = 2,
                    showEndcaps = true,
                    blocksPath = true,
                    customColorHex = "#33475B",
                ),
            ),
            zones = listOf(
                WarehouseZoneBlock(
                    id = "zone_dock",
                    label = "Receiving & Staging",
                    subLabel = "Dock 1-3",
                    xStart = 2,
                    yStart = 25,
                    xEnd = 6,
                    yEnd = 27,
                    kind = ZoneKind.RETURNS_DESK,
                    orientation = ElementOrientation.HORIZONTAL,
                    showEndcaps = false,
                    blocksPath = false,
                ),
                WarehouseZoneBlock(
                    id = "rack_h1",
                    label = "Aisle W1",
                    subLabel = "Ends",
                    xStart = 10,
                    yStart = 8,
                    xEnd = 20,
                    yEnd = 9,
                    kind = ZoneKind.RACK,
                    orientation = ElementOrientation.HORIZONTAL,
                    showEndcaps = true,
                    blocksPath = true,
                    customColorHex = "#2B3D50",
                    customTypeName = "Wide Horizontal Rack",
                ),
            ),
            aisleAnchors = listOf(
                AisleLabelAnchor(code = "W1", title = "Aisle W1", x = 15.0f, y = 7.0f),
            ),
        )

        val items = listOf(
            WarehouseItemEntity(
                mapId = 1L,
                upc = "012345678905",
                sku = "SKU-905",
                name = "Organic Milk 2-Pack",
                brand = "Meadow Farm & Co",
                unitSize = "2 x 1 Gal",
                department = "Dairy & Deli <Fresh>",
                departmentCode = "COLD",
                aisle = "Cooler Row",
                shelfNumber = "Shelf 1",
                bayCode = "C1-01",
                positionType = PositionType.LEFT_ENDCAP,
                endcapLabel = "Left Endcap",
                gridX = 9,
                gridY = 8,
                isPerishable = true,
                isBulky = true,
                isCustom = true,
                updatedAt = 123456L,
            ),
        )

        val xml = WarehouseXmlCodec.exportToXml(
            mapName = "West Coast Hub #9 & North",
            storeCode = "WH-09",
            layout = layout,
            items = items,
            includeFloorplan = true,
            includeCatalog = true,
        )

        val parsed = WarehouseXmlCodec.parseFromXml(xml)
        assertTrue(parsed.hasFloorplan)
        assertTrue(parsed.hasCatalog)
        assertEquals("West Coast Hub #9 & North", parsed.mapName)
        assertEquals("WH-09", parsed.storeCode)

        val decodedLayout = parsed.layout!!
        assertEquals(52, decodedLayout.gridWidth)
        assertEquals(30, decodedLayout.gridHeight)
        assertEquals("start_dock_1", decodedLayout.defaultStartLocationId)
        assertEquals(2, decodedLayout.startLocations.size)
        assertEquals("Receiving Dock & Carts", decodedLayout.startLocations.first().label)
        assertEquals(listOf("Dairy & Deli <Fresh>"), decodedLayout.departments.map { it.displayName })
        assertEquals(listOf("Cooler Row", "Aisle W1"), decodedLayout.standardAisleTags)
        assertEquals(1, decodedLayout.customZoneTypes.size)
        assertEquals(2, decodedLayout.zones.size)
        assertEquals(ElementOrientation.HORIZONTAL, decodedLayout.zones[1].orientation)
        assertEquals(1, decodedLayout.aisleAnchors.size)

        assertEquals(1, parsed.items.size)
        val item = parsed.items.first()
        assertEquals("012345678905", item.upc)
        assertEquals("Meadow Farm & Co", item.brand)
        assertEquals(PositionType.LEFT_ENDCAP, item.positionType)
        assertEquals(9, item.gridX)
        assertEquals(8, item.gridY)
        assertTrue(item.isPerishable)
        assertTrue(item.isBulky)
    }

    @Test
    fun partialXmlExportsFloorplanOnlyOrCatalogOnly() {
        val layout = WarehouseFloorplan.createEmptyLayout(24, 20)
        val floorOnlyXml = WarehouseXmlCodec.exportToXml(
            mapName = "Layout Only",
            storeCode = "LO-1",
            layout = layout,
            items = emptyList(),
            includeFloorplan = true,
            includeCatalog = false,
        )
        val floorParsed = WarehouseXmlCodec.parseFromXml(floorOnlyXml)
        assertTrue(floorParsed.hasFloorplan)
        assertFalse(floorParsed.hasCatalog)
        assertNotNull(floorParsed.layout)
        assertTrue(floorParsed.items.isEmpty())

        val item = WarehouseItemEntity(
            upc = "044400001112",
            sku = "S-1112",
            name = "Sparkling Water",
            brand = "Pure",
            unitSize = "24-Pk",
            department = "Beverages",
            departmentCode = "BEV",
            aisle = "Aisle 2",
            shelfNumber = "Shelf 2",
            bayCode = "A2-02",
            positionType = PositionType.AISLE_SHELF,
            gridX = 5,
            gridY = 5,
            isPerishable = false,
            isBulky = true,
            isCustom = false,
            updatedAt = 1L,
        )
        val catalogOnlyXml = WarehouseXmlCodec.exportToXml(
            mapName = "Catalog Only",
            storeCode = "CO-1",
            layout = layout,
            items = listOf(item),
            includeFloorplan = false,
            includeCatalog = true,
        )
        val catalogParsed = WarehouseXmlCodec.parseFromXml(catalogOnlyXml)
        assertFalse(catalogParsed.hasFloorplan)
        assertTrue(catalogParsed.hasCatalog)
        assertNull(catalogParsed.layout)
        assertEquals(1, catalogParsed.items.size)
        assertEquals("044400001112", catalogParsed.items.first().upc)
    }

    @Test
    fun invalidXmlThrowsException() {
        val badResult = runCatching { WarehouseXmlCodec.parseFromXml("<not-bayroute><broken></not-bayroute>") }
        assertTrue(badResult.isFailure)
    }
}
