package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseItemEntity
import com.example.routing.CartRoutePlan
import com.example.routing.ResolvedStartOption
import com.example.ui.components.ItemTagBadges
import com.example.ui.components.StartLocationDropdownMenu
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.ReturnEmeraldBgLight
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@Composable
fun CartScreen(
    cartItems: List<CartReturnWithItem>,
    routePlan: CartRoutePlan,
    availableStartOptions: List<ResolvedStartOption>,
    activeStartOption: ResolvedStartOption,
    coldPriorityFirst: Boolean,
    onSelectStartOption: (ResolvedStartOption) -> Unit,
    onToggleColdPriority: (Boolean) -> Unit,
    onToggleReturned: (entryId: Long, itemName: String, currentlyReturned: Boolean) -> Unit,
    onUpdateQuantity: (entryId: Long, newQuantity: Int) -> Unit,
    onRemoveEntry: (entryId: Long) -> Unit,
    onClearReturned: () -> Unit,
    onClearAll: () -> Unit,
    onOpenRouteMap: () -> Unit,
    onFocusItemOnMap: (WarehouseItemEntity) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    onGoToScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showStartZoneMenu by remember { mutableStateOf(false) }

    val totalUnits = cartItems.sumOf { it.cartEntry.quantity }
    val returnedEntries = cartItems.filter { it.cartEntry.isReturned }
    val pendingEntriesCount = cartItems.count { !it.cartEntry.isReturned }
    val progress = if (cartItems.isEmpty()) 0f else returnedEntries.size.toFloat() / cartItems.size.toFloat()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val adaptive = rememberAdaptiveLayoutSpec(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
        )
        val isExpanded = adaptive.useSideBySidePanes
        val isMediumGrid = adaptive.useStackedTabletPortrait || maxWidth >= 560.dp

        if (cartItems.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize()) {
                CartSummaryHeader(
                    cartItemsCount = 0,
                    pendingEntriesCount = 0,
                    returnedCount = 0,
                    stopsCount = 0,
                    totalUnits = 0,
                    estimatedMinutes = 0,
                    resumedFromItemName = null,
                    progress = 0f,
                    availableStartOptions = availableStartOptions,
                    activeStartOption = activeStartOption,
                    coldPriorityFirst = coldPriorityFirst,
                    showStartZoneMenu = showStartZoneMenu,
                    onShowStartZoneMenu = { showStartZoneMenu = it },
                    onSelectStartOption = onSelectStartOption,
                    onToggleColdPriority = onToggleColdPriority,
                    onClearReturned = onClearReturned,
                    onRequestClearAll = { showClearAllDialog = true },
                    onOpenRouteMap = onOpenRouteMap,
                    compactMode = adaptive.isCompactHeight,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(if (adaptive.isCompactHeight) 16.dp else 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 440.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(if (adaptive.isCompactHeight) 56.dp else 76.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCartCheckout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (adaptive.isCompactHeight) 28.dp else 38.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(if (adaptive.isCompactHeight) 10.dp else 16.dp))
                        Text(
                            text = stringResource(R.string.cart_empty_title),
                            style = if (adaptive.isCompactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.cart_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(if (adaptive.isCompactHeight) 12.dp else 20.dp))
                        Button(
                            onClick = onGoToScan,
                            modifier = Modifier.testTag("cart_empty_scan_button"),
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Returned Items")
                        }
                    }
                }
            }
        } else if (isExpanded) {
            // Side-by-side Cart Command Sidebar + Multi-Column Return Grid (landscape phones + tablets)
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .width(adaptive.sidePaneWidth)
                        .fillMaxHeight()
                        .testTag("cart_tablet_summary_pane"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(if (adaptive.isCompactHeight) 14.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 10.dp else 14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.cart_title),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "$pendingEntriesCount active SKUs (${routePlan.stops.size} stops) • $totalUnits total units",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = ReturnEmerald,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${returnedEntries.size} of ${cartItems.size} shelved",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pendingEntriesCount == 0) ReturnEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                            if (routePlan.stops.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "~${routePlan.estimatedMinutes} min route",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        routePlan.resumedFromItemName?.let { prevItem ->
                            Surface(
                                color = ReturnEmeraldBgLight,
                                contentColor = ReturnEmerald,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Next leg resumes from: $prevItem",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Button(
                            onClick = onOpenRouteMap,
                            enabled = routePlan.stops.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_open_map_button"),
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.cart_open_map))
                        }

                        HorizontalDivider()

                        Text(
                            text = "ROUTE PREFERENCES",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Box {
                            FilterChip(
                                selected = true,
                                onClick = { showStartZoneMenu = true },
                                label = {
                                    Text(
                                        text = "Start: ${activeStartOption.label}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cart_start_zone_chip"),
                            )
                            StartLocationDropdownMenu(
                                expanded = showStartZoneMenu,
                                onDismissRequest = { showStartZoneMenu = false },
                                options = availableStartOptions,
                                activeOptionId = activeStartOption.id,
                                onSelectOption = onSelectStartOption,
                            )
                        }

                        FilterChip(
                            selected = coldPriorityFirst,
                            onClick = { onToggleColdPriority(!coldPriorityFirst) },
                            label = { Text("Cold Items First") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_cold_priority_chip"),
                        )

                        HorizontalDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (returnedEntries.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearReturned,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.cart_clear_returned))
                                }
                            }
                            TextButton(
                                onClick = { showClearAllDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(R.string.cart_clear_all),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                CartReturnGrid(
                    routePlan = routePlan,
                    returnedEntries = returnedEntries,
                    onToggleReturned = onToggleReturned,
                    onUpdateQuantity = onUpdateQuantity,
                    onRemoveEntry = onRemoveEntry,
                    onFocusItemOnMap = onFocusItemOnMap,
                    onOpenItemInfo = onOpenItemInfo,
                    minCardWidth = if (adaptive.isTabletDevice) 310.dp else 250.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else if (isMediumGrid) {
            Column(modifier = Modifier.fillMaxSize()) {
                CartSummaryHeader(
                    cartItemsCount = cartItems.size,
                    pendingEntriesCount = pendingEntriesCount,
                    returnedCount = returnedEntries.size,
                    stopsCount = routePlan.stops.size,
                    totalUnits = totalUnits,
                    estimatedMinutes = routePlan.estimatedMinutes,
                    resumedFromItemName = routePlan.resumedFromItemName,
                    progress = progress,
                    availableStartOptions = availableStartOptions,
                    activeStartOption = activeStartOption,
                    coldPriorityFirst = coldPriorityFirst,
                    showStartZoneMenu = showStartZoneMenu,
                    onShowStartZoneMenu = { showStartZoneMenu = it },
                    onSelectStartOption = onSelectStartOption,
                    onToggleColdPriority = onToggleColdPriority,
                    onClearReturned = onClearReturned,
                    onRequestClearAll = { showClearAllDialog = true },
                    onOpenRouteMap = onOpenRouteMap,
                    compactMode = adaptive.isCompactHeight,
                )
                CartReturnGrid(
                    routePlan = routePlan,
                    returnedEntries = returnedEntries,
                    onToggleReturned = onToggleReturned,
                    onUpdateQuantity = onUpdateQuantity,
                    onRemoveEntry = onRemoveEntry,
                    onFocusItemOnMap = onFocusItemOnMap,
                    onOpenItemInfo = onOpenItemInfo,
                    minCardWidth = if (adaptive.isTabletDevice) 300.dp else 240.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                CartSummaryHeader(
                    cartItemsCount = cartItems.size,
                    pendingEntriesCount = pendingEntriesCount,
                    returnedCount = returnedEntries.size,
                    stopsCount = routePlan.stops.size,
                    totalUnits = totalUnits,
                    estimatedMinutes = routePlan.estimatedMinutes,
                    resumedFromItemName = routePlan.resumedFromItemName,
                    progress = progress,
                    availableStartOptions = availableStartOptions,
                    activeStartOption = activeStartOption,
                    coldPriorityFirst = coldPriorityFirst,
                    showStartZoneMenu = showStartZoneMenu,
                    onShowStartZoneMenu = { showStartZoneMenu = it },
                    onSelectStartOption = onSelectStartOption,
                    onToggleColdPriority = onToggleColdPriority,
                    onClearReturned = onClearReturned,
                    onRequestClearAll = { showClearAllDialog = true },
                    onOpenRouteMap = onOpenRouteMap,
                    compactMode = adaptive.isCompactHeight,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (routePlan.stops.isNotEmpty()) {
                        item(key = "header_optimal_route") {
                            Text(
                                text = "OPTIMAL WALKING ORDER (${routePlan.stops.size} STOPS)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }

                    // Render pending items in optimal walking stop order
                    val totalStops = routePlan.stops.size
                    val totalPendingUnits = routePlan.stops.sumOf { s -> s.items.sumOf { it.cartEntry.quantity } }
                    var unitsDeliveredBefore = 0
                    routePlan.stops.forEach { stop ->
                        val unitsBeforeThisStop = (totalPendingUnits - unitsDeliveredBefore).coerceAtLeast(0)
                        val unitsAtStop = stop.items.sumOf { it.cartEntry.quantity }
                        unitsDeliveredBefore += unitsAtStop
                        items(
                            items = stop.items,
                            key = { "pending_${it.cartEntry.id}" },
                        ) { entry ->
                            CartReturnCard(
                                entry = entry,
                                stopNumber = stop.stopNumber,
                                totalStops = totalStops,
                                remainingUnitsAtStop = unitsBeforeThisStop,
                                onToggleReturned = {
                                    onToggleReturned(entry.cartEntry.id, entry.item.name, false)
                                },
                                onUpdateQuantity = { q -> onUpdateQuantity(entry.cartEntry.id, q) },
                                onRemove = { onRemoveEntry(entry.cartEntry.id) },
                                onLocateOnMap = { onFocusItemOnMap(entry.item) },
                                onOpenInfo = { onOpenItemInfo(entry.item) },
                            )
                        }
                    }

                    if (returnedEntries.isNotEmpty()) {
                        item(key = "header_returned") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "RETURNED TO SHELVES (${returnedEntries.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ReturnEmerald,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                        items(
                            items = returnedEntries,
                            key = { "returned_${it.cartEntry.id}" },
                        ) { entry ->
                            CartReturnCard(
                                entry = entry,
                                stopNumber = null,
                                onToggleReturned = {
                                    onToggleReturned(entry.cartEntry.id, entry.item.name, true)
                                },
                                onUpdateQuantity = { q -> onUpdateQuantity(entry.cartEntry.id, q) },
                                onRemove = { onRemoveEntry(entry.cartEntry.id) },
                                onLocateOnMap = { onFocusItemOnMap(entry.item) },
                                onOpenInfo = { onOpenItemInfo(entry.item) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear 6-Wheel Cart?") },
            text = { Text("Remove all ${cartItems.size} items from your active return queue?") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showClearAllDialog = false
                    },
                ) {
                    Text("Clear Cart")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun CartSummaryHeader(
    cartItemsCount: Int,
    pendingEntriesCount: Int,
    returnedCount: Int,
    stopsCount: Int,
    totalUnits: Int,
    estimatedMinutes: Int,
    resumedFromItemName: String?,
    progress: Float,
    availableStartOptions: List<ResolvedStartOption>,
    activeStartOption: ResolvedStartOption,
    coldPriorityFirst: Boolean,
    showStartZoneMenu: Boolean,
    onShowStartZoneMenu: (Boolean) -> Unit,
    onSelectStartOption: (ResolvedStartOption) -> Unit,
    onToggleColdPriority: (Boolean) -> Unit,
    onClearReturned: () -> Unit,
    onRequestClearAll: () -> Unit,
    onOpenRouteMap: () -> Unit,
    compactMode: Boolean = false,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compactMode) 12.dp else 16.dp, vertical = if (compactMode) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.cart_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (cartItemsCount == 0) {
                            "Ready to load return items"
                        } else {
                            "$pendingEntriesCount active SKUs ($stopsCount stops) • $totalUnits total units"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (cartItemsCount > 0) {
                    Button(
                        onClick = onOpenRouteMap,
                        enabled = stopsCount > 0,
                        modifier = Modifier.testTag("cart_open_map_button"),
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.cart_open_map))
                    }
                }
            }

            if (cartItemsCount > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = ReturnEmerald,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$returnedCount of $cartItemsCount items shelved",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pendingEntriesCount == 0) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (stopsCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (resumedFromItemName != null) {
                                    "~$estimatedMinutes min from ${resumedFromItemName.take(14)}"
                                } else {
                                    "~$estimatedMinutes min optimal route"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        FilterChip(
                            selected = true,
                            onClick = { onShowStartZoneMenu(true) },
                            label = {
                                Text(
                                    text = "Start: ${activeStartOption.label}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 180.dp),
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("cart_start_zone_chip"),
                        )
                        StartLocationDropdownMenu(
                            expanded = showStartZoneMenu,
                            onDismissRequest = { onShowStartZoneMenu(false) },
                            options = availableStartOptions,
                            activeOptionId = activeStartOption.id,
                            onSelectOption = onSelectStartOption,
                        )
                    }

                    FilterChip(
                        selected = coldPriorityFirst,
                        onClick = { onToggleColdPriority(!coldPriorityFirst) },
                        label = { Text("Cold Items First") },
                        leadingIcon = {
                            Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("cart_cold_priority_chip"),
                    )

                    if (returnedCount > 0) {
                        TextButton(onClick = onClearReturned) {
                            Text(stringResource(R.string.cart_clear_returned))
                        }
                    }
                    TextButton(onClick = onRequestClearAll) {
                        Text(
                            text = stringResource(R.string.cart_clear_all),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartReturnGrid(
    routePlan: CartRoutePlan,
    returnedEntries: List<CartReturnWithItem>,
    onToggleReturned: (entryId: Long, itemName: String, currentlyReturned: Boolean) -> Unit,
    onUpdateQuantity: (entryId: Long, newQuantity: Int) -> Unit,
    onRemoveEntry: (entryId: Long) -> Unit,
    onFocusItemOnMap: (WarehouseItemEntity) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    modifier: Modifier = Modifier,
    minCardWidth: androidx.compose.ui.unit.Dp = 310.dp,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCardWidth),
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (routePlan.stops.isNotEmpty()) {
            item(
                key = "header_optimal_route",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Text(
                    text = "OPTIMAL WALKING ORDER (${routePlan.stops.size} STOPS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }

        val totalStops = routePlan.stops.size
        val totalPendingUnits = routePlan.stops.sumOf { s -> s.items.sumOf { it.cartEntry.quantity } }
        var unitsDeliveredBefore = 0
        routePlan.stops.forEach { stop ->
            val unitsBeforeThisStop = (totalPendingUnits - unitsDeliveredBefore).coerceAtLeast(0)
            val unitsAtStop = stop.items.sumOf { it.cartEntry.quantity }
            unitsDeliveredBefore += unitsAtStop
            gridItems(
                items = stop.items,
                key = { "pending_${it.cartEntry.id}" },
            ) { entry ->
                CartReturnCard(
                    entry = entry,
                    stopNumber = stop.stopNumber,
                    totalStops = totalStops,
                    remainingUnitsAtStop = unitsBeforeThisStop,
                    onToggleReturned = {
                        onToggleReturned(entry.cartEntry.id, entry.item.name, false)
                    },
                    onUpdateQuantity = { q -> onUpdateQuantity(entry.cartEntry.id, q) },
                    onRemove = { onRemoveEntry(entry.cartEntry.id) },
                    onLocateOnMap = { onFocusItemOnMap(entry.item) },
                    onOpenInfo = { onOpenItemInfo(entry.item) },
                )
            }
        }

        if (returnedEntries.isNotEmpty()) {
            item(
                key = "header_returned",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Text(
                    text = "RETURNED TO SHELVES (${returnedEntries.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = ReturnEmerald,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
            gridItems(
                items = returnedEntries,
                key = { "returned_${it.cartEntry.id}" },
            ) { entry ->
                CartReturnCard(
                    entry = entry,
                    stopNumber = null,
                    onToggleReturned = {
                        onToggleReturned(entry.cartEntry.id, entry.item.name, true)
                    },
                    onUpdateQuantity = { q -> onUpdateQuantity(entry.cartEntry.id, q) },
                    onRemove = { onRemoveEntry(entry.cartEntry.id) },
                    onLocateOnMap = { onFocusItemOnMap(entry.item) },
                    onOpenInfo = { onOpenItemInfo(entry.item) },
                )
            }
        }
    }
}

@Composable
private fun CartReturnCard(
    entry: CartReturnWithItem,
    stopNumber: Int?,
    totalStops: Int = 0,
    remainingUnitsAtStop: Int? = null,
    onToggleReturned: () -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onRemove: () -> Unit,
    onLocateOnMap: () -> Unit,
    onOpenInfo: () -> Unit,
) {
    val item = entry.item
    val isReturned = entry.cartEntry.isReturned

    Card(
        onClick = onOpenInfo,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isReturned) 0.72f else 1f)
            .testTag("cart_card_${item.upc}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isReturned) ReturnEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isReturned && stopNumber != null && totalStops > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Stop $stopNumber of $totalStops",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (remainingUnitsAtStop != null) {
                        val afterReturn = (remainingUnitsAtStop - entry.cartEntry.quantity).coerceAtLeast(0)
                        Text(
                            text = "$remainingUnitsAtStop left (${entry.cartEntry.quantity} here -> $afterReturn)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Stop # Badge
                Surface(
                    color = if (isReturned) ReturnEmeraldBgLight else MaterialTheme.colorScheme.primary,
                    contentColor = if (isReturned) ReturnEmerald else MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isReturned) {
                            Icon(Icons.Rounded.Check, contentDescription = "Returned")
                        } else {
                            Text(
                                text = "#${stopNumber ?: "-"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isReturned) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.aisle} • ${item.shelfNumber} • ${item.endcapLabel ?: item.bayCode}",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove from cart",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ItemTagBadges(item = item)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Quantity stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateQuantity(entry.cartEntry.quantity - 1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "x${entry.cartEntry.quantity}",
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            IconButton(
                                onClick = { onUpdateQuantity(entry.cartEntry.quantity + 1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLocateOnMap,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pin")
                    }
                }

                if (isReturned) {
                    FilledTonalButton(
                        onClick = onToggleReturned,
                        modifier = Modifier.testTag("cart_unreturn_${item.upc}"),
                    ) {
                        Text("Undo")
                    }
                } else {
                    Button(
                        onClick = onToggleReturned,
                        modifier = Modifier.testTag("cart_return_btn_${item.upc}"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.cart_mark_returned))
                    }
                }
            }
        }
    }
}
