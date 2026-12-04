package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseMapEntity
import com.example.data.local.WarehouseSeedCatalog
import com.example.data.model.StartZone
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
import com.example.ui.components.WarehouseManagerSheet
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FloorMapScreen
import com.example.ui.screens.ItemInfoScreen
import com.example.ui.screens.MapEditorScreen
import com.example.ui.theme.BayRouteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1024dp-h768dp-xhdpi")
class TabletLayoutRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun catalogScreen_showsListDetailWithScannableBarcode_onExpandedTablet() {
        val sampleItems = WarehouseSeedCatalog.initialItems.take(4)
        composeRule.setContent {
            BayRouteTheme {
                CatalogScreen(
                    items = sampleItems,
                    totalCatalogCount = sampleItems.size,
                    searchQuery = "",
                    selectedDepartment = null,
                    onlyEndcaps = false,
                    onlyPerishable = false,
                    cartQuantityByUpc = emptyMap(),
                    onSearchQueryChange = {},
                    onSelectDepartment = {},
                    onToggleEndcaps = {},
                    onTogglePerishable = {},
                    onAddToCart = {},
                    onRouteOnMap = {},
                    onOpenItemInfo = {},
                    onSaveItem = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("catalog_tablet_detail_pane").assertIsDisplayed()
        composeRule.onNodeWithTag("scannable_barcode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_item_card_${sampleItems[1].upc}").performClick()
        composeRule.onNodeWithTag("scannable_barcode_card").assertIsDisplayed()
    }

    @Test
    fun cartScreen_showsTwoPaneCommandDashboard_onExpandedTablet() {
        val item1 = WarehouseSeedCatalog.initialItems[10]
        val item2 = WarehouseSeedCatalog.initialItems[19]
        val entries = listOf(
            CartReturnWithItem(
                cartEntry = CartReturnEntity(id = 1L, upc = item1.upc, quantity = 2, isReturned = false),
                item = item1,
            ),
            CartReturnWithItem(
                cartEntry = CartReturnEntity(id = 2L, upc = item2.upc, quantity = 1, isReturned = false),
                item = item2,
            ),
        )
        val routePlan = WarehousePathfinder.buildOptimalCartRoute(
            startZone = StartZone.FRONT_REGISTERS,
            cartItems = entries,
            coldPriorityFirst = true,
        )

        composeRule.setContent {
            BayRouteTheme {
                CartScreen(
                    cartItems = entries,
                    routePlan = routePlan,
                    startZone = StartZone.FRONT_REGISTERS,
                    coldPriorityFirst = true,
                    onSelectStartZone = {},
                    onToggleColdPriority = {},
                    onToggleReturned = { _, _, _ -> },
                    onUpdateQuantity = { _, _ -> },
                    onRemoveEntry = {},
                    onClearReturned = {},
                    onClearAll = {},
                    onOpenRouteMap = {},
                    onFocusItemOnMap = {},
                    onOpenItemInfo = {},
                    onGoToScan = {},
                )
            }
        }

        composeRule.onNodeWithTag("cart_tablet_summary_pane").assertIsDisplayed()
        composeRule.onNodeWithTag("cart_card_${item1.upc}").assertIsDisplayed()
        composeRule.onNodeWithTag("cart_card_${item2.upc}").assertIsDisplayed()
    }

    @Test
    fun floorMapScreen_showsSupportingSidePanel_onTablet() {
        val item1 = WarehouseSeedCatalog.initialItems[10]
        val entries = listOf(
            CartReturnWithItem(
                cartEntry = CartReturnEntity(id = 1L, upc = item1.upc, quantity = 1, isReturned = false),
                item = item1,
            ),
        )
        val routePlan = WarehousePathfinder.buildOptimalCartRoute(
            startZone = StartZone.FRONT_REGISTERS,
            cartItems = entries,
            coldPriorityFirst = true,
        )

        composeRule.setContent {
            BayRouteTheme {
                FloorMapScreen(
                    cartRoutePlan = routePlan,
                    singleItemRoute = null,
                    selectedStopNumber = 1,
                    startZone = StartZone.FRONT_REGISTERS,
                    onSelectStartZone = {},
                    onSelectStop = {},
                    onClearSingleItemRoute = {},
                    onAddItemToCart = {},
                    onMarkEntryReturned = { _, _ -> },
                    onOpenItemInfo = {},
                )
            }
        }

        composeRule.onNodeWithTag("warehouse_floor_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("map_tablet_side_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("map_mark_returned_button").assertIsDisplayed()
    }

    @Test
    fun itemInfoScreen_showsTwoColumnBarcodeAndLocation_onTablet() {
        val item = WarehouseSeedCatalog.initialItems[0]
        composeRule.setContent {
            BayRouteTheme {
                ItemInfoScreen(
                    item = item,
                    qtyInCart = 1,
                    onBack = {},
                    onAddToCart = {},
                    onRouteOnMap = {},
                    onSaveItem = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("scannable_barcode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("item_info_route_button").assertIsDisplayed()
        composeRule.onNodeWithTag("item_info_add_cart_button").assertIsDisplayed()
    }

    @Test
    fun mapEditorScreen_rendersCanvasAndInspector_onTablet() {
        val layout = WarehouseFloorplan.defaultLayout
        val mapEntity = WarehouseMapEntity(
            id = 1L,
            name = "Main Wholesale Club #104",
            storeCode = "CLUB-104",
            gridWidth = layout.gridWidth,
            gridHeight = layout.gridHeight,
            layoutJson = WarehouseFloorplan.encodeLayout(layout),
            createdAt = 1L,
            updatedAt = 1L,
        )
        composeRule.setContent {
            BayRouteTheme {
                MapEditorScreen(
                    warehouseMap = mapEntity,
                    initialLayout = layout,
                    catalogItems = WarehouseSeedCatalog.initialItems.take(6),
                    onBack = {},
                    onSaveLayout = { _, _ -> },
                    onPinItemOnMap = { _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("map_editor_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tablet_inspector").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tool_ADD_ZONE").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tool_PIN_ITEM").assertIsDisplayed()
    }

    @Test
    fun warehouseManagerSheet_listsMapsAndCreateAction() {
        val layout = WarehouseFloorplan.defaultLayout
        val map1 = WarehouseMapEntity(
            id = 1L,
            name = "Main Club #104",
            storeCode = "CLUB-104",
            gridWidth = 26,
            gridHeight = 32,
            layoutJson = WarehouseFloorplan.encodeLayout(layout),
            createdAt = 1L,
            updatedAt = 1L,
        )
        val map2 = WarehouseMapEntity(
            id = 2L,
            name = "Express Annex #208",
            storeCode = "EXP-208",
            gridWidth = 20,
            gridHeight = 24,
            layoutJson = WarehouseFloorplan.encodeLayout(WarehouseFloorplan.createCompactLayout()),
            createdAt = 2L,
            updatedAt = 2L,
        )
        composeRule.setContent {
            BayRouteTheme {
                WarehouseManagerSheet(
                    maps = listOf(map1, map2),
                    activeMapId = 1L,
                    itemCounts = mapOf(1L to 52, 2L to 14),
                    onDismiss = {},
                    onSelectMap = {},
                    onEditMapLayout = {},
                    onCreateMap = { _, _, _, _, _ -> },
                    onRenameMap = { _, _, _ -> },
                    onDuplicateMap = {},
                    onDeleteMap = {},
                )
            }
        }

        composeRule.onNodeWithTag("create_warehouse_map_button").assertIsDisplayed()
        composeRule.onNodeWithTag("warehouse_map_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("warehouse_map_card_2").assertIsDisplayed()
    }
}
