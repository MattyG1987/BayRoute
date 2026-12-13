package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseMapEntity
import com.example.data.preferences.CartUserSettings
import com.example.data.preferences.MAX_UI_SCALE
import com.example.data.preferences.MIN_UI_SCALE
import com.example.data.sync.BluetoothSyncUiState
import com.example.routing.RouteColorPresets
import com.example.routing.RoutePathGeometry
import com.example.ui.components.NumericStepperBox
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.ReturnEmeraldBgLight
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private val scalePresetPercents = listOf(85, 100, 115, 130)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: CartUserSettings,
    activeMap: WarehouseMapEntity?,
    allMaps: List<WarehouseMapEntity>,
    mapItemCounts: Map<Long, Int>,
    bluetoothSyncState: BluetoothSyncUiState,
    onControlScaleChange: (Float) -> Unit,
    onMenuScaleChange: (Float) -> Unit,
    onResetScaling: () -> Unit,
    onDarkModeOverrideChange: (Boolean?) -> Unit,
    onRouteColorChange: (String) -> Unit,
    onContinuousScanChange: (Boolean) -> Unit,
    onColdPriorityChange: (Boolean) -> Unit,
    onRequireBluetoothApprovalChange: (Boolean) -> Unit,
    onIncludeFloorplanInBluetoothSyncChange: (Boolean) -> Unit,
    onOpenWarehouseManager: () -> Unit,
    onOpenBluetoothSyncForMap: (WarehouseMapEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val controlPct = (settings.controlScale * 100f).roundToInt().coerceIn(85, 135)
    val menuPct = (settings.menuScale * 100f).roundToInt().coerceIn(85, 135)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val adaptive = rememberAdaptiveLayoutSpec(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
        )
        val useTwoColumns = adaptive.useSideBySidePanes && maxWidth >= 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = adaptive.headerHorizontalPadding,
                            vertical = adaptive.headerVerticalPadding,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Preferences & Sync",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Interface scaling, route theme, scanner & encrypted Bluetooth sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (useTwoColumns) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(adaptive.contentPadding),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        InterfaceScalingSection(
                            controlScale = settings.controlScale,
                            menuScale = settings.menuScale,
                            controlPct = controlPct,
                            menuPct = menuPct,
                            onControlScaleChange = onControlScaleChange,
                            onMenuScaleChange = onMenuScaleChange,
                            onResetScaling = onResetScaling,
                        )
                        DisplayAndRouteSection(
                            darkOverride = settings.highContrastDarkMode,
                            routeFlowColorHex = settings.routeFlowColorHex,
                            onDarkModeOverrideChange = onDarkModeOverrideChange,
                            onRouteColorChange = onRouteColorChange,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BluetoothSyncSection(
                            activeMap = activeMap,
                            allMaps = allMaps,
                            mapItemCounts = mapItemCounts,
                            bluetoothSyncState = bluetoothSyncState,
                            includeFloorplanByDefault = settings.includeFloorplanInBluetoothSync,
                            onIncludeFloorplanChange = onIncludeFloorplanInBluetoothSyncChange,
                            onOpenBluetoothSyncForMap = onOpenBluetoothSyncForMap,
                        )
                        OfflineSecuritySection(
                            requireApproval = settings.requireBluetoothApproval,
                            onRequireApprovalChange = onRequireBluetoothApprovalChange,
                        )
                        ScannerAndCartSection(
                            continuousScanToCart = settings.continuousScanToCart,
                            coldPriorityFirst = settings.coldPriorityFirst,
                            activeMapName = activeMap?.name ?: "Main Warehouse",
                            onContinuousScanChange = onContinuousScanChange,
                            onColdPriorityChange = onColdPriorityChange,
                            onOpenWarehouseManager = onOpenWarehouseManager,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(adaptive.contentPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    InterfaceScalingSection(
                        controlScale = settings.controlScale,
                        menuScale = settings.menuScale,
                        controlPct = controlPct,
                        menuPct = menuPct,
                        onControlScaleChange = onControlScaleChange,
                        onMenuScaleChange = onMenuScaleChange,
                        onResetScaling = onResetScaling,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    BluetoothSyncSection(
                        activeMap = activeMap,
                        allMaps = allMaps,
                        mapItemCounts = mapItemCounts,
                        bluetoothSyncState = bluetoothSyncState,
                        includeFloorplanByDefault = settings.includeFloorplanInBluetoothSync,
                        onIncludeFloorplanChange = onIncludeFloorplanInBluetoothSyncChange,
                        onOpenBluetoothSyncForMap = onOpenBluetoothSyncForMap,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    OfflineSecuritySection(
                        requireApproval = settings.requireBluetoothApproval,
                        onRequireApprovalChange = onRequireBluetoothApprovalChange,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    DisplayAndRouteSection(
                        darkOverride = settings.highContrastDarkMode,
                        routeFlowColorHex = settings.routeFlowColorHex,
                        onDarkModeOverrideChange = onDarkModeOverrideChange,
                        onRouteColorChange = onRouteColorChange,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    ScannerAndCartSection(
                        continuousScanToCart = settings.continuousScanToCart,
                        coldPriorityFirst = settings.coldPriorityFirst,
                        activeMapName = activeMap?.name ?: "Main Warehouse",
                        onContinuousScanChange = onContinuousScanChange,
                        onColdPriorityChange = onColdPriorityChange,
                        onOpenWarehouseManager = onOpenWarehouseManager,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InterfaceScalingSection(
    controlScale: Float,
    menuScale: Float,
    controlPct: Int,
    menuPct: Int,
    onControlScaleChange: (Float) -> Unit,
    onMenuScaleChange: (Float) -> Unit,
    onResetScaling: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val adaptive = rememberAdaptiveLayoutSpec()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_scaling_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Interface & Control Scaling", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(
                    onClick = onResetScaling,
                    modifier = Modifier.testTag("settings_reset_scale_button"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset 100%")
                }
            }

            // Control Scaling
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Control Scaling", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Scales buttons, steppers, navigation targets & chips",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$controlPct%",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = controlScale,
                    onValueChange = onControlScaleChange,
                    valueRange = MIN_UI_SCALE..MAX_UI_SCALE,
                    steps = 9,
                    modifier = Modifier.testTag("control_scale_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumericStepperBox(
                        label = "Control %",
                        value = controlPct,
                        min = 85,
                        max = 135,
                        onValueChange = { pct -> onControlScaleChange((pct / 100f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)) },
                        testTagPrefix = "control_scale_stepper",
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        scalePresetPercents.forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(controlPct - preset) <= 2,
                                onClick = { onControlScaleChange(preset / 100f) },
                                label = { Text("$preset%") },
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Menu & Typography Scaling
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Menu & Text Scaling", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Scales navigation menus, dropdown labels & card headings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$menuPct%",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = menuScale,
                    onValueChange = onMenuScaleChange,
                    valueRange = MIN_UI_SCALE..MAX_UI_SCALE,
                    steps = 9,
                    modifier = Modifier.testTag("menu_scale_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumericStepperBox(
                        label = "Menu %",
                        value = menuPct,
                        min = 85,
                        max = 135,
                        onValueChange = { pct -> onMenuScaleChange((pct / 100f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)) },
                        testTagPrefix = "menu_scale_stepper",
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        scalePresetPercents.forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(menuPct - preset) <= 2,
                                onClick = { onMenuScaleChange(preset / 100f) },
                                label = { Text("$preset%") },
                            )
                        }
                    }
                }
            }

            // Live Preview Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Menu Text Sample",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FilledTonalButton(
                        onClick = {},
                        modifier = Modifier.height(adaptive.scaledControl(38.dp, minDp = 32.dp)),
                    ) {
                        Text("Control Button")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BluetoothSyncSection(
    activeMap: WarehouseMapEntity?,
    allMaps: List<WarehouseMapEntity>,
    mapItemCounts: Map<Long, Int>,
    bluetoothSyncState: BluetoothSyncUiState,
    includeFloorplanByDefault: Boolean,
    onIncludeFloorplanChange: (Boolean) -> Unit,
    onOpenBluetoothSyncForMap: (WarehouseMapEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_bluetooth_sync_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (bluetoothSyncState.isHosting) {
                        Icons.Rounded.BluetoothConnected
                    } else {
                        Icons.Rounded.Bluetooth
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Peer-to-Peer Bluetooth Sync", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (bluetoothSyncState.isHosting) {
                            "Encrypted listener active • Security Code ${bluetoothSyncState.hostingPin}"
                        } else {
                            "Sync floorplan catalogs offline between two BayRoute devices"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bluetoothSyncState.isHosting) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (activeMap != null) {
                val syncedMs = activeMap.lastBluetoothSyncAt
                Surface(
                    color = if (syncedMs != null) ReturnEmeraldBgLight.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (syncedMs != null) ReturnEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Active Floorplan: ${activeMap.name} (${activeMap.storeCode})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (syncedMs != null) {
                                val whenText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(syncedMs))
                                "Last synced $whenText" +
                                    if (!activeMap.lastSyncedPeerName.isNullOrBlank()) " with ${activeMap.lastSyncedPeerName}" else ""
                            } else {
                                "${mapItemCounts[activeMap.id] ?: 0} local catalog items • Ready for offline Bluetooth sync"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (syncedMs != null) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = { onOpenBluetoothSyncForMap(activeMap) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_bluetooth_sync_button"),
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Catalog via Bluetooth")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include floorplan layout by default", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Send racks, walls & custom tags alongside items when initiating Bluetooth sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = includeFloorplanByDefault,
                    onCheckedChange = onIncludeFloorplanChange,
                    modifier = Modifier.testTag("settings_bt_include_floorplan_switch"),
                )
            }

            if (allMaps.size > 1) {
                Text(
                    text = "Other Floorplans",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allMaps.filter { it.id != activeMap?.id }.forEach { map ->
                        OutlinedButton(
                            onClick = { onOpenBluetoothSyncForMap(map) },
                        ) {
                            Text("${map.storeCode} (${mapItemCounts[map.id] ?: 0})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineSecuritySection(
    requireApproval: Boolean,
    onRequireApprovalChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_security_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Offline & Transfer Security", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "100% local execution with zero cloud accounts or internet permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = ReturnEmerald,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Confirm incoming Bluetooth syncs", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Require explicit on-screen approval before applying received items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = requireApproval,
                    onCheckedChange = onRequireApprovalChange,
                    modifier = Modifier.testTag("settings_require_bt_approval_switch"),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = ReturnEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Active Security Protections",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Text(
                        text = "• Zero Cloud Exposure: No internet permissions, external servers, or Google Sign-In\n" +
                            "• Mutual Bluetooth Auth: Encrypted RFCOMM, 6-digit one-time code, SHA-256 nonces, HMAC-SHA256 verification & 3-strike code rotation\n" +
                            "• Storage & Input Defense: Cloud backup disabled, 8 MB/10 MB frame & XML bounds, private image paths stripped & field sanitization",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayAndRouteSection(
    darkOverride: Boolean?,
    routeFlowColorHex: String,
    onDarkModeOverrideChange: (Boolean?) -> Unit,
    onRouteColorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Display & Active Route Color", style = MaterialTheme.typography.titleMedium)
            }

            Text(
                text = "Theme Mode",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = darkOverride == null,
                    onClick = { onDarkModeOverrideChange(null) },
                    label = { Text("System") },
                )
                FilterChip(
                    selected = darkOverride == false,
                    onClick = { onDarkModeOverrideChange(false) },
                    label = { Text("Light") },
                )
                FilterChip(
                    selected = darkOverride == true,
                    onClick = { onDarkModeOverrideChange(true) },
                    label = { Text("High-Contrast Dark") },
                )
            }

            Text(
                text = "Map Route Flow Color",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RouteColorPresets.options.forEach { preset ->
                    val selected = routeFlowColorHex.equals(preset.hex, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onRouteColorChange(preset.hex) },
                        label = { Text(preset.label) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(Color(RoutePathGeometry.parseColorInt(preset.hex)), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerAndCartSection(
    continuousScanToCart: Boolean,
    coldPriorityFirst: Boolean,
    activeMapName: String,
    onContinuousScanChange: (Boolean) -> Unit,
    onColdPriorityChange: (Boolean) -> Unit,
    onOpenWarehouseManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Scanner, Cart & Maps", style = MaterialTheme.typography.titleMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Continuous Scan-to-Cart", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Queue matched barcodes straight onto your 6-wheel cart",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = continuousScanToCart,
                    onCheckedChange = onContinuousScanChange,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Cold-Chain Priority Routing", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Route perishable cooler/freezer stops before ambient shelves",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = coldPriorityFirst,
                    onCheckedChange = onColdPriorityChange,
                )
            }

            FilledTonalButton(
                onClick = onOpenWarehouseManager,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage Warehouse Maps ($activeMapName)")
            }
        }
    }
}
