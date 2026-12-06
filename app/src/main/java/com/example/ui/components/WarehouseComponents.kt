package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorplan
import com.example.ui.theme.BulkySlate
import com.example.ui.theme.ColdChainBgLight
import com.example.ui.theme.ColdChainCyan
import com.example.ui.theme.EndcapBgLight
import com.example.ui.theme.EndcapPurple
import com.example.ui.theme.MonoCodeStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemTagBadges(
    item: WarehouseItemEntity,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusPill(
            text = item.departmentCode.ifBlank { item.department.take(4).uppercase() },
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                )
            },
        )
        if (!item.endcapLabel.isNullOrBlank() ||
            item.positionType == PositionType.FRONT_ENDCAP ||
            item.positionType == PositionType.BACK_ENDCAP ||
            item.positionType == PositionType.LEFT_ENDCAP ||
            item.positionType == PositionType.RIGHT_ENDCAP ||
            item.positionType == PositionType.CENTER_ACTION_ALLEY ||
            item.positionType == PositionType.FRONT_END_FENCE
        ) {
            StatusPill(
                text = item.endcapLabel ?: item.positionType.displayName,
                containerColor = EndcapBgLight,
                contentColor = EndcapPurple,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                    )
                },
            )
        }
        if (item.isPerishable) {
            StatusPill(
                text = "COLD CHAIN",
                containerColor = ColdChainBgLight,
                contentColor = ColdChainCyan,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                    )
                },
            )
        }
        if (item.isBulky) {
            StatusPill(
                text = "BULKY / BOTTOM CART",
                containerColor = BulkySlate.copy(alpha = 0.14f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                    )
                },
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ItemLocationBanner(
    item: WarehouseItemEntity,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = item.aisle.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = item.bayCode,
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.department,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.shelfNumber,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.endcapLabel ?: item.positionType.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ManualUpcDialog(
    initialCode: String = "",
    sampleItems: List<WarehouseItemEntity> = emptyList(),
    onDismiss: () -> Unit,
    onLookup: (String) -> Unit,
) {
    var code by remember(initialCode) { mutableStateOf(initialCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 520.dp),
        icon = { Icon(imageVector = Icons.Rounded.QrCode2, contentDescription = null) },
        title = { Text("Enter UPC or Item SKU") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Enter UPC-A, UPC-E, EAN-13, EAN-8, ITF-14, Code 128, Code 39, or club item SKU.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.filter { ch ->
                            ch.isDigit() || ch.isLetter() || ch in "-._/+ "
                        }
                    },
                    label = { Text("Barcode / SKU") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (code.isNotBlank()) {
                                onLookup(code.trim())
                                onDismiss()
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_upc_input"),
                )
                if (sampleItems.isNotEmpty()) {
                    Text(
                        text = "Quick Catalog Lookups",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sampleItems.take(5).forEach { sample ->
                            FilterChip(
                                selected = code == sample.upc,
                                onClick = {
                                    onLookup(sample.upc)
                                    onDismiss()
                                },
                                label = {
                                    Text(
                                        text = "${sample.aisle}: ${sample.name.take(16)}…",
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isNotBlank()) {
                        onLookup(code.trim())
                        onDismiss()
                    }
                },
                enabled = code.isNotBlank(),
                modifier = Modifier.testTag("manual_upc_lookup_button"),
            ) {
                Text("Locate Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorBottomSheet(
    existingItem: WarehouseItemEntity?,
    prefilledUpc: String = "",
    addToCartOption: Boolean = false,
    availableAisles: List<String> = emptyList(),
    availableDepartments: List<FloorDepartmentDefinition> = emptyList(),
    gridWidth: Int = WarehouseFloorplan.GRID_WIDTH,
    gridHeight: Int = WarehouseFloorplan.GRID_HEIGHT,
    onDismiss: () -> Unit,
    onSave: (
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
        addToCartAfterSave: Boolean,
    ) -> Unit,
    onSaveWithGridPin: ((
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
        addToCartAfterSave: Boolean,
        customGridX: Int?,
        customGridY: Int?,
    ) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var upc by remember(existingItem, prefilledUpc) {
        mutableStateOf(existingItem?.upc ?: prefilledUpc)
    }
    var sku by remember(existingItem) { mutableStateOf(existingItem?.sku ?: "") }
    var name by remember(existingItem) { mutableStateOf(existingItem?.name ?: "") }
    var brand by remember(existingItem) { mutableStateOf(existingItem?.brand ?: "") }
    var unitSize by remember(existingItem) { mutableStateOf(existingItem?.unitSize ?: "") }
    var department by remember(existingItem, availableDepartments) {
        mutableStateOf(existingItem?.department ?: availableDepartments.firstOrNull()?.displayName ?: "General")
    }
    var departmentCode by remember(existingItem, availableDepartments) {
        mutableStateOf(
            existingItem?.departmentCode?.ifBlank { existingItem.department.take(4).uppercase() }
                ?: availableDepartments.firstOrNull()?.shortCode
                ?: "GEN",
        )
    }
    var aisle by remember(existingItem, availableAisles) {
        mutableStateOf(existingItem?.aisle ?: availableAisles.firstOrNull() ?: "Aisle 1")
    }
    var shelfNumber by remember(existingItem) {
        mutableStateOf(existingItem?.shelfNumber ?: "Shelf 2 (Mid)")
    }
    var bayCode by remember(existingItem) { mutableStateOf(existingItem?.bayCode ?: "A1-B1") }
    var positionType by remember(existingItem) {
        mutableStateOf(existingItem?.positionType ?: PositionType.AISLE_SHELF)
    }
    var endcapLabel by remember(existingItem) {
        mutableStateOf(existingItem?.endcapLabel ?: "")
    }
    var isPerishable by remember(existingItem) {
        mutableStateOf(existingItem?.isPerishable ?: false)
    }
    var isBulky by remember(existingItem) { mutableStateOf(existingItem?.isBulky ?: false) }
    var addToCart by remember { mutableStateOf(addToCartOption) }
    var useCustomGridPin by remember(existingItem) { mutableStateOf(false) }
    var pinX by remember(existingItem, gridWidth) {
        mutableIntStateOf((existingItem?.gridX ?: (gridWidth / 2)).coerceIn(1, (gridWidth - 2).coerceAtLeast(1)))
    }
    var pinY by remember(existingItem, gridHeight) {
        mutableIntStateOf((existingItem?.gridY ?: (gridHeight / 2)).coerceIn(1, (gridHeight - 2).coerceAtLeast(1)))
    }

    var deptMenuExpanded by remember { mutableStateOf(false) }
    var aisleMenuExpanded by remember { mutableStateOf(false) }
    var posMenuExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (existingItem != null) "Update Shelf & Endcap Location" else "Register Offline Warehouse Item",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            OutlinedTextField(
                value = upc,
                onValueChange = { if (existingItem == null) upc = it.trim() },
                enabled = existingItem == null,
                label = { Text("UPC Barcode *") },
                singleLine = true,
                textStyle = MonoCodeStyle,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f),
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("Item # / SKU") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = unitSize,
                    onValueChange = { unitSize = it },
                    label = { Text("Pack Size") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Customizable Department + Code (supports picking from map presets or typing custom)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1.5f)) {
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Department") },
                        singleLine = true,
                        trailingIcon = if (availableDepartments.isNotEmpty()) {
                            {
                                IconButton(onClick = { deptMenuExpanded = true }) {
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Pick floorplan department")
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (availableDepartments.isNotEmpty()) {
                        DropdownMenu(
                            expanded = deptMenuExpanded,
                            onDismissRequest = { deptMenuExpanded = false },
                        ) {
                            availableDepartments.forEach { dept ->
                                DropdownMenuItem(
                                    text = { Text("${dept.displayName} (${dept.shortCode})") },
                                    onClick = {
                                        department = dept.displayName
                                        departmentCode = dept.shortCode
                                        if (dept.isPerishableDefault) {
                                            isPerishable = true
                                        }
                                        if (existingItem == null && dept.defaultAisleHint.isNotBlank()) {
                                            aisle = dept.defaultAisleHint
                                        }
                                        deptMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = departmentCode,
                    onValueChange = { departmentCode = it.uppercase().take(6) },
                    label = { Text("Code") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier.weight(0.75f),
                )
            }

            // Aisle & Position Type
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = aisle,
                        onValueChange = { aisle = it },
                        label = { Text("Aisle / Zone") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { aisleMenuExpanded = true }) {
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Pick aisle or zone")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = aisleMenuExpanded,
                        onDismissRequest = { aisleMenuExpanded = false },
                    ) {
                        availableAisles.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    aisle = option
                                    aisleMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = posMenuExpanded,
                    onExpandedChange = { posMenuExpanded = !posMenuExpanded },
                    modifier = Modifier.weight(1f),
                ) {
                    OutlinedTextField(
                        value = positionType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Position Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = posMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = posMenuExpanded,
                        onDismissRequest = { posMenuExpanded = false },
                    ) {
                        PositionType.entries.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos.displayName) },
                                onClick = {
                                    positionType = pos
                                    posMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shelfNumber,
                    onValueChange = { shelfNumber = it },
                    label = { Text("Shelf # / Level") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                    value = bayCode,
                    onValueChange = { bayCode = it },
                    label = { Text("Bay Code") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier.weight(1f),
                )
            }

            if (positionType == PositionType.FRONT_ENDCAP ||
                positionType == PositionType.BACK_ENDCAP ||
                positionType == PositionType.LEFT_ENDCAP ||
                positionType == PositionType.RIGHT_ENDCAP ||
                positionType == PositionType.CENTER_ACTION_ALLEY ||
                positionType == PositionType.FRONT_END_FENCE
            ) {
                OutlinedTextField(
                    value = endcapLabel,
                    onValueChange = { endcapLabel = it },
                    label = { Text("Endcap / Display Label (Optional)") },
                    placeholder = { Text("e.g. Left Endcap • Aisle 4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cold-Chain / Perishable Priority", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isPerishable, onCheckedChange = { isPerishable = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Heavy / Bulky (6-Wheel Cart Bottom)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isBulky, onCheckedChange = { isBulky = it })
            }
            if (existingItem == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Add to 6-Wheel Cart immediately", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = addToCart, onCheckedChange = { addToCart = it })
                }
            }

            if (onSaveWithGridPin != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Map Grid Pin", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (useCustomGridPin) "Pinned at ($pinX, $pinY)" else "Auto-place from aisle & zone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = useCustomGridPin, onCheckedChange = { useCustomGridPin = it })
                }

                if (useCustomGridPin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("X: $pinX", style = MonoCodeStyle)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilledTonalIconButton(
                                    onClick = { if (pinX > 1) pinX-- },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease X")
                                }
                                FilledTonalIconButton(
                                    onClick = { if (pinX < gridWidth - 2) pinX++ },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase X")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Y: $pinY", style = MonoCodeStyle)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilledTonalIconButton(
                                    onClick = { if (pinY > 1) pinY-- },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease Y")
                                }
                                FilledTonalIconButton(
                                    onClick = { if (pinY < gridHeight - 2) pinY++ },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase Y")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val cleanDept = department.trim().ifEmpty { "General" }
                        val cleanCode = departmentCode.trim().ifEmpty { cleanDept.take(4).uppercase() }
                        if (onSaveWithGridPin != null) {
                            onSaveWithGridPin(
                                upc,
                                sku,
                                name,
                                brand,
                                unitSize,
                                cleanDept,
                                cleanCode,
                                aisle,
                                shelfNumber,
                                bayCode,
                                positionType,
                                endcapLabel.takeIf { it.isNotBlank() },
                                isPerishable,
                                isBulky,
                                addToCart,
                                if (useCustomGridPin) pinX else null,
                                if (useCustomGridPin) pinY else null,
                            )
                        } else {
                            onSave(
                                upc,
                                sku,
                                name,
                                brand,
                                unitSize,
                                cleanDept,
                                cleanCode,
                                aisle,
                                shelfNumber,
                                bayCode,
                                positionType,
                                endcapLabel.takeIf { it.isNotBlank() },
                                isPerishable,
                                isBulky,
                                addToCart,
                            )
                        }
                        onDismiss()
                    },
                    enabled = upc.isNotBlank() && name.isNotBlank(),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_item_button"),
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (existingItem != null) "Save Location" else "Save Offline")
                }
            }
        }
    }
}
