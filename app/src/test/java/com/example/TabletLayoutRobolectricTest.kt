package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.local.WarehouseSeedLoader
import com.example.routing.WarehouseFloorLayout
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

    private fun debugSeed(): Pair<WarehouseFloorLayout, List<WarehouseItemEntity>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val payload = WarehouseSeedLoader.loadDebugSeed(context)!!
        return payload.layout to payload.items.map { it.toEntity() }
    }

    @Test
    fun catalogScreen_showsListDetailWithScannableBarcode_onExpandedTablet() {
        val (layout, allItems) = debugSeed()
        val sampleItems = allItems.take(4)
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
                    availableAisles = layout.standardAisleTags,
                    availableDepartments = layout.departments,
                    onSearchQueryChange = {},
                    onSelectDepartment = {},
                    onToggleEndcaps = {},
                    onTogglePerishable = {},
                    onAddToCart = {},
                    onRouteOnMap = {},
                    onOpenItemInfo = {},
                    onSaveItem = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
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
        val (layout, allItems) = debugSeed()
        val item1 = allItems[10]
        val item2 = allItems[19]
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
        val startOptions = WarehouseFloorplan.resolveStartOptions(layout)
        val activeStart = WarehouseFloorplan.resolveActiveStartOption(layout, null)
        val routePlan = WarehousePathfinder.buildOptimalCartRoute(
            layout = layout,
            startOption = activeStart,
            cartItems = entries,
            coldPriorityFirst = true,
        )

        composeRule.setContent {
            BayRouteTheme {
                CartScreen(
                    cartItems = entries,
                    routePlan = routePlan,
                    availableStartOptions = startOptions,
                    activeStartOption = activeStart,
                    coldPriorityFirst = true,
                    onSelectStartOption = {},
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
        composeRule.onNodeWithTag("cart_start_zone_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("cart_card_${item1.upc}").assertIsDisplayed()
        composeRule.onNodeWithTag("cart_card_${item2.upc}").assertIsDisplayed()
    }

    @Test
    fun floorMapScreen_showsSupportingSidePanel_onTablet() {
        val (layout, allItems) = debugSeed()
        val item1 = allItems[10]
        val entries = listOf(
            CartReturnWithItem(
                cartEntry = CartReturnEntity(id = 1L, upc = item1.upc, quantity = 1, isReturned = false),
                item = item1,
            ),
        )
        val startOptions = WarehouseFloorplan.resolveStartOptions(layout)
        val activeStart = WarehouseFloorplan.resolveActiveStartOption(layout, null)
        val routePlan = WarehousePathfinder.buildOptimalCartRoute(
            layout = layout,
            startOption = activeStart,
            cartItems = entries,
            coldPriorityFirst = true,
        )

        composeRule.setContent {
            BayRouteTheme {
                FloorMapScreen(
                    cartRoutePlan = routePlan,
                    singleItemRoute = null,
                    selectedStopNumber = 1,
                    availableStartOptions = startOptions,
                    activeStartOption = activeStart,
                    floorLayout = layout,
                    onSelectStartOption = {},
                    onSelectStop = {},
                    onClearSingleItemRoute = {},
                    onAddItemToCart = {},
                    onMarkEntryReturned = { _, _ -> },
                    onOpenItemInfo = {},
                )
            }
        }

        composeRule.onNodeWithTag("warehouse_floor_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("map_start_zone_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("map_tablet_side_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("map_mark_returned_button").assertIsDisplayed()
    }

    @Test
    fun itemInfoScreen_showsTwoColumnBarcodeAndLocation_onTablet() {
        val (layout, allItems) = debugSeed()
        val item = allItems[0]
        composeRule.setContent {
            BayRouteTheme {
                ItemInfoScreen(
                    item = item,
                    qtyInCart = 1,
                    availableAisles = layout.standardAisleTags,
                    availableDepartments = layout.departments,
                    onBack = {},
                    onAddToCart = {},
                    onRouteOnMap = {},
                    onSaveItem = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("scannable_barcode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("item_info_route_button").assertIsDisplayed()
        composeRule.onNodeWithTag("item_info_add_cart_button").assertIsDisplayed()
    }

    @Test
    fun mapEditorScreen_rendersCanvasInspectorAndQuickCustomControls_onTablet() {
        val (layout, allItems) = debugSeed()
        val mapEntity = WarehouseMapEntity(
            id = 1L,
            name = "Test Club #104",
            storeCode = "TEST-104",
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
                    catalogItems = allItems.take(6),
                    onBack = {},
                    onSaveLayout = { _, _ -> },
                    onPinItemOnMap = { _, _, _, _ -> },
                    onImportBackgroundImage = { _, _, cb -> cb(null) },
                    onAnalyzeBackgroundImage = { _, _, _, _, cb -> cb(null) },
                )
            }
        }

        composeRule.onNodeWithTag("map_editor_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tablet_inspector").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tool_ADD_ZONE").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tool_ADD_START").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_tool_PIN_ITEM").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_grid_image_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_map_data_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_export_xml_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_import_xml_button").assertIsDisplayed()
    }

    @Test
    fun warehouseManagerSheet_listsMapsAndCreateAction() {
        val (layout, _) = debugSeed()
        val map1 = WarehouseMapEntity(
            id = 1L,
            name = "Main Hub",
            storeCode = "HUB-1",
            gridWidth = layout.gridWidth,
            gridHeight = layout.gridHeight,
            layoutJson = WarehouseFloorplan.encodeLayout(layout),
            createdAt = 1L,
            updatedAt = 1L,
        )
        val map2 = WarehouseMapEntity(
            id = 2L,
            name = "Express Annex",
            storeCode = "EXP-2",
            gridWidth = 44,
            gridHeight = 26,
            layoutJson = WarehouseFloorplan.encodeLayout(WarehouseFloorplan.createEmptyLayout(44, 26)),
            createdAt = 2L,
            updatedAt = 2L,
        )
        composeRule.setContent {
            BayRouteTheme {
                WarehouseManagerSheet(
                    maps = listOf(map1, map2),
                    activeMapId = 1L,
                    itemCounts = mapOf(1L to 52, 2L to 14),
                    isDebugSeedAvailable = true,
                    onDismiss = {},
                    onSelectMap = {},
                    onEditMapLayout = {},
                    onCreateMap = { _, _, _, _, _, _ -> },
                    onRenameMap = { _, _, _ -> },
                    onDuplicateMap = {},
                    onDeleteMap = {},
                )
            }
        }

        composeRule.onNodeWithTag("create_warehouse_map_button").assertIsDisplayed()
        composeRule.onNodeWithTag("import_xml_map_button").assertIsDisplayed()
        composeRule.onNodeWithTag("export_xml_map_button_1").assertIsDisplayed()
        composeRule.onNodeWithTag("warehouse_map_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("warehouse_map_card_2").assertIsDisplayed()
    }
}
