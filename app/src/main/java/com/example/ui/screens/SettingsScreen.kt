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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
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
import kotlin.math.abs
import kotlin.math.roundToInt

private val scalePresetPercents = listOf(85, 100, 115, 130)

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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                    )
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
                        ScalingCard(
                            controlScale = settings.controlScale,
                            menuScale = settings.menuScale,
                            controlPct = controlPct,
                            menuPct = menuPct,
                            onControlScaleChange = onControlScaleChange,
                            onMenuScaleChange = onMenuScaleChange,
                            onResetScaling = onResetScaling,
                        )
                        DisplayCard(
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
                        BluetoothSyncCard(
                            activeMap = activeMap,
                            allMaps = allMaps,
                            mapItemCounts = mapItemCounts,
                            bluetoothSyncState = bluetoothSyncState,
                            includeFloorplanByDefault = settings.includeFloorplanInBluetoothSync,
                            onIncludeFloorplanChange = onIncludeFloorplanInBluetoothSyncChange,
                            onOpenBluetoothSyncForMap = onOpenBluetoothSyncForMap,
                        )
                        SecurityCard(
                            requireApproval = settings.requireBluetoothApproval,
                            onRequireApprovalChange = onRequireBluetoothApprovalChange,
                        )
                        ScannerCartCard(
                            continuousScanToCart = settings.continuousScanToCart,
                            coldPriorityFirst = settings.coldPriorityFirst,
                            activeMapName = activeMap?.name ?: "Main Warehouse",
                            onContinuousScanChange = onContinuousScanChange,
                            onColdPriorityChange = onColdPriorityChange,
                            onOpenWarehouseManager = onOpenWarehouseManager,
                        )
                        BetaFooter()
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
                    ScalingCard(
                        controlScale = settings.controlScale,
                        menuScale = settings.menuScale,
                        controlPct = controlPct,
                        menuPct = menuPct,
                        onControlScaleChange = onControlScaleChange,
                        onMenuScaleChange = onMenuScaleChange,
                        onResetScaling = onResetScaling,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    BluetoothSyncCard(
                        activeMap = activeMap,
                        allMaps = allMaps,
                        mapItemCounts = mapItemCounts,
                        bluetoothSyncState = bluetoothSyncState,
                        includeFloorplanByDefault = settings.includeFloorplanInBluetoothSync,
                        onIncludeFloorplanChange = onIncludeFloorplanInBluetoothSyncChange,
                        onOpenBluetoothSyncForMap = onOpenBluetoothSyncForMap,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    SecurityCard(
                        requireApproval = settings.requireBluetoothApproval,
                        onRequireApprovalChange = onRequireBluetoothApprovalChange,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    DisplayCard(
                        darkOverride = settings.highContrastDarkMode,
                        routeFlowColorHex = settings.routeFlowColorHex,
                        onDarkModeOverrideChange = onDarkModeOverrideChange,
                        onRouteColorChange = onRouteColorChange,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    ScannerCartCard(
                        continuousScanToCart = settings.continuousScanToCart,
                        coldPriorityFirst = settings.coldPriorityFirst,
                        activeMapName = activeMap?.name ?: "Main Warehouse",
                        onContinuousScanChange = onContinuousScanChange,
                        onColdPriorityChange = onColdPriorityChange,
                        onOpenWarehouseManager = onOpenWarehouseManager,
                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                    BetaFooter(modifier = Modifier.widthIn(max = 680.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsCardFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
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
            content()
        }
    }
}

@Composable
private fun ScaleControlBlock(
    title: String,
    percent: Int,
    value: Float,
    sliderTag: String,
    stepperPrefix: String,
    stepperLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "$percent%",
                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = MIN_UI_SCALE..MAX_UI_SCALE,
            steps = 9,
            modifier = Modifier.testTag(sliderTag),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumericStepperBox(
                label = stepperLabel,
                value = percent,
                min = 85,
                max = 135,
                onValueChange = { pct -> onValueChange((pct / 100f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)) },
                testTagPrefix = stepperPrefix,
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
                        selected = abs(percent - preset) <= 2,
                        onClick = { onValueChange(preset / 100f) },
                        label = { Text("$preset%") },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScalingCard(
    controlScale: Float,
    menuScale: Float,
    controlPct: Int,
    menuPct: Int,
    onControlScaleChange: (Float) -> Unit,
    onMenuScaleChange: (Float) -> Unit,
    onResetScaling: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsCardFrame(modifier = modifier.testTag("settings_scaling_card")) {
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
                Text("Scaling", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(
                onClick = onResetScaling,
                modifier = Modifier.testTag("settings_reset_scale_button"),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }

        ScaleControlBlock(
            title = "Controls",
            percent = controlPct,
            value = controlScale,
            sliderTag = "control_scale_slider",
            stepperPrefix = "control_scale_stepper",
            stepperLabel = "Control %",
            onValueChange = onControlScaleChange,
        )

        HorizontalDivider()

        ScaleControlBlock(
            title = "Menus & Text",
            percent = menuPct,
            value = menuScale,
            sliderTag = "menu_scale_slider",
            stepperPrefix = "menu_scale_stepper",
            stepperLabel = "Menu %",
            onValueChange = onMenuScaleChange,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BluetoothSyncCard(
    activeMap: WarehouseMapEntity?,
    allMaps: List<WarehouseMapEntity>,
    mapItemCounts: Map<Long, Int>,
    bluetoothSyncState: BluetoothSyncUiState,
    includeFloorplanByDefault: Boolean,
    onIncludeFloorplanChange: (Boolean) -> Unit,
    onOpenBluetoothSyncForMap: (WarehouseMapEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsCardFrame(modifier = modifier.testTag("settings_bluetooth_sync_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (bluetoothSyncState.isHosting) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Bluetooth Sync", style = MaterialTheme.typography.titleMedium)
                if (bluetoothSyncState.isHosting) {
                    Text(
                        text = "Listening • Code ${bluetoothSyncState.hostingPin}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ReturnEmerald,
                    )
                }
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
                        text = "${activeMap.name} (${activeMap.storeCode})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = if (syncedMs != null) {
                            val whenText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(syncedMs))
                            "Synced $whenText" +
                                if (!activeMap.lastSyncedPeerName.isNullOrBlank()) " • ${activeMap.lastSyncedPeerName}" else ""
                        } else {
                            "${mapItemCounts[activeMap.id] ?: 0} items • Ready to sync"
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
                        Text("Sync via Bluetooth")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Include floorplan layout",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = includeFloorplanByDefault,
                onCheckedChange = onIncludeFloorplanChange,
                modifier = Modifier.testTag("settings_bt_include_floorplan_switch"),
            )
        }

        if (allMaps.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                allMaps.filter { it.id != activeMap?.id }.forEach { map ->
                    OutlinedButton(onClick = { onOpenBluetoothSyncForMap(map) }) {
                        Text("${map.storeCode} (${mapItemCounts[map.id] ?: 0})")
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityCard(
    requireApproval: Boolean,
    onRequireApprovalChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsCardFrame(modifier = modifier.testTag("settings_security_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text("Privacy & Security", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Offline only • No internet or cloud login",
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
            Text(
                text = "Confirm incoming syncs",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = requireApproval,
                onCheckedChange = onRequireApprovalChange,
                modifier = Modifier.testTag("settings_require_bt_approval_switch"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayCard(
    darkOverride: Boolean?,
    routeFlowColorHex: String,
    onDarkModeOverrideChange: (Boolean?) -> Unit,
    onRouteColorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsCardFrame(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Display", style = MaterialTheme.typography.titleMedium)
        }

        Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                label = { Text("Dark") },
            )
        }

        Text("Route Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun ScannerCartCard(
    continuousScanToCart: Boolean,
    coldPriorityFirst: Boolean,
    activeMapName: String,
    onContinuousScanChange: (Boolean) -> Unit,
    onColdPriorityChange: (Boolean) -> Unit,
    onOpenWarehouseManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsCardFrame(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Scanner & Cart", style = MaterialTheme.typography.titleMedium)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Auto-add scans to cart",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = continuousScanToCart, onCheckedChange = onContinuousScanChange)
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
                Text("Cold items first", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(checked = coldPriorityFirst, onCheckedChange = onColdPriorityChange)
        }

        FilledTonalButton(
            onClick = onOpenWarehouseManager,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Manage Maps ($activeMapName)")
        }
    }
}

@Composable
private fun BetaFooter(modifier: Modifier = Modifier) {
    Text(
        text = "BayRoute v${BuildConfig.VERSION_NAME} Beta • Offline only",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}
