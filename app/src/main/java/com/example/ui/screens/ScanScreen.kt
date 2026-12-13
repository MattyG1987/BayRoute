package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import com.example.scanner.BarcodeScannerPreview
import com.example.ui.ScanResultState
import com.example.ui.components.ItemEditorBottomSheet
import com.example.ui.components.ItemLocationBanner
import com.example.ui.components.ItemTagBadges
import com.example.ui.components.ManualUpcDialog
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.ReturnEmeraldBgLight
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@Composable
fun ScanScreen(
    scanResult: ScanResultState,
    continuousScanToCart: Boolean,
    cartCount: Int,
    onToggleContinuousMode: (Boolean) -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onClearScanResult: () -> Unit,
    onAddToCart: (WarehouseItemEntity) -> Unit,
    onRouteOnMap: (WarehouseItemEntity) -> Unit,
    onOpenItemInfo: (WarehouseItemEntity) -> Unit,
    onOpenCart: () -> Unit,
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
    sampleItems: List<WarehouseItemEntity> = emptyList(),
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
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    var showManualDialog by rememberSaveable { mutableStateOf(false) }
    var registerUnknownUpc by remember { mutableStateOf<String?>(null) }
    var editingMatchedItem by remember { mutableStateOf<WarehouseItemEntity?>(null) }
    val rootAdaptive = rememberAdaptiveLayoutSpec()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Mode Bar (compact single-row in short landscape, roomy stacked header otherwise)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            if (rootAdaptive.isCompactHeight) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.scan_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = continuousScanToCart,
                            onClick = { onToggleContinuousMode(true) },
                            label = { Text(stringResource(R.string.scan_mode_cart)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AddShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("mode_add_to_cart_chip"),
                        )
                        FilterChip(
                            selected = !continuousScanToCart,
                            onClick = { onToggleContinuousMode(false) },
                            label = { Text(stringResource(R.string.scan_mode_lookup)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("mode_quick_lookup_chip"),
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("scan_cart_pill"),
                    ) {
                        Text("Cart ($cartCount)")
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.scan_title),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = "Offline ML Kit • Zero network required",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onOpenCart,
                            modifier = Modifier.testTag("scan_cart_pill"),
                        ) {
                            Text("Cart ($cartCount)")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = continuousScanToCart,
                            onClick = { onToggleContinuousMode(true) },
                            label = { Text(stringResource(R.string.scan_mode_cart)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AddShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("mode_add_to_cart_chip"),
                        )
                        FilterChip(
                            selected = !continuousScanToCart,
                            onClick = { onToggleContinuousMode(false) },
                            label = { Text(stringResource(R.string.scan_mode_lookup)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("mode_quick_lookup_chip"),
                        )
                    }
                }
            }
        }

        // Adaptive Viewport: Side-by-Side (Landscape phones & Tablets), Top-Bottom (Portrait Tablet), Overlay (Portrait Phone)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val adaptive = rememberAdaptiveLayoutSpec(
                availableWidth = maxWidth,
                availableHeight = maxHeight,
            )

            if (adaptive.useSideBySidePanes) {
                val pad = if (adaptive.isCompactHeight) 10.dp else 16.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    horizontalArrangement = Arrangement.spacedBy(pad),
                ) {
                    // Left Pane: Camera Scanner
                    Box(
                        modifier = Modifier
                            .weight(if (adaptive.isTabletDevice) 1.2f else 1.05f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        ScannerCameraPane(
                            hasCameraPermission = hasCameraPermission,
                            torchEnabled = torchEnabled,
                            isScanningActive = registerUnknownUpc == null && editingMatchedItem == null && !showManualDialog,
                            onToggleTorch = { torchEnabled = !torchEnabled },
                            onOpenManualDialog = { showManualDialog = true },
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onBarcodeScanned = onBarcodeScanned,
                        )
                    }

                    // Right Supporting Pane: Scan Result Inspector & Manual Lookup
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .widthIn(min = if (adaptive.isTabletDevice) 310.dp else 230.dp, max = 460.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (scanResult) {
                            is ScanResultState.Matched -> {
                                ScannedMatchedCard(
                                    state = scanResult,
                                    onDismiss = onClearScanResult,
                                    onAddToCart = { onAddToCart(scanResult.item) },
                                    onRouteOnMap = { onRouteOnMap(scanResult.item) },
                                    onOpenItemInfo = { onOpenItemInfo(scanResult.item) },
                                    onEditLocation = { editingMatchedItem = scanResult.item },
                                )
                            }
                            is ScanResultState.UnknownUpc -> {
                                UnknownUpcCard(
                                    upc = scanResult.upc,
                                    onDismiss = onClearScanResult,
                                    onRegister = { registerUnknownUpc = scanResult.upc },
                                )
                            }
                            ScanResultState.Ready -> {
                                TabletReadyScannerCard(
                                    continuousScanToCart = continuousScanToCart,
                                    sampleItems = sampleItems,
                                    onOpenManualDialog = { showManualDialog = true },
                                    onSampleScan = onBarcodeScanned,
                                )
                            }
                        }
                    }
                }
            } else if (adaptive.useStackedTabletPortrait) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        ScannerCameraPane(
                            hasCameraPermission = hasCameraPermission,
                            torchEnabled = torchEnabled,
                            isScanningActive = registerUnknownUpc == null && editingMatchedItem == null && !showManualDialog,
                            onToggleTorch = { torchEnabled = !torchEnabled },
                            onOpenManualDialog = { showManualDialog = true },
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onBarcodeScanned = onBarcodeScanned,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (scanResult) {
                            is ScanResultState.Matched -> {
                                ScannedMatchedCard(
                                    state = scanResult,
                                    onDismiss = onClearScanResult,
                                    onAddToCart = { onAddToCart(scanResult.item) },
                                    onRouteOnMap = { onRouteOnMap(scanResult.item) },
                                    onOpenItemInfo = { onOpenItemInfo(scanResult.item) },
                                    onEditLocation = { editingMatchedItem = scanResult.item },
                                )
                            }
                            is ScanResultState.UnknownUpc -> {
                                UnknownUpcCard(
                                    upc = scanResult.upc,
                                    onDismiss = onClearScanResult,
                                    onRegister = { registerUnknownUpc = scanResult.upc },
                                )
                            }
                            ScanResultState.Ready -> {
                                TabletReadyScannerCard(
                                    continuousScanToCart = continuousScanToCart,
                                    sampleItems = sampleItems,
                                    onOpenManualDialog = { showManualDialog = true },
                                    onSampleScan = onBarcodeScanned,
                                )
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    ScannerCameraPane(
                        hasCameraPermission = hasCameraPermission,
                        torchEnabled = torchEnabled,
                        isScanningActive = registerUnknownUpc == null && editingMatchedItem == null && !showManualDialog,
                        onToggleTorch = { torchEnabled = !torchEnabled },
                        onOpenManualDialog = { showManualDialog = true },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onBarcodeScanned = onBarcodeScanned,
                    )

                    // Bottom Scan Result Overlay Card on Compact Phones
                    androidx.compose.animation.AnimatedVisibility(
                        visible = scanResult !is ScanResultState.Ready,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .heightIn(max = (adaptive.availableHeightDp * 0.72f))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        when (scanResult) {
                            is ScanResultState.Matched -> {
                                ScannedMatchedCard(
                                    state = scanResult,
                                    onDismiss = onClearScanResult,
                                    onAddToCart = { onAddToCart(scanResult.item) },
                                    onRouteOnMap = { onRouteOnMap(scanResult.item) },
                                    onOpenItemInfo = { onOpenItemInfo(scanResult.item) },
                                    onEditLocation = { editingMatchedItem = scanResult.item },
                                )
                            }
                            is ScanResultState.UnknownUpc -> {
                                UnknownUpcCard(
                                    upc = scanResult.upc,
                                    onDismiss = onClearScanResult,
                                    onRegister = { registerUnknownUpc = scanResult.upc },
                                )
                            }
                            ScanResultState.Ready -> Unit
                        }
                    }

                    // Bottom Manual Entry Chip when idle and camera is active
                    if (hasCameraPermission && scanResult is ScanResultState.Ready) {
                        Surface(
                            onClick = { showManualDialog = true },
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                                .testTag("idle_manual_entry_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Type UPC / Test Warehouse Barcode",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        ManualUpcDialog(
            sampleItems = sampleItems,
            onDismiss = { showManualDialog = false },
            onLookup = onBarcodeScanned,
        )
    }

    registerUnknownUpc?.let { unknownCode ->
        ItemEditorBottomSheet(
            existingItem = null,
            prefilledUpc = unknownCode,
            addToCartOption = true,
            availableAisles = availableAisles,
            availableDepartments = availableDepartments,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            floorLayout = floorLayout,
            onDismiss = { registerUnknownUpc = null },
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

    editingMatchedItem?.let { itemToEdit ->
        ItemEditorBottomSheet(
            existingItem = itemToEdit,
            availableAisles = availableAisles,
            availableDepartments = availableDepartments,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            floorLayout = floorLayout,
            onDismiss = { editingMatchedItem = null },
            onSave = { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _ ->
                onSaveItem(
                    upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                    perishable, bulky, itemToEdit.isCustom, false,
                )
            },
            onSaveWithGridPin = onSaveItemWithGridPin?.let { handler ->
                { upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap, perishable, bulky, _, gx, gy ->
                    handler(
                        upc, sku, name, brand, unitSize, dept, deptCode, aisle, shelf, bay, pos, endcap,
                        perishable, bulky, itemToEdit.isCustom, false, gx, gy,
                    )
                }
            },
        )
    }
}

@Composable
private fun ScannedMatchedCard(
    state: ScanResultState.Matched,
    onDismiss: () -> Unit,
    onAddToCart: () -> Unit,
    onRouteOnMap: () -> Unit,
    onOpenItemInfo: () -> Unit,
    onEditLocation: () -> Unit,
) {
    val item = state.item
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scan_matched_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (state.addedToCart) {
                            Surface(
                                color = ReturnEmeraldBgLight,
                                contentColor = ReturnEmerald,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "IN 6-WHEEL CART (x${state.quantityInCart})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "UPC ${item.upc}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.brand} • ${item.unitSize} • SKU ${item.sku}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close result")
                }
            }

            ItemLocationBanner(item = item)
            ItemTagBadges(item = item)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRouteOnMap,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_route_on_map_button"),
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.scan_view_on_map))
                }
                FilledTonalButton(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_add_cart_button"),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.quantityInCart > 0) "+1 Cart" else "Add to Cart")
                }
                FilledTonalIconButton(
                    onClick = onOpenItemInfo,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("scan_open_item_info_button"),
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Open item info and POS barcode")
                }
                FilledTonalIconButton(
                    onClick = onEditLocation,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Rounded.EditLocationAlt, contentDescription = "Edit shelf location")
                }
            }
        }
    }
}

