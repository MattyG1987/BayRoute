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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import com.example.ui.components.ItemEditorBottomSheet
import com.example.ui.components.ItemTagBadges
import com.example.ui.components.ScannableBarcodeCard
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@Composable
fun CatalogScreen(
    items: List<WarehouseItemEntity>,
    totalCatalogCount: Int,
    searchQuery: String,
    selectedDepartment: String?,
    onlyEndcaps: Boolean,
    onlyPerishable: Boolean,
    cartQuantityByUpc: Map<String, Int>,
    onSearchQueryChange: (String) -> Unit,
    onSelectDepartment: (String?) -> Unit,
    onToggleEndcaps: () -> Unit,
    onTogglePerishable: () -> Unit,
    onAddToCart: (WarehouseItemEntity) -> Unit,
    onRouteOnMap: (WarehouseItemEntity) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    onSaveItem: (
        upc: String,
        sku: String,
        name: String,
        brand: String,
        unitSize: String,
        department: String,
        departmentCode: String,
        aisle: String,
        shelfNumber: String,
        bayCode: String,
        positionType: PositionType,
        endcapLabel: String?,
        isPerishable: Boolean,
        isBulky: Boolean,
        isCustom: Boolean,
        addToCartAfterSave: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
    availableAisles: List<String> = emptyList(),
    availableDepartments: List<FloorDepartmentDefinition> = emptyList(),
    gridWidth: Int = WarehouseFloorplan.GRID_WIDTH,
    gridHeight: Int = WarehouseFloorplan.GRID_HEIGHT,
    floorLayout: com.example.routing.WarehouseFloorLayout? = null,
    onSaveItemWithGridPin: ((
        upc: String,
        sku: String,
        name: String,
        brand: String,
        unitSize: String,
        department: String,
        departmentCode: String,
        aisle: String,
        shelfNumber: String,
        bayCode: String,
        positionType: PositionType,
        endcapLabel: String?,
        isPerishable: Boolean,
        isBulky: Boolean,
        isCustom: Boolean,
        addToCartAfterSave: Boolean,
        customGridX: Int?,
        customGridY: Int?,
    ) -> Unit)? = null,
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<WarehouseItemEntity?>(null) }
    var selectedDetailUpc by rememberSaveable { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val adaptive = rememberAdaptiveLayoutSpec(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
        )
        val isExpanded = adaptive.useExpandedMasterDetail
        val isMediumGrid = !isExpanded && (adaptive.useStackedTabletPortrait || maxWidth >= 540.dp)
        val useInlineHeader = isExpanded || adaptive.isCompactHeight

        Column(modifier = Modifier.fillMaxSize()) {
            // Search & Filters Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (adaptive.isCompactHeight) 12.dp else 16.dp,
                            vertical = if (adaptive.isCompactHeight) 6.dp else 12.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 6.dp else 10.dp),
                ) {
                    if (useInlineHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(0.85f)) {
                                Text(
                                    text = stringResource(R.string.catalog_title),
                                    style = if (adaptive.isCompactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!adaptive.isCompactHeight) {
                                    Text(
                                        text = "${items.size}/$totalCatalogCount items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.catalog_search_hint),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("catalog_search_input"),
                            )
                            OfflineDbBadge()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.catalog_title),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = "${items.size}/$totalCatalogCount items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OfflineDbBadge()
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.catalog_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_search_input"),
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = onlyEndcaps,
                            onClick = onToggleEndcaps,
                            label = { Text("Endcaps") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("filter_endcaps_chip"),
                        )
                        FilterChip(
                            selected = onlyPerishable,
                            onClick = onTogglePerishable,
                            label = { Text("Cold") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("filter_cold_chip"),
                        )
                        availableDepartments.forEach { dept ->
                            FilterChip(
                                selected = selectedDepartment?.equals(dept.displayName, ignoreCase = true) == true,
                                onClick = { onSelectDepartment(dept.displayName) },
                                label = { Text(dept.shortCode) },
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.catalog_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.catalog_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { showAddSheet = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.catalog_add_item))
                        }
                    }
                    FloatingActionButton(
                        onClick = { showAddSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("catalog_add_item_fab"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.catalog_add_item))
                    }
                }
            } else if (isExpanded) {
                val selectedItem = remember(items, selectedDetailUpc) {
                    items.firstOrNull { it.upc == selectedDetailUpc } ?: items.first()
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    // Left Master List Pane
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(items = items, key = { it.upc }) { item ->
                                CatalogItemCard(
                                    item = item,
                                    qtyInCart = cartQuantityByUpc[item.upc] ?: 0,
                                    isSelected = item.upc == selectedItem.upc,
                                    onAddToCart = { onAddToCart(item) },
                                    onRouteOnMap = { onRouteOnMap(item) },
                                    onOpenInfo = { selectedDetailUpc = item.upc },
                                    onEdit = { editingItem = item },
                                )
                            }
                        }

                        FloatingActionButton(
                            onClick = { showAddSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .testTag("catalog_add_item_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.catalog_add_item))
                        }
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Right Detail Pane with POS Barcode + Actions
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = if (adaptive.isTabletDevice) 360.dp else 300.dp, max = 520.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(if (adaptive.isCompactHeight) 14.dp else 20.dp)
                            .testTag("catalog_tablet_detail_pane"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ITEM DETAILS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(onClick = { onOpenItemInfo(selectedItem) }) {
                                Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Full Barcode")
                            }
                        }

                        ScannableBarcodeCard(
                            rawCode = selectedItem.upc,
                            itemName = selectedItem.name,
                        )

                        ItemDetailsAndActionsSection(
                            item = selectedItem,
                            qtyInCart = cartQuantityByUpc[selectedItem.upc] ?: 0,
                            onRouteOnMap = { onRouteOnMap(selectedItem) },
                            onAddToCart = { onAddToCart(selectedItem) },
                            onEditLocation = { editingItem = selectedItem },
                        )
                    }
                }
            } else if (isMediumGrid) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (adaptive.isTabletDevice) 300.dp else 250.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        gridItems(items = items, key = { it.upc }) { item ->
                            CatalogItemCard(
                                item = item,
                                qtyInCart = cartQuantityByUpc[item.upc] ?: 0,
                                isSelected = false,
                                onAddToCart = { onAddToCart(item) },
                                onRouteOnMap = { onRouteOnMap(item) },
                                onOpenInfo = { onOpenItemInfo(item) },
                                onEdit = { editingItem = item },
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { showAddSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("catalog_add_item_fab"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.catalog_add_item))
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items = items, key = { it.upc }) { item ->
                            CatalogItemCard(
                                item = item,
                                qtyInCart = cartQuantityByUpc[item.upc] ?: 0,
                                isSelected = false,
                                onAddToCart = { onAddToCart(item) },
                                onRouteOnMap = { onRouteOnMap(item) },
                                onOpenInfo = { onOpenItemInfo(item) },
                                onEdit = { editingItem = item },
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { showAddSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("catalog_add_item_fab"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.catalog_add_item))
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ItemEditorBottomSheet(
            existingItem = null,
            availableAisles = availableAisles,
            availableDepartments = availableDepartments,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            floorLayout = floorLayout,
            onDismiss = { showAddSheet = false },
            onSave = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, addAfter ->
                onSaveItem(
                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                    perishable, bulky, true, addAfter,
                )
            },
            onSaveWithGridPin = onSaveItemWithGridPin?.let { handler ->
                { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, addAfter, gx, gy ->
                    handler(
                        upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                        perishable, bulky, true, addAfter, gx, gy,
                    )
                }
            },
        )
    }

    editingItem?.let { current ->
        ItemEditorBottomSheet(
            existingItem = current,
            availableAisles = availableAisles,
            availableDepartments = availableDepartments,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            floorLayout = floorLayout,
            onDismiss = { editingItem = null },
            onSave = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _ ->
                onSaveItem(
                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                    perishable, bulky, current.isCustom, false,
                )
            },
            onSaveWithGridPin = onSaveItemWithGridPin?.let { handler ->
                { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _, gx, gy ->
                    handler(
                        upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                        perishable, bulky, current.isCustom, false, gx, gy,
                    )
                }
            },
        )
    }
}

@Composable
private fun OfflineDbBadge() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "OFFLINE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun CatalogItemCard(
    item: WarehouseItemEntity,
    qtyInCart: Int,
    isSelected: Boolean,
    onAddToCart: () -> Unit,
    onRouteOnMap: () -> Unit,
    onOpenInfo: () -> Unit,
    onEdit: () -> Unit,
) {
    Card(
        onClick = onOpenInfo,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_item_card_${item.upc}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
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
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.brand} • ${item.unitSize}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = item.aisle.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = item.bayCode,
                            style = MonoCodeStyle,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${item.shelfNumber} • UPC ${item.upc}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            ItemTagBadges(item = item)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("catalog_add_cart_${item.upc}"),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (qtyInCart > 0) "In Cart ($qtyInCart) +" else "Add",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onRouteOnMap,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("catalog_map_${item.upc}"),
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Locate", maxLines = 1)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditLocationAlt,
                        contentDescription = "Edit shelf or endcap",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
