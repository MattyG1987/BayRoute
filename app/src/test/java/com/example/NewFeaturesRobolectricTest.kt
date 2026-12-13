package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CartReturnEntity
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.local.WarehouseSeedLoader
import com.example.data.preferences.CartUserSettings
import com.example.data.sync.BluetoothSyncUiState
import com.example.data.sync.CatalogSyncMode
import com.example.data.sync.PendingIncomingSyncRequest
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
import com.example.ui.components.BluetoothSyncDialog
import com.example.ui.components.IncomingBluetoothApprovalDialog
import com.example.ui.components.ItemEditorBottomSheet
import com.example.ui.screens.CartScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BayRouteTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun debugSeed(): Pair<WarehouseFloorLayout, List<WarehouseItemEntity>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val payload = WarehouseSeedLoader.loadDebugSeed(context)!!
        return payload.layout to payload.items.map { it.toEntity() }
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun itemEditorBottomSheet_defaultsCustomPositionAndSteppersUpdatePinAndShelf() {
        val (layout, _) = debugSeed()
        var savedX: Int? = null
        var savedY: Int? = null
        var savedShelf: String? = null

        composeRule.setContent {
            BayRouteTheme {
                ItemEditorBottomSheet(
                    existingItem = null,
                    prefilledUpc = "099887766554",
                    addToCartOption = true,
                    availableAisles = WarehouseFloorplan.availableAislesFor(layout),
                    availableDepartments = layout.departments,
                    gridWidth = layout.gridWidth,
                    gridHeight = layout.gridHeight,
                    floorLayout = layout,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onSaveWithGridPin = { _, _, _, _, _, _, _, _, shelfNumber, _, _, _, _, _, _, customX, customY ->
                        savedShelf = shelfNumber
                        savedX = customX
                        savedY = customY
                    },
                )
            }
        }

        // Scroll to and verify shelf stepper
        composeRule.onNodeWithTag("shelf_level_increase").performScrollTo().performClick()
        composeRule.onNodeWithTag("shelf_level_input").performScrollTo().assertIsDisplayed()

        // Custom position should be enabled by default
        composeRule.onNodeWithTag("custom_position_switch").performScrollTo().assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("floorplan_element_selector").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("item_editor_square_picker_grid").performScrollTo().assertIsDisplayed()

        val initialX = layout.gridWidth / 2
        val initialY = layout.gridHeight / 2

        // Stepper buttons increase X and Y
        composeRule.onNodeWithTag("pin_x_increase").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_y_increase").performScrollTo().performClick()

        // Verify stepper text inputs and click Decrease back on Y
        composeRule.onNodeWithTag("pin_x_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pin_y_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pin_y_decrease").performScrollTo().performClick()

        // Verify expected values shown in custom position summary
        composeRule.onNodeWithText("Pinned at (${initialX + 1}, $initialY)", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(savedX == null && savedY == null && savedShelf == null)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun cartScreen_showsStopCountUpAndRemainingItemsCountdown() {
        val (layout, allItems) = debugSeed()
        val item1 = allItems[1]
        val item2 = allItems[6]
        val entries = listOf(
            CartReturnWithItem(CartReturnEntity(id = 1L, upc = item1.upc, quantity = 2, isReturned = false), item1),
            CartReturnWithItem(CartReturnEntity(id = 2L, upc = item2.upc, quantity = 1, isReturned = false), item2),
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

        composeRule.onAllNodesWithText("Stop 1 of 2", substring = true).onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("3 left", substring = true).onFirst().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settingsScreen_rendersScalingSteppersBluetoothSyncAndOfflineSecurityControls() {
        val (layout, _) = debugSeed()
        val map = WarehouseMapEntity(
            id = 1L,
            name = "Main Club",
            storeCode = "WH-01",
            gridWidth = layout.gridWidth,
            gridHeight = layout.gridHeight,
            layoutJson = WarehouseFloorplan.encodeLayout(layout),
            createdAt = 1L,
            updatedAt = 1L,
        )
        var capturedControlScale = 1f
        var capturedMenuScale = 1f
        var openedSyncDialog = false
        var requireBtApproval = true
        var includeFloorplanInBtSync = false

        composeRule.setContent {
            var controlScale by remember { mutableFloatStateOf(1f) }
            var menuScale by remember { mutableFloatStateOf(1f) }
            var approvalState by remember { mutableStateOf(requireBtApproval) }
            var floorplanState by remember { mutableStateOf(includeFloorplanInBtSync) }

            BayRouteTheme(menuScale = menuScale) {
                SettingsScreen(
                    settings = CartUserSettings(
                        controlScale = controlScale,
                        menuScale = menuScale,
                        requireBluetoothApproval = approvalState,
                        includeFloorplanInBluetoothSync = floorplanState,
                    ),
                    activeMap = map,
                    allMaps = listOf(map),
                    mapItemCounts = mapOf(1L to 24),
                    bluetoothSyncState = BluetoothSyncUiState(),
                    onControlScaleChange = {
                        controlScale = it
                        capturedControlScale = it
                    },
                    onMenuScaleChange = {
                        menuScale = it
                        capturedMenuScale = it
                    },
                    onResetScaling = {
                        controlScale = 1f
                        menuScale = 1f
                    },
                    onDarkModeOverrideChange = {},
                    onRouteColorChange = {},
                    onContinuousScanChange = {},
                    onColdPriorityChange = {},
                    onRequireBluetoothApprovalChange = {
                        approvalState = it
                        requireBtApproval = it
                    },
                    onIncludeFloorplanInBluetoothSyncChange = {
                        floorplanState = it
                        includeFloorplanInBtSync = it
                    },
                    onOpenWarehouseManager = {},
                    onOpenBluetoothSyncForMap = { openedSyncDialog = true },
                )
            }
        }

        composeRule.onNodeWithTag("settings_scaling_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("control_scale_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("menu_scale_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("control_scale_stepper_increase").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_scale_stepper_increase").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_bluetooth_sync_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_bt_include_floorplan_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_open_bluetooth_sync_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_security_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_require_bt_approval_switch").performScrollTo().assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("settings_require_bt_approval_switch").performClick()

        assertTrue(capturedControlScale > 1f)
        assertTrue(capturedMenuScale > 1f)
        assertTrue(openedSyncDialog)
        assertTrue(includeFloorplanInBtSync)
        assertFalse(requireBtApproval)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun incomingBluetoothApprovalDialog_displaysPeerDetailsAndAcceptButton() {
        var accepted = false
        val request = PendingIncomingSyncRequest(
            peerDeviceName = "Coworker Pixel",
            peerAddress = "AA:BB:CC:DD:EE:FF",
            sourceMapName = "Main Warehouse",
            sourceStoreCode = "WH-01",
            itemCount = 42,
            includeFloorplan = true,
            mergeMode = CatalogSyncMode.SMART_MERGE,
            hmacVerified = true,
        )

        composeRule.setContent {
            BayRouteTheme {
                IncomingBluetoothApprovalDialog(
                    request = request,
                    targetMapName = "Main Warehouse",
                    onApprove = { accepted = true },
                    onReject = {},
                )
            }
        }

        composeRule.onNodeWithTag("incoming_bt_approval_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Approve Incoming Bluetooth Sync?").assertIsDisplayed()
        composeRule.onNodeWithText("Coworker Pixel", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("incoming_bt_dialog_accept_button").assertIsDisplayed().performClick()
        assertTrue(accepted)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun bluetoothSyncDialog_rendersHostingPinAndSecurityBadge() {
        val (layout, _) = debugSeed()
        val map = WarehouseMapEntity(
            id = 1L,
            name = "Main Club",
            storeCode = "WH-01",
            gridWidth = layout.gridWidth,
            gridHeight = layout.gridHeight,
            layoutJson = WarehouseFloorplan.encodeLayout(layout),
            createdAt = 1L,
            updatedAt = 1L,
        )

        composeRule.setContent {
            BayRouteTheme {
                BluetoothSyncDialog(
                    map = map,
                    itemCount = 52,
                    syncState = BluetoothSyncUiState(
                        isBluetoothSupported = true,
                        isBluetoothEnabled = true,
                        hasRequiredPermissions = true,
                        isHosting = true,
                        hostingPin = "482915",
                    ),
                    defaultIncludeFloorplan = false,
                    onDismiss = {},
                    onRefreshStatus = {},
                    onStartDiscovery = {},
                    onStopDiscovery = {},
                    onStartHosting = {},
                    onStopHosting = {},
                    onRotatePin = {},
                    onApproveIncoming = {},
                    onConnectAndSync = { _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("bluetooth_sync_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("bt_hosting_pin_text").assertIsDisplayed()
        composeRule.onNodeWithText("482 915").assertIsDisplayed()
    }
}