@Composable
private fun UnknownUpcCard(
    upc: String,
    onDismiss: () -> Unit,
    onRegister: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scan_unknown_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.scan_unknown_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                }
            }
            Text(
                text = "Scanned Code: $upc",
                style = MonoCodeStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Assign its warehouse department, aisle, and shelf/endcap offline so future scans find it immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRegister,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_unknown_upc_button"),
            ) {
                Text(stringResource(R.string.scan_register_item))
            }
        }
    }
}

@Composable
private fun ScannerCameraPane(
    hasCameraPermission: Boolean,
    torchEnabled: Boolean,
    isScanningActive: Boolean,
    onToggleTorch: () -> Unit,
    onOpenManualDialog: () -> Unit,
    onRequestPermission: () -> Unit,
    onBarcodeScanned: (String) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            BarcodeScannerPreview(
                torchEnabled = torchEnabled,
                isScanningActive = isScanningActive,
                onBarcodeScanned = onBarcodeScanned,
                modifier = Modifier.fillMaxSize(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.scan_hint_align),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(
                        onClick = onToggleTorch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("torch_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = stringResource(R.string.scan_torch_toggle),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onOpenManualDialog,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("manual_upc_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = stringResource(R.string.scan_manual_upc),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.scan_camera_permission_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.scan_camera_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.testTag("grant_camera_button"),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.scan_grant_permission))
                    }
                    OutlinedButton(
                        onClick = onOpenManualDialog,
                        modifier = Modifier.testTag("manual_upc_fallback_button"),
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scan_manual_upc))
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletReadyScannerCard(
    continuousScanToCart: Boolean,
    sampleItems: List<WarehouseItemEntity>,
    onOpenManualDialog: () -> Unit,
    onSampleScan: (String) -> Unit,
) {
    val quickSamples = remember(sampleItems) { sampleItems.take(4) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Ready for Warehouse Scan",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = if (continuousScanToCart) {
                    "Scanned items are automatically queued onto your 6-wheel cart and sorted into the shortest floor route."
                } else {
                    "Quick Lookup mode active — scan any UPC, EAN, ITF-14, Code 128, or Code 39 tag to check its aisle and shelf."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenManualDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tablet_manual_entry_button"),
            ) {
                Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enter Barcode / SKU Manually")
            }
            if (quickSamples.isNotEmpty()) {
                Text(
                    text = "QUICK OFFLINE CATALOG LOOKUPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                quickSamples.forEach { sample ->
                    OutlinedButton(
                        onClick = { onSampleScan(sample.upc) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${sample.aisle} • ${sample.name}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

