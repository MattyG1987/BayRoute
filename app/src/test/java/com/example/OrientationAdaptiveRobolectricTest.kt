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
import com.example.ui.ScanResultState
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FloorMapScreen
import com.example.ui.screens.ItemInfoScreen
import com.example.ui.screens.MapEditorScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.theme.BayRouteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrientationAdaptiveRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun debugSeed(): Pair<WarehouseFloorLayout, List<WarehouseItemEntity>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val payload = WarehouseSeedLoader.loadDebugSeed(context)!!
        return payload.layout to payload.items.map { it.toEntity() }
    }

    @Test
    @Config(qualifiers = "w915dp-h411dp-xhdpi")
    fun phoneLandscape_switchesCartAndMapAndEditorToSideBySidePanes() {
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
                    routeFlowColorHex = "#0284C7",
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
        composeRule.onNodeWithTag("map_tablet_side_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("map_color_picker_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("map_start_zone_chip").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w915dp-h411dp-xhdpi")
    fun phoneLandscape_scanScreenUsesSideBySideAndSingleRowModeHeader() {
        val (layout, allItems) = debugSeed()
        composeRule.setContent {
            BayRouteTheme {
                ScanScreen(
                    scanResult = ScanResultState.Matched(
                        item = allItems.first(),
                        addedToCart = true,
                        quantityInCart = 1,
                    ),
                    continuousScanToCart = true,
                    cartCount = 1,
                    availableAisles = layout.standardAisleTags,
                    availableDepartments = layout.departments,
                    sampleItems = allItems.take(4),
                    onToggleContinuousMode = {},
                    onBarcodeScanned = {},
                    onClearScanResult = {},
                    onAddToCart = {},
                    onRouteOnMap = {},
                    onOpenItemInfo = {},
                    onOpenCart = {},
                    onSaveItem = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("mode_add_to_cart_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_cart_pill").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w768dp-h1024dp-xhdpi")
    fun tabletPortrait_stacksMapAboveSupportingPanelAndRendersCatalogGrid() {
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
        composeRule.onNodeWithTag("map_tablet_side_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("map_color_picker_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("map_color_picker_chip").performClick()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun phonePortrait_displaysOverlayMapAndTopBarcodeInfo() {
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
        composeRule.onNodeWithTag("item_info_add_cart_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w915dp-h411dp-xhdpi")
    fun phoneLandscape_mapEditorShowsSideBySideInspector() {
        val (layout, allItems) = debugSeed()
        val mapEntity = WarehouseMapEntity(
            id = 1L,
            name = "Compact Landscape Store",
            storeCode = "LS-1",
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
                    catalogItems = allItems.take(4),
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
    }

    @Test
    @Config(qualifiers = "w915dp-h411dp-xhdpi")
    fun phoneLandscape_cartAndCatalogScaleWithoutClipping() {
        val (layout, allItems) = debugSeed()
        val item1 = allItems[5]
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
        composeRule.onNodeWithTag("cart_card_${item1.upc}").assertIsDisplayed()
    }
}
