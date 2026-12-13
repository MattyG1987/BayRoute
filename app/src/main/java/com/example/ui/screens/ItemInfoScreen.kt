package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import com.example.ui.components.ItemEditorBottomSheet
import com.example.ui.components.ItemLocationBanner
import com.example.ui.components.ItemTagBadges
import com.example.ui.components.ScannableBarcodeCard
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@Composable
fun ItemInfoScreen(
    item: WarehouseItemEntity?,
    qtyInCart: Int,
    onBack: () -> Unit,
    onAddToCart: (WarehouseItemEntity) -> Unit,
    onRouteOnMap: (WarehouseItemEntity) -> Unit,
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
    var showEditSheet by remember { mutableStateOf(false) }
    val rootAdaptive = rememberAdaptiveLayoutSpec()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Sub-screen Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = if (rootAdaptive.isCompactHeight) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("item_info_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Column {
                        Text(
                            text = "Item Info & POS Barcode",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (item != null) {
                            Text(
                                text = "SKU ${item.sku} • ${item.department}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (item != null) {
                    IconButton(
                        onClick = { showEditSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("item_info_edit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditLocationAlt,
                            contentDescription = "Edit shelf or endcap",
                        )
                    }
                }
            }
        }

        if (item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Item not found in local database",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) {
                    Text("Go Back")
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val adaptive = rememberAdaptiveLayoutSpec(
                    availableWidth = maxWidth,
                    availableHeight = maxHeight,
                )
                val isWide = adaptive.useSideBySidePanes || maxWidth >= 560.dp
                if (isWide) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (adaptive.isCompactHeight) 12.dp else 20.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1080.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 14.dp else 20.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            // Left Column: Top Scannable POS Barcode Card (independently scrollable in compact landscape)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                ScannableBarcodeCard(
                                    rawCode = item.upc,
                                    itemName = item.name,
                                )
                            }

                            // Right Column: Product Info, Location & Actions
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ItemDetailsAndActionsSection(
                                    item = item,
                                    qtyInCart = qtyInCart,
                                    onRouteOnMap = { onRouteOnMap(item) },
                                    onAddToCart = { onAddToCart(item) },
                                    onEditLocation = { showEditSheet = true },
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Scannable POS Barcode at the VERY TOP for easily adding to customer's cart
                        ScannableBarcodeCard(
                            rawCode = item.upc,
                            itemName = item.name,
                        )
                        ItemDetailsAndActionsSection(
                            item = item,
                            qtyInCart = qtyInCart,
                            onRouteOnMap = { onRouteOnMap(item) },
                            onAddToCart = { onAddToCart(item) },
                            onEditLocation = { showEditSheet = true },
                        )
                    }
                }
            }
        }
    }

    if (showEditSheet && item != null) {
        ItemEditorBottomSheet(
            existingItem = item,
            availableAisles = availableAisles,
            availableDepartments = availableDepartments,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            floorLayout = floorLayout,
            onDismiss = { showEditSheet = false },
            onSave = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _ ->
                onSaveItem(
                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                    perishable, bulky, item.isCustom, false,
                )
            },
            onSaveWithGridPin = onSaveItemWithGridPin?.let { handler ->
                { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _, gx, gy ->
                    handler(
                        upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                        perishable, bulky, item.isCustom, false, gx, gy,
                    )
                }
            },
        )
    }
}

@Composable
internal fun ItemDetailsAndActionsSection(
    item: WarehouseItemEntity,
    qtyInCart: Int,
    onRouteOnMap: () -> Unit,
    onAddToCart: () -> Unit,
    onEditLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Product Identity Card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "${item.brand} • ${item.unitSize}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column {
                    Text(
                        text = "PRIMARY UPC",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.upc,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Column {
                    Text(
                        text = "CLUB ITEM #",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.sku,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            ItemTagBadges(item = item)
        }
    }

    // Warehouse Shelf / Aisle / Endcap Location
    ItemLocationBanner(item = item)

    // Return & Location Actions
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onRouteOnMap,
            modifier = Modifier
                .weight(1f)
                .testTag("item_info_route_button"),
        ) {
            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Route on Map")
        }
        FilledTonalButton(
            onClick = onAddToCart,
            modifier = Modifier
                .weight(1f)
                .testTag("item_info_add_cart_button"),
        ) {
            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (qtyInCart > 0) "6-Wheel ($qtyInCart) +1" else "Add to 6-Wheel")
        }
    }

    OutlinedButton(
        onClick = onEditLocation,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Update Shelf / Aisle / Endcap")
    }
}

