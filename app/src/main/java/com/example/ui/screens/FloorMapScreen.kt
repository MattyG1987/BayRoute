package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.data.preferences.DEFAULT_ROUTE_FLOW_COLOR_HEX
import com.example.routing.CartRoutePlan
import com.example.routing.ResolvedStartOption
import com.example.routing.RouteColorPresets
import com.example.routing.RoutePathGeometry
import com.example.routing.RouteStop
import com.example.routing.SingleItemRoute
import com.example.routing.StartOptionSource
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.ZoneKind
import com.example.ui.components.StartLocationDropdownMenu
import java.io.File
import kotlin.math.roundToInt
import com.example.ui.theme.ColdChainCyan
import com.example.ui.theme.EndcapPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WarehouseAmber
import com.example.ui.theme.WarehouseNavy
import com.example.ui.theme.rememberAdaptiveLayoutSpec
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun FloorMapScreen(
    cartRoutePlan: CartRoutePlan,
    singleItemRoute: SingleItemRoute?,
    selectedStopNumber: Int?,
    availableStartOptions: List<ResolvedStartOption>,
    activeStartOption: ResolvedStartOption,
    onSelectStartOption: (ResolvedStartOption) -> Unit,
    onSelectStop: (Int?) -> Unit,
    onClearSingleItemRoute: () -> Unit,
    onAddItemToCart: (WarehouseItemEntity) -> Unit,
    onMarkEntryReturned: (entryId: Long, itemName: String) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    modifier: Modifier = Modifier,
    floorLayout: WarehouseFloorLayout = WarehouseFloorplan.blankLayout,
    activeMapName: String = "Warehouse",
    selectedFloorPoint: GridPoint? = null,
    selectedFloorZoneId: String? = null,
    onSelectFloorPosition: (GridPoint?, String?) -> Unit = { _, _ -> },
    onSaveStartLocation: (label: String, point: GridPoint, linkedZoneId: String?) -> Unit = { _, _, _ -> },
    onOpenMapEditor: () -> Unit = {},
    onOpenMapSwitcher: () -> Unit = {},
    routeFlowColorHex: String = DEFAULT_ROUTE_FLOW_COLOR_HEX,
    onSelectRouteFlowColor: (String) -> Unit = {},
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showStartMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    var showCustomColorDialog by remember { mutableStateOf(false) }
    var showSaveStartDialog by remember { mutableStateOf(false) }
    var saveDialogPoint by remember { mutableStateOf(activeStartOption.point) }
    var saveDialogZoneId by remember { mutableStateOf<String?>(null) }

    val rootAdaptive = rememberAdaptiveLayoutSpec()
    val baseRouteColor = remember(routeFlowColorHex) {
        Color(RoutePathGeometry.parseColorInt(routeFlowColorHex))
    }

    val activeStop: RouteStop? = remember(cartRoutePlan, selectedStopNumber) {
        if (cartRoutePlan.stops.isEmpty()) {
            null
        } else {
            cartRoutePlan.stops.firstOrNull { it.stopNumber == selectedStopNumber }
                ?: cartRoutePlan.stops.first()
        }
    }

    val headerSubtitle = remember(singleItemRoute, cartRoutePlan, floorLayout) {
        when {
            singleItemRoute != null ->
                "Direct Route: ${singleItemRoute.item.aisle} • ${singleItemRoute.item.shelfNumber}"
            cartRoutePlan.stops.isNotEmpty() && cartRoutePlan.resumedFromItemName != null ->
                "From ${cartRoutePlan.resumedFromItemName} → ${cartRoutePlan.stops.size} stops • ~${cartRoutePlan.estimatedMinutes} min"
            cartRoutePlan.stops.isNotEmpty() ->
                "6-Wheel Cart Loop: ${cartRoutePlan.stops.size} stops • ~${cartRoutePlan.estimatedMinutes} min"
            else -> "Pinch to zoom • ${floorLayout.gridWidth}×${floorLayout.gridHeight} grid • ${floorLayout.zones.size} zones"
        }
    }

    @Composable
    fun MapActionControlsStrip(modifier: Modifier = Modifier) {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onOpenMapEditor,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("map_edit_floorplan_button"),
            ) {
                Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Map", maxLines = 1)
            }

            FilledTonalIconButton(
                onClick = onOpenMapSwitcher,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("map_switch_warehouse_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = "Switch or manage warehouse maps",
                )
            }

            Box {
                FilterChip(
                    selected = true,
                    onClick = { showStartMenu = true },
                    label = {
                        Text(
                            text = activeStartOption.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 112.dp),
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    trailingIcon = {
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select start location", modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("map_start_zone_chip"),
                )
                StartLocationDropdownMenu(
                    expanded = showStartMenu,
                    onDismissRequest = { showStartMenu = false },
                    options = availableStartOptions,
                    activeOptionId = activeStartOption.id,
                    onSelectOption = onSelectStartOption,
                    onRequestSaveNewStart = {
                        saveDialogPoint = selectedFloorPoint ?: activeStartOption.point
                        saveDialogZoneId = selectedFloorZoneId
                        showSaveStartDialog = true
                    },
                )
            }

            Box {
                FilterChip(
                    selected = false,
                    onClick = { showColorMenu = true },
                    label = { Text("Path", maxLines = 1) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .background(baseRouteColor, CircleShape)
                                .border(1.dp, Color.White, CircleShape),
                        )
                    },
                    trailingIcon = {
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Choose path color", modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("map_color_picker_chip"),
                )
                RouteColorDropdownMenu(
                    expanded = showColorMenu,
                    activeHex = routeFlowColorHex,
                    onDismiss = { showColorMenu = false },
                    onSelectHex = { hex ->
                        onSelectRouteFlowColor(hex)
                        showColorMenu = false
                    },
                    onOpenCustomHex = {
                        showColorMenu = false
                        showCustomColorDialog = true
                    },
                )
            }

            FilledTonalIconButton(
                onClick = {
                    zoomScale = 1f
                    panOffset = Offset.Zero
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("map_reset_zoom_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = stringResource(R.string.map_reset_zoom),
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Map Controls Header — adapts cleanly to portrait phone, landscape phone, and tablet
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            if (rootAdaptive.totalScreenWidthDp >= 560.dp || rootAdaptive.isCompactHeight) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (rootAdaptive.isCompactHeight) 12.dp else 16.dp,
                            vertical = if (rootAdaptive.isCompactHeight) 5.dp else 10.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeMapName,
                            style = if (rootAdaptive.isCompactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!rootAdaptive.isCompactHeight) {
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    MapActionControlsStrip()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = activeMapName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MapActionControlsStrip(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Interactive Map Canvas Area + Adaptive Supporting Panel (Side-by-side landscape/expanded vs Stacked Tablet Portrait vs Overlay Phone Portrait)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val adaptive = rememberAdaptiveLayoutSpec(
                availableWidth = maxWidth,
                availableHeight = maxHeight,
            )

            @Composable
            fun MapCanvasViewport(
                overlayCompactBannerTopPadding: Boolean,
                modifier: Modifier = Modifier,
            ) {
                Box(
                    modifier = modifier.clipToBounds(),
                ) {
                    WarehouseFloorMapCanvas(
                        floorLayout = floorLayout,
                        cartRoutePlan = cartRoutePlan,
                        singleItemRoute = singleItemRoute,
                        activeStopNumber = activeStop?.stopNumber,
                        activeStartOption = activeStartOption,
                        selectedFloorPoint = selectedFloorPoint,
                        selectedFloorZoneId = selectedFloorZoneId,
                        routeFlowColorHex = routeFlowColorHex,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onTransform = { zoomDelta, panDelta, canvasSize ->
                            val newScale = (zoomScale * zoomDelta).coerceIn(1f, 5.5f)
                            val maxOffsetX = ((newScale - 1f) * canvasSize.width) / 2f + 80f
                            val maxOffsetY = ((newScale - 1f) * canvasSize.height) / 2f + 80f
                            zoomScale = newScale
                            panOffset = if (newScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (panOffset.x + panDelta.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (panOffset.y + panDelta.y).coerceIn(-maxOffsetY, maxOffsetY),
                                )
                            }
                        },
                        onStopTapped = { stopNum -> onSelectStop(stopNum) },
                        onSavedStartTapped = { start ->
                            availableStartOptions.firstOrNull { it.id == "saved:${start.id}" }
                                ?.let(onSelectStartOption)
                        },
                        onFloorCellTapped = { point, zoneId ->
                            onSelectFloorPosition(point, zoneId)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("warehouse_floor_canvas"),
                    )

                    MapLegendPill(
                        activeRouteColor = baseRouteColor,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(if (adaptive.isCompactHeight) 8.dp else 12.dp),
                    )

                    selectedFloorPoint?.let { selPoint ->
                        FloorSelectionActionBanner(
                            label = WarehouseFloorplan.suggestLabelForCell(floorLayout, selPoint, selectedFloorZoneId),
                            point = selPoint,
                            onUseAsStart = {
                                val selectedOpt = availableStartOptions.firstOrNull {
                                    it.source == StartOptionSource.SELECTED_POSITION
                                } ?: ResolvedStartOption(
                                    id = "selected:pos:${selPoint.x},${selPoint.y}",
                                    label = WarehouseFloorplan.suggestLabelForCell(floorLayout, selPoint, selectedFloorZoneId),
                                    detail = "Position (${selPoint.x}, ${selPoint.y})",
                                    point = selPoint,
                                    source = StartOptionSource.SELECTED_POSITION,
                                )
                                onSelectStartOption(selectedOpt)
                            },
                            onSaveAsStart = {
                                saveDialogPoint = selPoint
                                saveDialogZoneId = selectedFloorZoneId
                                showSaveStartDialog = true
                            },
                            onClear = { onSelectFloorPosition(null, null) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(
                                    top = if (overlayCompactBannerTopPadding) 48.dp else if (adaptive.isCompactHeight) 8.dp else 12.dp,
                                    end = if (adaptive.isCompactHeight) 8.dp else 12.dp,
                                ),
                        )
                    }
                }
            }

            when {
                adaptive.useSideBySidePanes -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        MapCanvasViewport(
                            overlayCompactBannerTopPadding = false,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TabletMapSupportingPanel(
                            cartRoutePlan = cartRoutePlan,
                            singleItemRoute = singleItemRoute,
                            activeStop = activeStop,
                            onSelectStop = { onSelectStop(it) },
                            onClearSingleItemRoute = onClearSingleItemRoute,
                            onAddItemToCart = onAddItemToCart,
                            onMarkEntryReturned = onMarkEntryReturned,
                            onOpenItemInfo = onOpenItemInfo,
                            compactMode = adaptive.isCompactHeight,
                            modifier = Modifier
                                .width(adaptive.sidePaneWidth)
                                .fillMaxHeight(),
                        )
                    }
                }

                adaptive.useStackedTabletPortrait -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        MapCanvasViewport(
                            overlayCompactBannerTopPadding = false,
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxWidth(),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TabletMapSupportingPanel(
                            cartRoutePlan = cartRoutePlan,
                            singleItemRoute = singleItemRoute,
                            activeStop = activeStop,
                            onSelectStop = { onSelectStop(it) },
                            onClearSingleItemRoute = onClearSingleItemRoute,
                            onAddItemToCart = onAddItemToCart,
                            onMarkEntryReturned = onMarkEntryReturned,
                            onOpenItemInfo = onOpenItemInfo,
                            compactMode = false,
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MapCanvasViewport(
                            overlayCompactBannerTopPadding = true,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Bottom Overlay Card: Single Item Route OR Active Cart Stop Strip
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(12.dp),
                        ) {
                            when {
                                singleItemRoute != null -> {
                                    SingleItemOverlayCard(
                                        route = singleItemRoute,
                                        onAddToCart = { onAddItemToCart(singleItemRoute.item) },
                                        onOpenInfo = { onOpenItemInfo(singleItemRoute.item) },
                                        onSwitchToCartRoute = onClearSingleItemRoute,
                                    )
                                }
                                cartRoutePlan.stops.isNotEmpty() -> {
                                    CartStopsOverlayStrip(
                                        stops = cartRoutePlan.stops,
                                        activeStop = activeStop,
                                        onSelectStop = { onSelectStop(it) },
                                        onOpenInfo = onOpenItemInfo,
                                        onMarkReturned = onMarkEntryReturned,
                                    )
                                }
                                else -> {
                                    EmptyRouteBanner()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveStartDialog) {
        SaveFloorStartLocationDialog(
            initialLabel = WarehouseFloorplan.suggestLabelForCell(floorLayout, saveDialogPoint, saveDialogZoneId),
            point = saveDialogPoint,
            onDismiss = { showSaveStartDialog = false },
            onConfirm = { label ->
                onSaveStartLocation(label, saveDialogPoint, saveDialogZoneId)
                showSaveStartDialog = false
            },
        )
    }

    if (showCustomColorDialog) {
        RouteCustomColorDialog(
            currentHex = routeFlowColorHex,
            onDismiss = { showCustomColorDialog = false },
            onConfirm = { chosenHex ->
                onSelectRouteFlowColor(chosenHex)
                showCustomColorDialog = false
            },
        )
    }
}

@Composable
private fun RouteColorDropdownMenu(
    expanded: Boolean,
    activeHex: String,
    onDismiss: () -> Unit,
    onSelectHex: (String) -> Unit,
    onOpenCustomHex: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        RouteColorPresets.options.forEach { preset ->
            val selected = activeHex.equals(preset.hex, ignoreCase = true)
            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color(RoutePathGeometry.parseColorInt(preset.hex)), CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Text(preset.label)
                    }
                },
                trailingIcon = if (selected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                onClick = { onSelectHex(preset.hex) },
            )
        }
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Custom Hex Color…") },
            leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = onOpenCustomHex,
        )
    }
}

@Composable
private fun RouteCustomColorDialog(
    currentHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var hexDraft by remember(currentHex) { mutableStateOf(currentHex.uppercase()) }
    val previewColor = remember(hexDraft) {
        Color(RoutePathGeometry.parseColorInt(hexDraft))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 420.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(previewColor, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        },
        title = { Text("Custom Path Flow Color") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick a preset or enter a #RRGGBB hex code for animated route streams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RouteColorPresets.options.forEach { preset ->
                        Surface(
                            onClick = { hexDraft = preset.hex.uppercase() },
                            shape = CircleShape,
                            color = Color(RoutePathGeometry.parseColorInt(preset.hex)),
                            border = BorderStroke(
                                width = if (hexDraft.equals(preset.hex, ignoreCase = true)) 2.5.dp else 1.dp,
                                color = if (hexDraft.equals(preset.hex, ignoreCase = true)) MaterialTheme.colorScheme.onSurface else Color.White,
                            ),
                            modifier = Modifier.size(32.dp),
                        ) {}
                    }
                }
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { hexDraft = it },
                    label = { Text("Hex Color (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("route_custom_hex_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleaned = hexDraft.trim().let { if (it.startsWith("#")) it else "#$it" }
                    onConfirm(cleaned)
                },
                modifier = Modifier.testTag("confirm_route_color_button"),
            ) {
                Text("Apply Color")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun FloorSelectionActionBanner(
    label: String,
    point: GridPoint,
    onUseAsStart: () -> Unit,
    onSaveAsStart: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, ReturnEmerald),
        tonalElevation = 4.dp,
        modifier = modifier.testTag("floor_selection_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.widthIn(max = 120.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "(${point.x}, ${point.y})",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onUseAsStart,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("selection_set_start_button"),
            ) {
                Text("Set Start", maxLines = 1)
            }
            IconButton(
                onClick = onSaveAsStart,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("selection_save_start_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddLocationAlt,
                    contentDescription = "Save start location",
                    tint = ReturnEmerald,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(30.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear selection", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SaveFloorStartLocationDialog(
    initialLabel: String,
    point: GridPoint,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var labelDraft by remember(initialLabel) { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 420.dp),
        icon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = ReturnEmerald) },
        title = { Text("Save Start Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Save grid position (${point.x}, ${point.y}) to this floorplan's start locations list.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    label = { Text("Start Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_start_dialog_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(labelDraft.trim().ifEmpty { initialLabel }) },
                modifier = Modifier.testTag("confirm_save_start_button"),
            ) {
                Text("Save Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun MapLegendPill(
    activeRouteColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = ReturnEmerald, label = "Start")
            LegendDot(color = activeRouteColor, label = "Path")
            LegendDot(color = EndcapPurple, label = "Endcap")
            LegendDot(color = ColdChainCyan, label = "Cold")
        }
    }
}

@Composable
private fun EmptyRouteBanner(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Route,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.map_empty_route),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TabletMapSupportingPanel(
    cartRoutePlan: CartRoutePlan,
    singleItemRoute: SingleItemRoute?,
    activeStop: RouteStop?,
    onSelectStop: (Int) -> Unit,
    onClearSingleItemRoute: () -> Unit,
    onAddItemToCart: (WarehouseItemEntity) -> Unit,
    onMarkEntryReturned: (entryId: Long, itemName: String) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.testTag("map_tablet_side_panel"),
    ) {
        when {
            singleItemRoute != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(if (compactMode) 10.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactMode) 10.dp else 14.dp),
                ) {
                    Text(
                        text = "DIRECT ITEM ROUTE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SingleItemOverlayCard(
                        route = singleItemRoute,
                        onAddToCart = { onAddItemToCart(singleItemRoute.item) },
                        onOpenInfo = { onOpenItemInfo(singleItemRoute.item) },
                        onSwitchToCartRoute = onClearSingleItemRoute,
                    )
                    OutlinedButton(
                        onClick = { onOpenItemInfo(singleItemRoute.item) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open POS Barcode & Item Info")
                    }
                }
            }

            cartRoutePlan.stops.isNotEmpty() -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactMode) 12.dp else 16.dp,
                                vertical = if (compactMode) 8.dp else 14.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "ORDERED RETURN STOPS (${cartRoutePlan.stops.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (cartRoutePlan.resumedFromItemName != null) {
                                "Next leg starts from ${cartRoutePlan.resumedFromItemName} (~${cartRoutePlan.estimatedMinutes} min left)"
                            } else {
                                "~${cartRoutePlan.estimatedMinutes} min optimal 6-wheel route"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items = cartRoutePlan.stops, key = { it.stopNumber }) { stop ->
                            val isActive = activeStop?.stopNumber == stop.stopNumber
                            val leadEntry = stop.items.first()
                            val leadItem = leadEntry.item

                            Card(
                                onClick = { onSelectStop(stop.stopNumber) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isActive) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                ),
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Surface(
                                            color = if (isActive) WarehouseAmber else MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "#${stop.stopNumber}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = "${leadItem.aisle} • ${leadItem.shelfNumber}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (stop.items.any { it.item.isPerishable }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AcUnit,
                                                        contentDescription = "Cold chain",
                                                        tint = ColdChainCyan,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (stop.items.size == 1) {
                                                    "${leadItem.name} (x${leadEntry.cartEntry.quantity})"
                                                } else {
                                                    "${leadItem.name} + ${stop.items.size - 1} more here"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = leadItem.endcapLabel ?: "Bay ${leadItem.bayCode}",
                                                style = MonoCodeStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenItemInfo(leadItem) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("POS Info", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = { onMarkEntryReturned(leadEntry.cartEntry.id, leadItem.name) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(
                                                    if (isActive) Modifier.testTag("map_mark_returned_button") else Modifier,
                                                ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Done", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    EmptyRouteBanner()
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun SingleItemOverlayCard(
    route: SingleItemRoute,
    onAddToCart: () -> Unit,
    onOpenInfo: () -> Unit,
    onSwitchToCartRoute: () -> Unit,
) {
    val item = route.item
    Card(
        onClick = onOpenInfo,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_single_item_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.aisle.uppercase()} • ${item.shelfNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.endcapLabel ?: item.positionType.displayName} • Bay ${item.bayCode}",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSwitchToCartRoute) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close direct route")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAddToCart,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add to Cart")
                }
                TextButton(onClick = onSwitchToCartRoute) {
                    Text("Show Cart Loop")
                }
            }
        }
    }
}

@Composable
private fun CartStopsOverlayStrip(
    stops: List<RouteStop>,
    activeStop: RouteStop?,
    onSelectStop: (Int) -> Unit,
    onOpenInfo: (WarehouseItemEntity) -> Unit,
    onMarkReturned: (entryId: Long, itemName: String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Horizontal clickable stop pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(items = stops, key = { it.stopNumber }) { stop ->
                val selected = activeStop?.stopNumber == stop.stopNumber
                Surface(
                    onClick = { onSelectStop(stop.stopNumber) },
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "#${stop.stopNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = stop.items.first().item.aisle,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (stop.items.size > 1) {
                            Text(
                                text = "(${stop.items.size})",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }

        // Active Stop Detail Card with 1-tap Return button
        activeStop?.let { stop ->
            val leadEntry = stop.items.first()
            val leadItem = leadEntry.item
            Card(
                onClick = { onOpenInfo(leadItem) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_active_stop_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#${stop.stopNumber}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${leadItem.aisle} • ${leadItem.shelfNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (leadItem.isPerishable) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "Cold chain",
                                    tint = ColdChainCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Text(
                            text = if (stop.items.size == 1) {
                                "${leadItem.name} (x${leadEntry.cartEntry.quantity})"
                            } else {
                                "${leadItem.name} + ${stop.items.size - 1} more here"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = leadItem.endcapLabel ?: "Bay ${leadItem.bayCode} • ${leadItem.positionType.displayName}",
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = { onMarkReturned(leadEntry.cartEntry.id, leadItem.name) },
                        modifier = Modifier.testTag("map_mark_returned_button"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun WarehouseFloorMapCanvas(
    floorLayout: WarehouseFloorLayout,
    cartRoutePlan: CartRoutePlan,
    singleItemRoute: SingleItemRoute?,
    activeStopNumber: Int?,
    activeStartOption: ResolvedStartOption,
    selectedFloorPoint: GridPoint?,
    selectedFloorZoneId: String?,
    routeFlowColorHex: String,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (zoomDelta: Float, panDelta: Offset, canvasSize: IntSize) -> Unit,
    onStopTapped: (Int) -> Unit,
    onSavedStartTapped: (FloorStartLocation) -> Unit,
    onFloorCellTapped: (GridPoint, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val backgroundBitmap = remember(floorLayout.backgroundImagePath) {
        val path = floorLayout.backgroundImagePath ?: return@remember null
        val file = File(path)
        if (!file.exists()) return@remember null
        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.red < 0.2f

    val floorBg = if (isDark) Color(0xFF101720) else Color(0xFFEAEEF3)
    val walkwayColor = if (isDark) Color(0xFF17212C) else Color(0xFFF9FBFD)
    val gridLineColor = if (isDark) Color(0xFF1F2D3C) else Color(0xFFDCE3EC)
    val rackColor = if (isDark) Color(0xFF2B3D50) else Color(0xFF33475B)
    val wallColor = if (isDark) Color(0xFF526275) else Color(0xFF1E293B)
    val rackStrokeColor = if (isDark) Color(0xFF47607A) else Color(0xFF1B2B3A)
    val coolerColor = if (isDark) Color(0xFF0E3954) else Color(0xFFCAE9FA)
    val freezerColor = if (isDark) Color(0xFF122C54) else Color(0xFFD6E4FF)
    val bakeryColor = if (isDark) Color(0xFF4A2E14) else Color(0xFFFFECD2)
    val checkoutColor = if (isDark) Color(0xFF1C3526) else Color(0xFFD8F3DC)
    val labelInk = if (isDark) Color(0xFFD7E3F0) else Color(0xFF1E2D3D)

    val baseRouteArgb = remember(routeFlowColorHex) {
        RoutePathGeometry.parseColorInt(routeFlowColorHex)
    }
    val activeLegs = remember(singleItemRoute, cartRoutePlan) {
        if (singleItemRoute != null) {
            listOf(singleItemRoute.path)
        } else {
            cartRoutePlan.stops.map { it.segmentPath }.filter { it.size >= 2 }
        }
    }
    val routeGeometry = remember(activeLegs) {
        RoutePathGeometry.buildGeometry(activeLegs)
    }

    val pulseTransition = rememberInfiniteTransition(label = "target_pulse")
    val pulseRadiusFactor by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_r",
    )
    val flowPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "route_flow_phase",
    )

    val stopsToDraw = if (singleItemRoute == null) cartRoutePlan.stops else emptyList()

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan, canvasSize)
                }
            }
            .pointerInput(stopsToDraw, floorLayout, zoomScale, panOffset, canvasSize) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    val layout = computeMapTransform(
                        canvasWidth = canvasSize.width.toFloat(),
                        canvasHeight = canvasSize.height.toFloat(),
                        gridWidth = floorLayout.gridWidth,
                        gridHeight = floorLayout.gridHeight,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                    )
                    if (stopsToDraw.isNotEmpty()) {
                        val nearest = stopsToDraw.minByOrNull { stop ->
                            val center = layout.cellCenter(stop.point)
                            hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble())
                        }
                        if (nearest != null) {
                            val center = layout.cellCenter(nearest.point)
                            val dist = hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble())
                            if (dist <= layout.cellSize * 1.9f) {
                                onStopTapped(nearest.stopNumber)
                                return@detectTapGestures
                            }
                        }
                    }

                    val hitStart = floorLayout.startLocations.minByOrNull { start ->
                        val center = layout.cellCenter(GridPoint(start.x, start.y))
                        hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble())
                    }?.takeIf { start ->
                        val center = layout.cellCenter(GridPoint(start.x, start.y))
                        hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble()) <= layout.cellSize * 1.4f
                    }
                    if (hitStart != null) {
                        onSavedStartTapped(hitStart)
                        return@detectTapGestures
                    }

                    val gx = ((tapOffset.x - layout.originX) / layout.cellSize).toInt()
                    val gy = ((tapOffset.y - layout.originY) / layout.cellSize).toInt()
                    if (gx in 1..(floorLayout.gridWidth - 2) && gy in 1..(floorLayout.gridHeight - 2)) {
                        val hitZone = floorLayout.zones.lastOrNull { zone ->
                            zone.kind != ZoneKind.WALL &&
                                gx in zone.xStart..zone.xEnd &&
                                gy in zone.yStart..zone.yEnd
                        }
                        val walkable = if (hitZone != null) {
                            WarehouseFloorplan.zoneWalkablePoint(floorLayout, hitZone)
                        } else {
                            WarehouseFloorplan.nearestWalkable(floorLayout, GridPoint(gx, gy))
                        }
                        onFloorCellTapped(walkable, hitZone?.id)
                    }
                }
            },
    ) {
        drawRect(color = floorBg)
        val layout = computeMapTransform(
            canvasWidth = size.width,
            canvasHeight = size.height,
            gridWidth = floorLayout.gridWidth,
            gridHeight = floorLayout.gridHeight,
            zoomScale = zoomScale,
            panOffset = panOffset,
        )

        // Warehouse floor perimeter slab
        drawRoundRect(
            color = walkwayColor,
            topLeft = Offset(layout.originX, layout.originY),
            size = Size(layout.boardWidth, layout.boardHeight),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        )

        // Optional floorplan background image
        if (backgroundBitmap != null) {
            drawImage(
                image = backgroundBitmap,
                dstOffset = IntOffset(layout.originX.roundToInt(), layout.originY.roundToInt()),
                dstSize = IntSize(
                    layout.boardWidth.roundToInt().coerceAtLeast(1),
                    layout.boardHeight.roundToInt().coerceAtLeast(1),
                ),
                alpha = floorLayout.backgroundOpacity.coerceIn(0.08f, 0.9f),
            )
        }

        // Subtle concrete grid lines
        for (gx in 1 until floorLayout.gridWidth) {
            val xPos = layout.originX + gx * layout.cellSize
            drawLine(
                color = gridLineColor.copy(alpha = 0.45f),
                start = Offset(xPos, layout.originY),
                end = Offset(xPos, layout.originY + layout.boardHeight),
                strokeWidth = 0.8f,
            )
        }
        for (gy in 1 until floorLayout.gridHeight) {
            val yPos = layout.originY + gy * layout.cellSize
            drawLine(
                color = gridLineColor.copy(alpha = 0.45f),
                start = Offset(layout.originX, yPos),
                end = Offset(layout.originX + layout.boardWidth, yPos),
                strokeWidth = 0.8f,
            )
        }

        // Action Alley subtle highlight band around any action alley pads in the active layout
        val alleyPads = floorLayout.zones.filter { it.kind == ZoneKind.ACTION_ALLEY_PAD }
        if (alleyPads.isNotEmpty()) {
            val bandTopRow = (alleyPads.minOf { it.yStart } - 1f).coerceAtLeast(1f)
            val bandBottomRow = (alleyPads.maxOf { it.yEnd } + 2f).coerceAtMost((floorLayout.gridHeight - 1).toFloat())
            drawRect(
                color = WarehouseAmber.copy(alpha = if (isDark) 0.08f else 0.06f),
                topLeft = Offset(layout.originX + layout.cellSize, layout.originY + bandTopRow * layout.cellSize),
                size = Size(
                    (floorLayout.gridWidth - 2) * layout.cellSize,
                    ((bandBottomRow - bandTopRow).coerceAtLeast(2f)) * layout.cellSize,
                ),
            )
        }

        // Draw Warehouse Zone Blocks, Walls & Racks from active floor layout
        floorLayout.zones.forEach { block ->
            val left = layout.originX + block.xStart * layout.cellSize + 1.5f
            val top = layout.originY + block.yStart * layout.cellSize + 1.5f
            val width = (block.xEnd - block.xStart + 1) * layout.cellSize - 3f
            val height = (block.yEnd - block.yStart + 1) * layout.cellSize - 3f

            val parsedCustomColor = block.customColorHex?.let {
                runCatching { Color(android.graphics.Color.parseColor(it.trim())) }.getOrNull()
            }
            val baseColor = parsedCustomColor ?: when (block.kind) {
                ZoneKind.RACK -> rackColor
                ZoneKind.WALL -> wallColor
                ZoneKind.COOLER -> coolerColor
                ZoneKind.FREEZER -> freezerColor
                ZoneKind.BAKERY_DELI -> bakeryColor
                ZoneKind.CHECKOUT -> checkoutColor
                ZoneKind.RETURNS_DESK -> WarehouseNavy.copy(alpha = if (isDark) 0.7f else 0.18f)
                ZoneKind.FRONT_FENCE -> EndcapPurple.copy(alpha = if (isDark) 0.35f else 0.16f)
                ZoneKind.ACTION_ALLEY_PAD -> WarehouseAmber.copy(alpha = if (isDark) 0.55f else 0.35f)
                ZoneKind.WALL_BAY -> rackColor.copy(alpha = 0.85f)
            }
            val fillColor = if (block.blocksPath) baseColor else baseColor.copy(alpha = 0.35f)

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                ),
            )
            val isSelectedZone = block.id == selectedFloorZoneId
            drawRoundRect(
                color = if (isSelectedZone) ReturnEmerald else rackStrokeColor.copy(alpha = 0.45f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                ),
                style = if (isSelectedZone) {
                    Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f))
                } else {
                    Stroke(width = 1.2f)
                },
            )

            // Highlight Top/Bottom OR Left/Right Endcap caps on Rack blocks
            if (block.showEndcaps && block.kind == ZoneKind.RACK) {
                val isHorizontal = block.effectiveOrientation() == ElementOrientation.HORIZONTAL
                if (isHorizontal && width > layout.cellSize * 1.3f) {
                    val capWidth = (layout.cellSize * 0.4f).coerceAtLeast(3f)
                    drawRect(
                        color = EndcapPurple.copy(alpha = 0.85f),
                        topLeft = Offset(left + 1f, top + 2f),
                        size = Size(capWidth, (height - 4f).coerceAtLeast(2f)),
                    )
                    drawRect(
                        color = EndcapPurple.copy(alpha = 0.85f),
                        topLeft = Offset(left + width - capWidth - 1f, top + 2f),
                        size = Size(capWidth, (height - 4f).coerceAtLeast(2f)),
                    )
                } else if (!isHorizontal && height > layout.cellSize * 1.3f) {
                    val capHeight = (layout.cellSize * 0.42f).coerceAtLeast(3f)
                    drawRect(
                        color = EndcapPurple.copy(alpha = 0.85f),
                        topLeft = Offset(left + 2f, top + 1f),
                        size = Size((width - 4f).coerceAtLeast(2f), capHeight),
                    )
                    drawRect(
                        color = EndcapPurple.copy(alpha = 0.85f),
                        topLeft = Offset(left + 2f, top + height - capHeight - 1f),
                        size = Size((width - 4f).coerceAtLeast(2f), capHeight),
                    )
                }
            }

            // Label wide blocks (and walls when large enough)
            val darkSurface = parsedCustomColor?.let {
                (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) < 0.55f
            } ?: (block.kind == ZoneKind.WALL_BAY || block.kind == ZoneKind.WALL)
            if (block.kind != ZoneKind.RACK && block.kind != ZoneKind.ACTION_ALLEY_PAD &&
                (block.kind != ZoneKind.WALL || maxOf(width, height) >= layout.cellSize * 3f)
            ) {
                val labelText = if (layout.cellSize > 11f) block.label else block.label.take(7)
                drawCenteredLabel(
                    textMeasurer = textMeasurer,
                    text = labelText,
                    center = Offset(left + width / 2f, top + height / 2f),
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (layout.cellSize * 0.42f).coerceIn(7f, 12f).sp,
                        color = if (darkSurface) Color.White else labelInk,
                    ),
                )
            }
        }

        // Draw Aisle Numbers inside corridors
        floorLayout.aisleAnchors.forEach { anchor ->
            val center = Offset(
                x = layout.originX + (anchor.x + 0.5f) * layout.cellSize,
                y = layout.originY + (anchor.y + 0.5f) * layout.cellSize,
            )
            drawCenteredLabel(
                textMeasurer = textMeasurer,
                text = anchor.code,
                center = center,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (layout.cellSize * 0.48f).coerceIn(7f, 12f).sp,
                    color = labelInk.copy(alpha = 0.72f),
                ),
            )
        }

        // Action Alley label if layout defines action alley pads
        if (alleyPads.isNotEmpty()) {
            val alleyY = (alleyPads.maxOf { it.yEnd } + 1.1f).coerceAtMost(floorLayout.gridHeight - 1.5f)
            drawCenteredLabel(
                textMeasurer = textMeasurer,
                text = "CENTER ACTION ALLEY",
                center = Offset(
                    layout.originX + (floorLayout.gridWidth / 2f) * layout.cellSize,
                    layout.originY + alleyY * layout.cellSize,
                ),
                style = TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (layout.cellSize * 0.42f).coerceIn(7f, 11f).sp,
                    color = WarehouseAmber.copy(alpha = 0.85f),
                ),
            )
        }

        // Outer warehouse boundary
        drawRoundRect(
            color = rackStrokeColor,
            topLeft = Offset(layout.originX, layout.originY),
            size = Size(layout.boardWidth, layout.boardHeight),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 2.5f),
        )

        // Draw Animated Multi-Lane Walkable Route Overlay with Forward Flow, Parallel Backtrack Lanes & Crossings
        val totalLanes = routeGeometry.lanes.size
        if (totalLanes > 0) {
            val glowStrokeWidth = (layout.cellSize * 0.44f).coerceIn(5f, 13f)
            val baseTrackWidth = (layout.cellSize * 0.22f).coerceIn(2.6f, 6.2f)
            val flowDashWidth = (layout.cellSize * 0.18f).coerceIn(2.2f, 5.2f)
            val dashOn = (layout.cellSize * 0.55f).coerceIn(8f, 18f)
            val dashOff = (layout.cellSize * 0.38f).coerceIn(5f, 13f)
            val dashCycle = dashOn + dashOff
            val dashPhaseOffset = -flowPhase * dashCycle

            val laneColors = routeGeometry.lanes.mapIndexed { idx, _ ->
                Color(RoutePathGeometry.deriveLanePaletteArgb(baseRouteArgb, idx, totalLanes))
            }

            // Pass 1: Draw each parallel lane's glow halo, track underlay, forward flowing dashes & traveling directional chevrons
            routeGeometry.lanes.forEachIndexed { idx, lane ->
                if (lane.points.size < 2) return@forEachIndexed
                val laneColor = laneColors[idx]
                val pathObj = Path().apply {
                    val p0 = layout.floatCenter(lane.points.first())
                    moveTo(p0.x, p0.y)
                    for (i in 1 until lane.points.size) {
                        val pt = layout.floatCenter(lane.points[i])
                        lineTo(pt.x, pt.y)
                    }
                }

                // Soft under-glow halo
                drawPath(
                    path = pathObj,
                    color = laneColor.copy(alpha = 0.22f),
                    style = Stroke(
                        width = glowStrokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Translucent base lane ribbon
                drawPath(
                    path = pathObj,
                    color = laneColor.copy(alpha = 0.34f),
                    style = Stroke(
                        width = baseTrackWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Animated forward-flowing dash stream moving strictly in direction of travel
                drawPath(
                    path = pathObj,
                    color = laneColor.copy(alpha = 0.96f),
                    style = Stroke(
                        width = flowDashWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(dashOn, dashOff),
                            phase = dashPhaseOffset,
                        ),
                    ),
                )

                // Animated directional energy pulses + chevrons gliding forward along arc length
                val markerSpacingGrid = 1.9f
                var distGrid = flowPhase * markerSpacingGrid
                while (distGrid < lane.totalLengthGrid - 0.15f) {
                    val sample = RoutePathGeometry.samplePointAndTangent(lane.points, distGrid)
                    if (sample != null) {
                        val centerPx = layout.floatCenter(sample.point)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = (layout.cellSize * 0.11f).coerceIn(1.8f, 3.6f),
                            center = centerPx,
                        )
                        drawChevronAtAngle(
                            tip = centerPx,
                            angleRad = sample.angleRadians.toDouble(),
                            chevronSize = (layout.cellSize * 0.26f).coerceIn(4.2f, 8.5f),
                            color = laneColor,
                        )
                    }
                    distGrid += markerSpacingGrid
                }
            }

            // Pass 2: Draw clean crossing overpass bridges wherever two distinct legs intersect
            routeGeometry.crossings.forEach { crossing ->
                val centerPx = layout.floatCenter(crossing.point)
                val upperColor = laneColors.getOrElse(crossing.upperLegIndex) { Color(baseRouteArgb) }
                val bridgeHalfLen = (layout.cellSize * 0.42f).coerceIn(6f, 15f)
                val dx = crossing.upperDirX * bridgeHalfLen
                val dy = crossing.upperDirY * bridgeHalfLen
                val bridgeStart = Offset(centerPx.x - dx, centerPx.y - dy)
                val bridgeEnd = Offset(centerPx.x + dx, centerPx.y + dy)

                // Walkway-colored cutout bridge casing separating the lower leg from the upper overpass
                drawLine(
                    color = walkwayColor.copy(alpha = 0.96f),
                    start = bridgeStart,
                    end = bridgeEnd,
                    strokeWidth = glowStrokeWidth * 1.15f,
                    cap = StrokeCap.Round,
                )
                // Redraw upper crossing segment cleanly on top
                drawLine(
                    color = upperColor,
                    start = bridgeStart,
                    end = bridgeEnd,
                    strokeWidth = baseTrackWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.8f),
                    start = Offset(centerPx.x - dx * 0.45f, centerPx.y - dy * 0.45f),
                    end = Offset(centerPx.x + dx * 0.45f, centerPx.y + dy * 0.45f),
                    strokeWidth = (flowDashWidth * 0.45f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Subtle markers for saved floorplan start locations
        floorLayout.startLocations.forEach { savedStart ->
            val center = layout.cellCenter(GridPoint(savedStart.x, savedStart.y))
            val markerR = (layout.cellSize * 0.36f).coerceIn(5f, 11f)
            drawCircle(
                color = ReturnEmerald.copy(alpha = 0.22f),
                radius = markerR,
                center = center,
            )
            drawCircle(
                color = ReturnEmerald.copy(alpha = 0.72f),
                radius = markerR,
                center = center,
                style = Stroke(width = 1.6f),
            )
        }

        // Draw tapped floor selection ring if active
        selectedFloorPoint?.let { tappedPt ->
            val selCenter = layout.cellCenter(tappedPt)
            val selR = (layout.cellSize * 0.65f).coerceIn(10f, 20f)
            drawCircle(
                color = ReturnEmerald.copy(alpha = 0.2f),
                radius = selR * 1.2f,
                center = selCenter,
            )
            drawCircle(
                color = ReturnEmerald,
                radius = selR,
                center = selCenter,
                style = Stroke(width = 2.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)),
            )
        }

        // Draw active Route Origin Pin (either last returned item location or active Start Option)
        val startPoint = if (singleItemRoute == null && cartRoutePlan.stops.isNotEmpty()) {
            cartRoutePlan.currentOrigin
        } else {
            activeStartOption.point
        }
        val startCenter = layout.cellCenter(startPoint)
        val pinRadius = (layout.cellSize * 0.56f).coerceIn(9f, 18f)
        drawCircle(
            color = ReturnEmerald,
            radius = pinRadius,
            center = startCenter,
        )
        drawCircle(
            color = Color.White,
            radius = pinRadius,
            center = startCenter,
            style = Stroke(width = 2.2f),
        )
        drawCenteredLabel(
            textMeasurer = textMeasurer,
            text = if (singleItemRoute == null && cartRoutePlan.resumedFromItemName != null) "R" else "S",
            center = startCenter,
            style = TextStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (pinRadius * 0.95f).coerceIn(8f, 13f).sp,
                color = Color.White,
            ),
        )

        // Draw Single Item Target Pin OR Multi-Stop Cart Route Pins
        if (singleItemRoute != null) {
            val targetCenter = layout.cellCenter(singleItemRoute.target)
            drawCircle(
                color = WarehouseAmber.copy(alpha = 0.26f),
                radius = pinRadius * 1.3f * pulseRadiusFactor,
                center = targetCenter,
            )
            drawCircle(
                color = WarehouseAmber,
                radius = pinRadius * 1.15f,
                center = targetCenter,
            )
            drawCircle(
                color = Color.White,
                radius = pinRadius * 1.15f,
                center = targetCenter,
                style = Stroke(width = 2.5f),
            )
            drawCenteredLabel(
                textMeasurer = textMeasurer,
                text = "★",
                center = targetCenter,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = (pinRadius * 0.95f).coerceIn(9f, 14f).sp,
                    color = Color.White,
                ),
            )
        } else {
            stopsToDraw.forEach { stop ->
                val center = layout.cellCenter(stop.point)
                val isActive = stop.stopNumber == activeStopNumber
                val hasCold = stop.items.any { it.item.isPerishable }
                val badgeColor = when {
                    isActive -> WarehouseAmber
                    hasCold -> ColdChainCyan
                    else -> WarehouseNavy
                }

                if (isActive) {
                    drawCircle(
                        color = WarehouseAmber.copy(alpha = 0.28f),
                        radius = pinRadius * 1.25f * pulseRadiusFactor,
                        center = center,
                    )
                }

                val r = if (isActive) pinRadius * 1.18f else pinRadius * 0.95f
                drawCircle(color = badgeColor, radius = r, center = center)
                drawCircle(color = Color.White, radius = r, center = center, style = Stroke(width = 2.2f))
                drawCenteredLabel(
                    textMeasurer = textMeasurer,
                    text = stop.stopNumber.toString(),
                    center = center,
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (r * 0.92f).coerceIn(8f, 13f).sp,
                        color = Color.White,
                    ),
                )
            }
        }
    }
}

private data class MapLayoutTransform(
    val originX: Float,
    val originY: Float,
    val cellSize: Float,
    val boardWidth: Float,
    val boardHeight: Float,
) {
    fun cellCenter(point: GridPoint): Offset {
        return Offset(
            x = originX + (point.x + 0.5f) * cellSize,
            y = originY + (point.y + 0.5f) * cellSize,
        )
    }

    fun floatCenter(point: com.example.routing.FloatPoint): Offset {
        return Offset(
            x = originX + point.x * cellSize,
            y = originY + point.y * cellSize,
        )
    }
}

private fun computeMapTransform(
    canvasWidth: Float,
    canvasHeight: Float,
    gridWidth: Int,
    gridHeight: Int,
    zoomScale: Float,
    panOffset: Offset,
): MapLayoutTransform {
    val padding = 20f
    val availW = (canvasWidth - padding * 2f).coerceAtLeast(100f)
    val availH = (canvasHeight - padding * 2f).coerceAtLeast(100f)
    val safeGridW = gridWidth.coerceAtLeast(4).toFloat()
    val safeGridH = gridHeight.coerceAtLeast(4).toFloat()
    val baseCell = min(
        availW / safeGridW,
        availH / safeGridH,
    )
    val cellSize = baseCell * zoomScale
    val boardW = cellSize * safeGridW
    val boardH = cellSize * safeGridH
    val originX = (canvasWidth - boardW) / 2f + panOffset.x
    val originY = (canvasHeight - boardH) / 2f + panOffset.y
    return MapLayoutTransform(originX, originY, cellSize, boardW, boardH)
}

private fun DrawScope.drawCenteredLabel(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
) {
    val result = textMeasurer.measure(text = text, style = style)
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            x = center.x - result.size.width / 2f,
            y = center.y - result.size.height / 2f,
        ),
    )
}

private fun DrawScope.drawChevronAtAngle(
    tip: Offset,
    angleRad: Double,
    chevronSize: Float,
    color: Color,
) {
    val wingAngle = Math.toRadians(145.0)
    val p1 = Offset(
        x = tip.x + (chevronSize * cos(angleRad + wingAngle)).toFloat(),
        y = tip.y + (chevronSize * sin(angleRad + wingAngle)).toFloat(),
    )
    val p2 = Offset(
        x = tip.x + (chevronSize * cos(angleRad - wingAngle)).toFloat(),
        y = tip.y + (chevronSize * sin(angleRad - wingAngle)).toFloat(),
    )
    drawLine(color = color, start = p1, end = tip, strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(color = color, start = p2, end = tip, strokeWidth = 2.6f, cap = StrokeCap.Round)
}
