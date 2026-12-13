package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.local.WarehouseMapEntity
import com.example.routing.WarehouseFloorplan
import com.example.ui.UiEvent
import com.example.ui.WarehouseViewModel
import com.example.ui.components.BluetoothSyncDialog
import com.example.ui.components.IncomingBluetoothApprovalDialog
import com.example.ui.components.WarehouseManagerSheet
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FloorMapScreen
import com.example.ui.screens.ItemInfoScreen
import com.example.ui.screens.MapEditorScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BayRouteTheme
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import kotlinx.serialization.Serializable

@Serializable object ScanRoute
@Serializable object CatalogRoute
@Serializable object CartRoute
@Serializable object MapRoute
@Serializable object SettingsRoute
@Serializable data class ItemInfoRoute(val upc: String)
@Serializable data class MapEditorRoute(val mapId: Long)

private data class NavDestinationItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WarehouseViewModel = viewModel()
            val settings by viewModel.userSettings.collectAsStateWithLifecycle()
            val darkTheme = settings.highContrastDarkMode ?: isSystemInDarkTheme()

            BayRouteTheme(
                darkTheme = darkTheme,
                menuScale = settings.menuScale,
            ) {
                BayRouteApp(
                    viewModel = viewModel,
                    isDarkTheme = darkTheme,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BayRouteApp(
    viewModel: WarehouseViewModel,
    isDarkTheme: Boolean,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val allMaps by viewModel.allMaps.collectAsStateWithLifecycle()
    val mapItemCounts by viewModel.mapItemCounts.collectAsStateWithLifecycle()
    val activeMap by viewModel.activeMap.collectAsStateWithLifecycle()
    val activeFloorLayout by viewModel.activeFloorLayout.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDepartment by viewModel.selectedDepartment.collectAsStateWithLifecycle()
    val onlyEndcaps by viewModel.onlyEndcaps.collectAsStateWithLifecycle()
    val onlyPerishable by viewModel.onlyPerishable.collectAsStateWithLifecycle()
    val filteredCatalog by viewModel.filteredCatalogItems.collectAsStateWithLifecycle()
    val allCatalog by viewModel.allCatalogItems.collectAsStateWithLifecycle()
    val availableDepartments by viewModel.availableDepartments.collectAsStateWithLifecycle()
    val dynamicAisles by viewModel.availableAisles.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartRoutePlan by viewModel.cartRoutePlan.collectAsStateWithLifecycle()
    val singleItemRoute by viewModel.singleItemRoute.collectAsStateWithLifecycle()
    val selectedStopNumber by viewModel.selectedStopNumber.collectAsStateWithLifecycle()
    val availableStartOptions by viewModel.availableStartOptions.collectAsStateWithLifecycle()
    val activeStartOption by viewModel.activeStartOption.collectAsStateWithLifecycle()
    val selectedFloorPoint by viewModel.selectedFloorPoint.collectAsStateWithLifecycle()
    val selectedFloorZoneId by viewModel.selectedFloorZoneId.collectAsStateWithLifecycle()
    val bluetoothSyncState by viewModel.bluetoothSyncState.collectAsStateWithLifecycle()

    var showWarehouseManager by remember { mutableStateOf(false) }
    var bluetoothSyncTargetMapId by remember { mutableStateOf<Long?>(null) }

    val quickSampleItems = remember(allCatalog) {
        allCatalog.take(5)
    }

    val pendingCartUnits = remember(cartItems) {
        cartItems.filter { !it.cartEntry.isReturned }.sumOf { it.cartEntry.quantity }
    }
    val cartQuantityByUpc = remember(cartItems) {
        cartItems.filter { !it.cartEntry.isReturned }.associate { it.item.upc to it.cartEntry.quantity }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.undoEntryId != null) "Undo" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoEntryId != null) {
                        viewModel.undoReturned(event.undoEntryId)
                    }
                }
            }
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = ScanRoute,
                labelRes = R.string.nav_scan,
                selectedIcon = Icons.Rounded.QrCodeScanner,
                unselectedIcon = Icons.Outlined.QrCodeScanner,
                testTag = "nav_scan",
            ),
            NavDestinationItem(
                route = CatalogRoute,
                labelRes = R.string.nav_catalog,
                selectedIcon = Icons.Rounded.Inventory2,
                unselectedIcon = Icons.Outlined.Inventory2,
                testTag = "nav_catalog",
            ),
            NavDestinationItem(
                route = CartRoute,
                labelRes = R.string.nav_cart,
                selectedIcon = Icons.Rounded.ShoppingCart,
                unselectedIcon = Icons.Outlined.ShoppingCart,
                testTag = "nav_cart",
            ),
            NavDestinationItem(
                route = MapRoute,
                labelRes = R.string.nav_map,
                selectedIcon = Icons.Rounded.Map,
                unselectedIcon = Icons.Outlined.Map,
                testTag = "nav_map",
            ),
            NavDestinationItem(
                route = SettingsRoute,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings",
            ),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isItemInfoScreen = currentDestination?.hasRoute(ItemInfoRoute::class) == true
    val isMapEditorScreen = currentDestination?.hasRoute(MapEditorRoute::class) == true
    val hideTopBar = isItemInfoScreen || isMapEditorScreen

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openItemInfo(upc: String) {
        navController.navigate(ItemInfoRoute(upc))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val adaptive = rememberAdaptiveLayoutSpec(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
            controlScale = settings.controlScale,
            menuScale = settings.menuScale,
        )
        val useNavRail = adaptive.useNavRail

        CompositionLocalProvider(LocalAdaptiveLayout provides adaptive) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            if (!adaptive.isCompactHeight) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCodeScanner,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 2.dp else 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            destinations.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        NavItemIcon(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            label = stringResource(item.labelRes),
                                            badgeCount = if (item.route is CartRoute) pendingCartUnits else 0,
                                            iconSize = adaptive.scaledControl(24.dp, minDp = 20.dp),
                                        )
                                    },
                                    label = if (adaptive.isCompactHeight) {
                                        null
                                    } else {
                                        {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentWindowInsets = if (useNavRail) {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (!hideTopBar) {
                            if (adaptive.isCompactHeight) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            onClick = { showWarehouseManager = true },
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("topbar_warehouse_switcher"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Storefront,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = "BAYROUTE • ${activeMap?.storeCode ?: "MAIN"}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowDropDown,
                                                    contentDescription = "Switch warehouse map",
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.setDarkModeOverride(!isDarkTheme) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("theme_contrast_toggle"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Contrast,
                                                contentDescription = "Toggle high contrast dark theme",
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Surface(
                                            onClick = { showWarehouseManager = true },
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.testTag("topbar_warehouse_switcher"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Storefront,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = "BAYROUTE • ${activeMap?.storeCode ?: "MAIN"}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowDropDown,
                                                    contentDescription = "Switch warehouse map",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { viewModel.setDarkModeOverride(!isDarkTheme) },
                                            modifier = Modifier.testTag("theme_contrast_toggle"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Contrast,
                                                contentDescription = "Toggle high contrast dark theme",
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    },
                bottomBar = {
                    if (!useNavRail && !isMapEditorScreen) {
                        NavigationBar(
                            modifier = Modifier.height(adaptive.scaledControl(80.dp, minDp = 68.dp)),
                        ) {
                            destinations.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        NavItemIcon(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            label = stringResource(item.labelRes),
                                            badgeCount = if (item.route is CartRoute) pendingCartUnits else 0,
                                            iconSize = adaptive.scaledControl(24.dp, minDp = 20.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ScanRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    composable<ScanRoute> {
                        ScanScreen(
                            scanResult = scanResult,
                            continuousScanToCart = settings.continuousScanToCart,
                            cartCount = pendingCartUnits,
                            onToggleContinuousMode = viewModel::setContinuousScanToCart,
                            onBarcodeScanned = viewModel::onBarcodeDetected,
                            onClearScanResult = viewModel::clearScanResult,
                            onAddToCart = { viewModel.addItemToCart(it) },
                            onRouteOnMap = { item ->
                                viewModel.focusItemOnMap(item)
                                navigateTopLevel(MapRoute)
                            },
                            onOpenItemInfo = { openItemInfo(it.upc) },
                            onOpenCart = { navigateTopLevel(CartRoute) },
                            onSaveItem = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, isCustom, addAfter ->
                                viewModel.saveWarehouseItem(
                                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                                    perishable, bulky, isCustom, addAfter, null, null,
                                )
                            },
                            availableAisles = dynamicAisles,
                            availableDepartments = availableDepartments,
                            sampleItems = quickSampleItems,
                            gridWidth = activeFloorLayout.gridWidth,
                            gridHeight = activeFloorLayout.gridHeight,
                            floorLayout = activeFloorLayout,
                            onSaveItemWithGridPin = viewModel::saveWarehouseItem,
                        )
                    }

                    composable<CatalogRoute> {
                        CatalogScreen(
                            items = filteredCatalog,
                            totalCatalogCount = allCatalog.size,
                            searchQuery = searchQuery,
                            selectedDepartment = selectedDepartment,
                            onlyEndcaps = onlyEndcaps,
                            onlyPerishable = onlyPerishable,
                            cartQuantityByUpc = cartQuantityByUpc,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectDepartment = viewModel::selectDepartment,
                            onToggleEndcaps = viewModel::toggleEndcapsFilter,
                            onTogglePerishable = viewModel::togglePerishableFilter,
                            onAddToCart = { viewModel.addItemToCart(it) },
                            onRouteOnMap = { item ->
                                viewModel.focusItemOnMap(item)
                                navigateTopLevel(MapRoute)
                            },
                            onOpenItemInfo = { openItemInfo(it.upc) },
                            onSaveItem = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, isCustom, addAfter ->
                                viewModel.saveWarehouseItem(
                                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                                    perishable, bulky, isCustom, addAfter, null, null,
                                )
                            },
                            availableAisles = dynamicAisles,
                            availableDepartments = availableDepartments,
                            gridWidth = activeFloorLayout.gridWidth,
                            gridHeight = activeFloorLayout.gridHeight,
                            floorLayout = activeFloorLayout,
                            onSaveItemWithGridPin = viewModel::saveWarehouseItem,
                        )
                    }

                    composable<CartRoute> {
                        CartScreen(
                            cartItems = cartItems,
                            routePlan = cartRoutePlan,
                            availableStartOptions = availableStartOptions,
                            activeStartOption = activeStartOption,
                            coldPriorityFirst = settings.coldPriorityFirst,
                            onSelectStartOption = viewModel::selectStartOption,
                            onToggleColdPriority = viewModel::setColdPriorityFirst,
                            onToggleReturned = viewModel::toggleCartItemReturned,
                            onUpdateQuantity = viewModel::updateCartQuantity,
                            onRemoveEntry = viewModel::removeCartEntry,
                            onClearReturned = viewModel::clearReturnedCartItems,
                            onClearAll = viewModel::clearAllCartItems,
                            onOpenRouteMap = {
                                viewModel.clearSingleItemRoute()
                                navigateTopLevel(MapRoute)
                            },
                            onFocusItemOnMap = { item ->
                                viewModel.focusItemOnMap(item)
                                navigateTopLevel(MapRoute)
                            },
                            onOpenItemInfo = { openItemInfo(it.upc) },
                            onGoToScan = { navigateTopLevel(ScanRoute) },
                        )
                    }

                    composable<MapRoute> {
                        FloorMapScreen(
                            cartRoutePlan = cartRoutePlan,
                            singleItemRoute = singleItemRoute,
                            selectedStopNumber = selectedStopNumber,
                            availableStartOptions = availableStartOptions,
                            activeStartOption = activeStartOption,
                            onSelectStartOption = viewModel::selectStartOption,
                            onSelectStop = viewModel::selectMapStop,
                            onClearSingleItemRoute = viewModel::clearSingleItemRoute,
                            onAddItemToCart = { viewModel.addItemToCart(it) },
                            onMarkEntryReturned = { entryId, itemName ->
                                viewModel.toggleCartItemReturned(entryId, itemName, currentlyReturned = false)
                            },
                            onOpenItemInfo = { openItemInfo(it.upc) },
                            floorLayout = activeFloorLayout,
                            activeMapName = activeMap?.name ?: "Warehouse",
                            selectedFloorPoint = selectedFloorPoint,
                            selectedFloorZoneId = selectedFloorZoneId,
                            onSelectFloorPosition = viewModel::selectFloorPosition,
                            onSaveStartLocation = { label, point, zoneId ->
                                viewModel.saveStartLocationToActiveMap(label, point, zoneId)
                            },
                            onOpenMapEditor = {
                                val targetMapId = activeMap?.id ?: DEFAULT_WAREHOUSE_MAP_ID
                                navController.navigate(MapEditorRoute(targetMapId))
                            },
                            onOpenMapSwitcher = { showWarehouseManager = true },
                            routeFlowColorHex = settings.routeFlowColorHex,
                            onSelectRouteFlowColor = viewModel::setRouteFlowColorHex,
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            activeMap = activeMap,
                            allMaps = allMaps,
                            mapItemCounts = mapItemCounts,
                            bluetoothSyncState = bluetoothSyncState,
                            onControlScaleChange = viewModel::setControlScale,
                            onMenuScaleChange = viewModel::setMenuScale,
                            onResetScaling = viewModel::resetUiScaling,
                            onDarkModeOverrideChange = viewModel::setDarkModeOverride,
                            onRouteColorChange = viewModel::setRouteFlowColorHex,
                            onContinuousScanChange = viewModel::setContinuousScanToCart,
                            onColdPriorityChange = viewModel::setColdPriorityFirst,
                            onRequireBluetoothApprovalChange = viewModel::setRequireBluetoothApproval,
                            onIncludeFloorplanInBluetoothSyncChange = viewModel::setIncludeFloorplanInBluetoothSync,
                            onOpenWarehouseManager = { showWarehouseManager = true },
                            onOpenBluetoothSyncForMap = { map -> bluetoothSyncTargetMapId = map.id },
                        )
                    }

                    composable<ItemInfoRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<ItemInfoRoute>()
                        val item = allCatalog.firstOrNull { it.upc == route.upc }
                        ItemInfoScreen(
                            item = item,
                            qtyInCart = item?.let { cartQuantityByUpc[it.upc] ?: 0 } ?: 0,
                            onBack = { navController.popBackStack() },
                            onAddToCart = { viewModel.addItemToCart(it) },
                            onRouteOnMap = { target ->
                                viewModel.focusItemOnMap(target)
                                navigateTopLevel(MapRoute)
                            },
                            onSaveItem = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, isCustom, addAfter ->
                                viewModel.saveWarehouseItem(
                                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                                    perishable, bulky, isCustom, addAfter, null, null,
                                )
                            },
                            availableAisles = dynamicAisles,
                            availableDepartments = availableDepartments,
                            gridWidth = activeFloorLayout.gridWidth,
                            gridHeight = activeFloorLayout.gridHeight,
                            floorLayout = activeFloorLayout,
                            onSaveItemWithGridPin = viewModel::saveWarehouseItem,
                        )
                    }

                    composable<MapEditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<MapEditorRoute>()
                        val targetMap = allMaps.firstOrNull { it.id == route.mapId } ?: activeMap
                        val editorInitialLayout = remember(targetMap?.id, targetMap?.layoutJson) {
                            if (targetMap != null) {
                                WarehouseFloorplan.decodeLayout(targetMap.layoutJson)
                            } else {
                                activeFloorLayout
                            }
                        }
                        MapEditorScreen(
                            warehouseMap = targetMap,
                            initialLayout = editorInitialLayout,
                            catalogItems = allCatalog,
                            onBack = { navController.popBackStack() },
                            onSaveLayout = viewModel::saveFloorplanLayout,
                            onPinItemOnMap = viewModel::updateItemGridPosition,
                            onImportBackgroundImage = viewModel::importFloorplanBackground,
                            onAnalyzeBackgroundImage = viewModel::analyzeFloorplanBackground,
                            onExportXmlToUri = { mapId, uri, layoutOverride, scope ->
                                viewModel.exportMapXmlToUri(
                                    mapId = mapId,
                                    uri = uri,
                                    layoutOverride = layoutOverride,
                                    includeFloorplan = scope.includeFloorplan,
                                    includeCatalog = scope.includeCatalog,
                                )
                            },
                            onParseXmlFromUri = viewModel::parseXmlFromUri,
                            onApplyImportedXml = { bundle, createNewMap, targetMapId, mapName, storeCode, applyFloorplan, applyCatalog ->
                                viewModel.applyImportedXmlBundle(
                                    bundle = bundle,
                                    createNewMap = createNewMap,
                                    targetMapId = targetMapId,
                                    customMapName = mapName,
                                    customStoreCode = storeCode,
                                    applyFloorplan = applyFloorplan,
                                    applyCatalog = applyCatalog,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
    }

    if (showWarehouseManager) {
        WarehouseManagerSheet(
            maps = allMaps,
            activeMapId = activeMap?.id ?: DEFAULT_WAREHOUSE_MAP_ID,
            itemCounts = mapItemCounts,
            isDebugSeedAvailable = viewModel.isDebugSeedAvailable,
            onDismiss = { showWarehouseManager = false },
            onSelectMap = viewModel::switchActiveMap,
            onEditMapLayout = { mapId ->
                navController.navigate(MapEditorRoute(mapId))
            },
            onCreateMap = { name, storeCode, gridWidth, gridHeight, seedOption, openEditorAfter ->
                viewModel.createWarehouseMap(
                    name = name,
                    storeCode = storeCode,
                    gridWidth = gridWidth,
                    gridHeight = gridHeight,
                    catalogSeedOption = seedOption,
                    openEditorAfter = openEditorAfter,
                    onCreated = { newId ->
                        if (openEditorAfter) {
                            navController.navigate(MapEditorRoute(newId))
                        }
                    },
                )
            },
            onRenameMap = viewModel::renameWarehouseMap,
            onDuplicateMap = viewModel::duplicateWarehouseMap,
            onDeleteMap = viewModel::deleteWarehouseMap,
            onExportXmlToUri = { mapId, uri, scope ->
                viewModel.exportMapXmlToUri(
                    mapId = mapId,
                    uri = uri,
                    layoutOverride = null,
                    includeFloorplan = scope.includeFloorplan,
                    includeCatalog = scope.includeCatalog,
                )
            },
            onParseXmlFromUri = viewModel::parseXmlFromUri,
            onApplyImportedXml = { bundle, createNewMap, targetMapId, mapName, storeCode, applyFloorplan, applyCatalog ->
                viewModel.applyImportedXmlBundle(
                    bundle = bundle,
                    createNewMap = createNewMap,
                    targetMapId = targetMapId,
                    customMapName = mapName,
                    customStoreCode = storeCode,
                    applyFloorplan = applyFloorplan,
                    applyCatalog = applyCatalog,
                )
            },
            onOpenBluetoothSync = { map -> bluetoothSyncTargetMapId = map.id },
        )
    }

    val btTargetMap: WarehouseMapEntity? = bluetoothSyncTargetMapId?.let { targetId ->
        allMaps.firstOrNull { it.id == targetId }
    }
    if (btTargetMap != null) {
        BluetoothSyncDialog(
            map = btTargetMap,
            itemCount = mapItemCounts[btTargetMap.id] ?: 0,
            syncState = bluetoothSyncState,
            defaultIncludeFloorplan = settings.includeFloorplanInBluetoothSync,
            onDismiss = { bluetoothSyncTargetMapId = null },
            onRefreshStatus = viewModel::refreshBluetoothStatus,
            onStartDiscovery = viewModel::startBluetoothDiscovery,
            onStopDiscovery = viewModel::stopBluetoothDiscovery,
            onStartHosting = viewModel::startBluetoothHosting,
            onStopHosting = viewModel::stopBluetoothHosting,
            onRotatePin = viewModel::rotateBluetoothPin,
            onApproveIncoming = viewModel::approveIncomingBluetoothSync,
            onConnectAndSync = viewModel::syncCatalogOverBluetooth,
        )
    } else {
        bluetoothSyncState.pendingIncomingRequest?.let { pendingReq ->
            IncomingBluetoothApprovalDialog(
                request = pendingReq,
                targetMapName = activeMap?.name ?: "Active Floorplan",
                onApprove = { viewModel.approveIncomingBluetoothSync(true) },
                onReject = { viewModel.approveIncomingBluetoothSync(false) },
            )
        }
    }
}

@Composable
private fun NavItemIcon(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(badgeCount.toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(iconSize))
        }
    } else {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(iconSize))
    }
}
