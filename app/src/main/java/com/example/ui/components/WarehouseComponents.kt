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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.PositionType
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import com.example.ui.theme.BulkySlate
import com.example.ui.theme.ColdChainBgLight
import com.example.ui.theme.ColdChainCyan
import com.example.ui.theme.EndcapBgLight
import com.example.ui.theme.EndcapPurple
import com.example.ui.theme.MonoCodeStyle
import kotlin.math.floor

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
    floorLayout: WarehouseFloorLayout? = null,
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
    val effectiveWidth = (floorLayout?.gridWidth ?: gridWidth).coerceAtLeast(WarehouseFloorplan.MIN_GRID_SIZE)
    val effectiveHeight = (floorLayout?.gridHeight ?: gridHeight).coerceAtLeast(WarehouseFloorplan.MIN_GRID_SIZE)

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
    val initialShelfLevel = remember(existingItem) {
        Regex("""\d+""").find(existingItem?.shelfNumber.orEmpty())?.value?.toIntOrNull()?.coerceIn(1, 20) ?: 2
    }
    var shelfLevel by remember(existingItem) { mutableIntStateOf(initialShelfLevel) }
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
    var useCustomGridPin by remember(existingItem) { mutableStateOf(true) }
    var pinX by remember(existingItem, effectiveWidth) {
        mutableIntStateOf((existingItem?.gridX ?: (effectiveWidth / 2)).coerceIn(1, (effectiveWidth - 2).coerceAtLeast(1)))
    }
    var pinY by remember(existingItem, effectiveHeight) {
        mutableIntStateOf((existingItem?.gridY ?: (effectiveHeight / 2)).coerceIn(1, (effectiveHeight - 2).coerceAtLeast(1)))
    }
    var selectedElementId by remember(existingItem, floorLayout) {
        mutableStateOf<String?>(null)
    }

    var deptMenuExpanded by remember { mutableStateOf(false) }
    var aisleMenuExpanded by remember { mutableStateOf(false) }
    var posMenuExpanded by remember { mutableStateOf(false) }
    var elementMenuExpanded by remember { mutableStateOf(false) }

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

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumericStepperBox(
                    label = "Shelf Level",
                    value = shelfLevel,
                    min = 1,
                    max = 20,
                    onValueChange = { nextLevel ->
                        shelfLevel = nextLevel
                        val tier = when {
                            nextLevel <= 1 -> "Floor"
                            nextLevel == 2 -> "Mid"
                            nextLevel >= 4 -> "Steel"
                            else -> "Upper"
                        }
                        shelfNumber = "Shelf $nextLevel ($tier)"
                    },
                    testTagPrefix = "shelf_level",
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = shelfNumber,
                    onValueChange = { shelfNumber = it },
                    label = { Text("Shelf Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
            }

            OutlinedTextField(
                value = bayCode,
                onValueChange = { bayCode = it },
                label = { Text("Bay Code") },
                singleLine = true,
                textStyle = MonoCodeStyle,
                modifier = Modifier.fillMaxWidth(),
            )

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
                    Switch(
                        checked = useCustomGridPin,
                        onCheckedChange = { useCustomGridPin = it },
                        modifier = Modifier.testTag("custom_position_switch"),
                    )
                }

                if (useCustomGridPin) {
                    val elements = floorLayout?.zones.orEmpty().filter { it.kind != ZoneKind.WALL }
                    val selectedElement = elements.firstOrNull { it.id == selectedElementId }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { elementMenuExpanded = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("floorplan_element_selector"),
                            ) {
                                Text(
                                    text = if (selectedElement != null) {
                                        "Element: ${selectedElement.label} (${selectedElement.xStart}..${selectedElement.xEnd}, ${selectedElement.yStart}..${selectedElement.yEnd})"
                                    } else if (elements.isNotEmpty()) {
                                        "Select Floorplan Element (${elements.size} available)"
                                    } else {
                                        "Select Floorplan Element (Custom Coordinates)"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = elementMenuExpanded,
                                onDismissRequest = { elementMenuExpanded = false },
                            ) {
                                elements.forEach { block ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${block.label} • (${block.xStart},${block.yStart})-(${block.xEnd},${block.yEnd})")
                                        },
                                        onClick = {
                                            selectedElementId = block.id
                                            val midX = ((block.xStart + block.xEnd) / 2).coerceIn(1, (effectiveWidth - 2).coerceAtLeast(1))
                                            val midY = ((block.yStart + block.yEnd) / 2).coerceIn(1, (effectiveHeight - 2).coerceAtLeast(1))
                                            val walkable = floorLayout?.let {
                                                WarehouseFloorplan.nearestWalkable(it, com.example.data.model.GridPoint(midX, midY))
                                            }
                                            pinX = walkable?.x ?: midX
                                            pinY = walkable?.y ?: midY
                                            if (block.label.isNotBlank()) {
                                                aisle = block.label
                                            }
                                            elementMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NumericStepperBox(
                                label = "Grid X",
                                value = pinX,
                                min = 1,
                                max = (effectiveWidth - 2).coerceAtLeast(1),
                                onValueChange = { pinX = it },
                                testTagPrefix = "pin_x",
                                modifier = Modifier.weight(1f),
                            )
                            NumericStepperBox(
                                label = "Grid Y",
                                value = pinY,
                                min = 1,
                                max = (effectiveHeight - 2).coerceAtLeast(1),
                                onValueChange = { pinY = it },
                                testTagPrefix = "pin_y",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        ItemSquarePickerGrid(
                            gridWidth = effectiveWidth,
                            gridHeight = effectiveHeight,
                            zones = floorLayout?.zones.orEmpty(),
                            selectedElementId = selectedElementId,
                            pinX = pinX,
                            pinY = pinY,
                            onSelectSquare = { nextX, nextY, tappedBlock ->
                                pinX = nextX.coerceIn(1, (effectiveWidth - 2).coerceAtLeast(1))
                                pinY = nextY.coerceIn(1, (effectiveHeight - 2).coerceAtLeast(1))
                                if (tappedBlock != null) {
                                    selectedElementId = tappedBlock.id
                                    if (tappedBlock.label.isNotBlank()) {
                                        aisle = tappedBlock.label
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .testTag("item_editor_square_picker_grid"),
                        )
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

@Composable
fun NumericStepperBox(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    var textValue by remember(value) { mutableStateOf(value.toString()) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilledTonalIconButton(
                    onClick = { onValueChange((value - 1).coerceIn(min, max)) },
                    enabled = value > min,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${testTagPrefix}_decrease"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $label",
                        modifier = Modifier.size(16.dp),
                    )
                }
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        textValue = digits
                        digits.toIntOrNull()?.let { parsed ->
                            onValueChange(parsed.coerceIn(min, max))
                        }
                    },
                    singleLine = true,
                    textStyle = MonoCodeStyle.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_input"),
                )
                FilledTonalIconButton(
                    onClick = { onValueChange((value + 1).coerceIn(min, max)) },
                    enabled = value < max,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${testTagPrefix}_increase"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $label",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemSquarePickerGrid(
    gridWidth: Int,
    gridHeight: Int,
    zones: List<WarehouseZoneBlock>,
    selectedElementId: String?,
    pinX: Int,
    pinY: Int,
    onSelectSquare: (x: Int, y: Int, block: WarehouseZoneBlock?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val rackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
    val selectedZoneColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
    val wallColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val pinColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = bgColor,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(gridWidth, gridHeight, zones) {
                    detectTapGestures { tap ->
                        val cellSize = minOf(
                            size.width.toFloat() / gridWidth.coerceAtLeast(1),
                            size.height.toFloat() / gridHeight.coerceAtLeast(1),
                        ).coerceAtLeast(1f)
                        val originX = (size.width - cellSize * gridWidth) / 2f
                        val originY = (size.height - cellSize * gridHeight) / 2f
                        val tappedX = floor((tap.x - originX) / cellSize).toInt().coerceIn(0, gridWidth - 1)
                        val tappedY = floor((tap.y - originY) / cellSize).toInt().coerceIn(0, gridHeight - 1)
                        val hitBlock = zones.firstOrNull { block ->
                            tappedX in block.xStart..block.xEnd && tappedY in block.yStart..block.yEnd
                        }
                        onSelectSquare(tappedX, tappedY, hitBlock)
                    }
                },
        ) {
            val cellSize = minOf(
                size.width / gridWidth.coerceAtLeast(1),
                size.height / gridHeight.coerceAtLeast(1),
            ).coerceAtLeast(1f)
            val originX = (size.width - cellSize * gridWidth) / 2f
            val originY = (size.height - cellSize * gridHeight) / 2f

            for (gx in 0..gridWidth) {
                val x = originX + gx * cellSize
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, originY),
                    end = Offset(x, originY + gridHeight * cellSize),
                    strokeWidth = 0.8f,
                )
            }
            for (gy in 0..gridHeight) {
                val y = originY + gy * cellSize
                drawLine(
                    color = gridLineColor,
                    start = Offset(originX, y),
                    end = Offset(originX + gridWidth * cellSize, y),
                    strokeWidth = 0.8f,
                )
            }

            zones.forEach { block ->
                val fill = when {
                    block.id == selectedElementId -> selectedZoneColor
                    block.kind == ZoneKind.WALL -> wallColor
                    else -> rackColor
                }
                val topLeft = Offset(originX + block.xStart * cellSize, originY + block.yStart * cellSize)
                val rectSize = Size(
                    width = ((block.xEnd - block.xStart + 1).coerceAtLeast(1)) * cellSize,
                    height = ((block.yEnd - block.yStart + 1).coerceAtLeast(1)) * cellSize,
                )
                drawRect(color = fill, topLeft = topLeft, size = rectSize)
                if (block.id == selectedElementId) {
                    drawRect(
                        color = pinColor,
                        topLeft = topLeft,
                        size = rectSize,
                        style = Stroke(width = 2.5f),
                    )
                }
            }

            val cx = originX + (pinX + 0.5f) * cellSize
            val cy = originY + (pinY + 0.5f) * cellSize
            drawCircle(color = Color.White, radius = (cellSize * 0.45f).coerceAtLeast(5f), center = Offset(cx, cy))
            drawCircle(color = pinColor, radius = (cellSize * 0.34f).coerceAtLeast(4f), center = Offset(cx, cy))
        }
    }
}
