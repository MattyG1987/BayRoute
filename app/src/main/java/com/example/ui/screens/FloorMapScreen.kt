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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Storefront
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
import com.example.data.model.GridPoint
import com.example.data.model.StartZone
import com.example.routing.CartRoutePlan
import com.example.routing.RouteStop
import com.example.routing.SingleItemRoute
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.ZoneKind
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
    startZone: StartZone,
    onSelectStartZone: (StartZone) -> Unit,
    onSelectStop: (Int?) -> Unit,
    onClearSingleItemRoute: () -> Unit,
    onAddItemToCart: (WarehouseItemEntity) -> Unit,
    onMarkEntryReturned: (entryId: Long, itemName: String) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    modifier: Modifier = Modifier,
    floorLayout: WarehouseFloorLayout = WarehouseFloorplan.blankLayout,
    activeMapName: String = "Warehouse",
    onOpenMapEditor: () -> Unit = {},
    onOpenMapSwitcher: () -> Unit = {},
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showStartMenu by remember { mutableStateOf(false) }

    val activeStop: RouteStop? = remember(cartRoutePlan, selectedStopNumber) {
        if (cartRoutePlan.stops.isEmpty()) {
            null
        } else {
            cartRoutePlan.stops.firstOrNull { it.stopNumber == selectedStopNumber }
                ?: cartRoutePlan.stops.first()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Map Controls Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeMapName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                singleItemRoute != null ->
                                    "Direct Route: ${singleItemRoute.item.aisle} • ${singleItemRoute.item.shelfNumber}"
                                cartRoutePlan.stops.isNotEmpty() && cartRoutePlan.resumedFromItemName != null ->
                                    "From ${cartRoutePlan.resumedFromItemName} → ${cartRoutePlan.stops.size} stops • ~${cartRoutePlan.estimatedMinutes} min"
                                cartRoutePlan.stops.isNotEmpty() ->
                                    "6-Wheel Cart Loop: ${cartRoutePlan.stops.size} stops • ~${cartRoutePlan.estimatedMinutes} min"
                                else -> "Pinch to zoom • ${floorLayout.gridWidth}×${floorLayout.gridHeight} grid • ${floorLayout.zones.size} zones"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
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
                                label = { Text(startZone.label.substringBefore(" ")) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("map_start_zone_chip"),
                            )
                            DropdownMenu(
                                expanded = showStartMenu,
                                onDismissRequest = { showStartMenu = false },
                            ) {
                                StartZone.entries.forEach { zone ->
                                    DropdownMenuItem(
                                        text = { Text(zone.label) },
                                        onClick = {
                                            onSelectStartZone(zone)
                                            showStartMenu = false
                                        },
                                    )
                                }
                            }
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
            }
        }

        // Interactive Map Canvas Area + Adaptive Supporting Side Panel on Tablets (>=600dp)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isTablet = maxWidth >= 600.dp
            val sidePanelWidth = if (maxWidth >= 900.dp) 380.dp else 320.dp

            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Unobstructed Warehouse Floorplan Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds(),
                    ) {
                        WarehouseFloorMapCanvas(
                            floorLayout = floorLayout,
                            cartRoutePlan = cartRoutePlan,
                            singleItemRoute = singleItemRoute,
                            activeStopNumber = activeStop?.stopNumber,
                            startZone = startZone,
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
                            onStopTapped = { stopNum ->
                                onSelectStop(stopNum)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("warehouse_floor_canvas"),
                        )

                        MapLegendPill(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Right Supporting Pane
                    TabletMapSupportingPanel(
                        cartRoutePlan = cartRoutePlan,
                        singleItemRoute = singleItemRoute,
                        activeStop = activeStop,
                        onSelectStop = { onSelectStop(it) },
                        onClearSingleItemRoute = onClearSingleItemRoute,
                        onAddItemToCart = onAddItemToCart,
                        onMarkEntryReturned = onMarkEntryReturned,
                        onOpenItemInfo = onOpenItemInfo,
                        modifier = Modifier
                            .width(sidePanelWidth)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                ) {
                    WarehouseFloorMapCanvas(
                        floorLayout = floorLayout,
                        cartRoutePlan = cartRoutePlan,
                        singleItemRoute = singleItemRoute,
                        activeStopNumber = activeStop?.stopNumber,
                        startZone = startZone,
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
                        onStopTapped = { stopNum ->
                            onSelectStop(stopNum)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("warehouse_floor_canvas"),
                    )

                    MapLegendPill(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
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

@Composable
private fun MapLegendPill(modifier: Modifier = Modifier) {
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
            LegendDot(color = WarehouseAmber, label = "Path")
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
    startZone: StartZone,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (zoomDelta: Float, panDelta: Offset, canvasSize: IntSize) -> Unit,
    onStopTapped: (Int) -> Unit,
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
                    if (canvasSize.width == 0 || canvasSize.height == 0 || stopsToDraw.isEmpty()) return@detectTapGestures
                    val layout = computeMapTransform(
                        canvasWidth = canvasSize.width.toFloat(),
                        canvasHeight = canvasSize.height.toFloat(),
                        gridWidth = floorLayout.gridWidth,
                        gridHeight = floorLayout.gridHeight,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                    )
                    val nearest = stopsToDraw.minByOrNull { stop ->
                        val center = layout.cellCenter(stop.point)
                        hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble())
                    }
                    if (nearest != null) {
                        val center = layout.cellCenter(nearest.point)
                        val dist = hypot((tapOffset.x - center.x).toDouble(), (tapOffset.y - center.y).toDouble())
                        if (dist <= layout.cellSize * 1.9f) {
                            onStopTapped(nearest.stopNumber)
                        }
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
            drawRoundRect(
                color = rackStrokeColor.copy(alpha = 0.45f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                    if (block.kind == ZoneKind.WALL) 2.dp.toPx() else 4.dp.toPx(),
                ),
                style = Stroke(width = 1.2f),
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

        // Draw Efficient Walkable Route Path Overlay
        val activePath: List<GridPoint> = singleItemRoute?.path ?: cartRoutePlan.fullPath
        if (activePath.size >= 2) {
            val pathObj = Path().apply {
                val first = layout.cellCenter(activePath.first())
                moveTo(first.x, first.y)
                for (i in 1 until activePath.size) {
                    val pt = layout.cellCenter(activePath[i])
                    lineTo(pt.x, pt.y)
                }
            }

            // Soft glow under-stroke
            drawPath(
                path = pathObj,
                color = WarehouseAmber.copy(alpha = 0.28f),
                style = Stroke(
                    width = (layout.cellSize * 0.55f).coerceIn(6f, 16f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            // Crisp dashed directional center line
            drawPath(
                path = pathObj,
                color = WarehouseAmber,
                style = Stroke(
                    width = (layout.cellSize * 0.24f).coerceIn(3f, 7f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f),
                ),
            )

            // Draw directional chevrons every few segments
            for (i in 1 until activePath.size step 4) {
                val p1 = layout.cellCenter(activePath[i - 1])
                val p2 = layout.cellCenter(activePath[i])
                drawDirectionChevron(p1, p2, layout.cellSize * 0.28f, WarehouseAmber)
            }
        }

        // Draw active Route Origin Pin (either last returned item location or selected Start Zone)
        val startPoint = if (singleItemRoute == null && cartRoutePlan.stops.isNotEmpty()) {
            cartRoutePlan.currentOrigin
        } else {
            WarehouseFloorplan.resolveStartPoint(floorLayout, startZone)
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

private fun DrawScope.drawDirectionChevron(
    from: Offset,
    to: Offset,
    chevronSize: Float,
    color: Color,
) {
    val angle = atan2((to.y - from.y).toDouble(), (to.x - from.x).toDouble())
    val mid = Offset((from.x + to.x) / 2f, (from.y + to.y) / 2f)
    val wingAngle = Math.toRadians(145.0)
    val p1 = Offset(
        x = mid.x + (chevronSize * cos(angle + wingAngle)).toFloat(),
        y = mid.y + (chevronSize * sin(angle + wingAngle)).toFloat(),
    )
    val p2 = Offset(
        x = mid.x + (chevronSize * cos(angle - wingAngle)).toFloat(),
        y = mid.y + (chevronSize * sin(angle - wingAngle)).toFloat(),
    )
    drawLine(color = color, start = p1, end = mid, strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(color = color, start = p2, end = mid, strokeWidth = 2.6f, cap = StrokeCap.Round)
}
