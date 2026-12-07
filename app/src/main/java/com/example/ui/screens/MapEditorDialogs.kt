package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.routing.FloorZoneTypeDefinition
import com.example.routing.FloorplanDetectionResult
import com.example.routing.FloorplanSizePreset
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.ZoneKind
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import java.util.UUID
import kotlin.math.roundToInt

val FLOORPLAN_COLOR_SWATCHES: List<Pair<String, String?>> = listOf(
    "Default" to null,
    "Slate" to "#33475B",
    "Charcoal Wall" to "#1E293B",
    "Ocean Blue" to "#0284C7",
    "Emerald" to "#059669",
    "Amber" to "#D97706",
    "Plum" to "#7C3AED",
    "Crimson" to "#DC2626",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GridResizeAndBackgroundDialog(
    layout: WarehouseFloorLayout,
    isAnalyzingImage: Boolean,
    lastDetectionSummary: String?,
    onDismiss: () -> Unit,
    onApplyGridSize: (newWidth: Int, newHeight: Int, scaleZones: Boolean) -> Unit,
    onClearFloorZones: () -> Unit,
    onPickBackgroundImage: (Uri) -> Unit,
    onUpdateBackgroundOpacity: (Float) -> Unit,
    onRemoveBackgroundImage: () -> Unit,
    onAutoDetectFromBackground: (imagePath: String, sensitivity: Float, replaceExisting: Boolean) -> Unit,
) {
    var widthDraft by remember(layout.gridWidth) { mutableStateOf(layout.gridWidth.toString()) }
    var heightDraft by remember(layout.gridHeight) { mutableStateOf(layout.gridHeight.toString()) }
    var scaleProportionally by remember { mutableStateOf(true) }
    var sensitivity by remember { mutableFloatStateOf(0.55f) }
    var replaceExistingOnDetect by remember { mutableStateOf(true) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickBackgroundImage(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 560.dp),
        title = { Text("Grid Size & Floorplan Image") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "NON-SQUARE & LARGE FLOOR DIMENSIONS (${WarehouseFloorplan.MIN_GRID_SIZE}–${WarehouseFloorplan.MAX_GRID_SIZE})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FloorplanSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = layout.gridWidth == preset.gridWidth && layout.gridHeight == preset.gridHeight,
                            onClick = {
                                widthDraft = preset.gridWidth.toString()
                                heightDraft = preset.gridHeight.toString()
                                onApplyGridSize(preset.gridWidth, preset.gridHeight, scaleProportionally)
                            },
                            label = { Text(preset.title) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = widthDraft,
                        onValueChange = { raw -> widthDraft = raw.filter { it.isDigit() }.take(2) },
                        label = { Text("Width (Cols)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grid_width_input"),
                    )
                    OutlinedTextField(
                        value = heightDraft,
                        onValueChange = { raw -> heightDraft = raw.filter { it.isDigit() }.take(2) },
                        label = { Text("Height (Rows)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grid_height_input"),
                    )
                    FilledTonalButton(
                        onClick = {
                            val w = (widthDraft.toIntOrNull() ?: layout.gridWidth)
                                .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
                            val h = (heightDraft.toIntOrNull() ?: layout.gridHeight)
                                .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
                            widthDraft = w.toString()
                            heightDraft = h.toString()
                            onApplyGridSize(w, h, scaleProportionally)
                        },
                        modifier = Modifier.testTag("apply_grid_size_button"),
                    ) {
                        Text("Apply")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Scale existing racks & zones proportionally",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = scaleProportionally,
                        onCheckedChange = { scaleProportionally = it },
                    )
                }

                HorizontalDivider()

                Text(
                    text = "FLOORPLAN BACKGROUND IMAGE & AUTO-SETUP",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Upload an image of your warehouse floorplan to trace manually or automatically generate structural walls and horizontal/vertical racks offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_floorplan_image_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (layout.backgroundImagePath != null) "Change Image" else "Pick Floorplan Image")
                    }

                    if (layout.backgroundImagePath != null) {
                        OutlinedButton(
                            onClick = onRemoveBackgroundImage,
                            modifier = Modifier.testTag("remove_floorplan_image_button"),
                        ) {
                            Icon(Icons.Rounded.HideImage, contentDescription = "Remove background image", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (layout.backgroundImagePath != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Background Opacity: ${(layout.backgroundOpacity * 100).roundToInt()}%",
                            style = MonoCodeStyle,
                        )
                        Slider(
                            value = layout.backgroundOpacity.coerceIn(0.08f, 0.90f),
                            onValueChange = onUpdateBackgroundOpacity,
                            valueRange = 0.08f..0.90f,
                        )

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Auto-Detect Walls & Racks",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Sensitivity: ${(sensitivity * 100).roundToInt()}%",
                                    style = MonoCodeStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Slider(
                                    value = sensitivity,
                                    onValueChange = { sensitivity = it },
                                    valueRange = 0.2f..0.85f,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Replace existing walls & racks",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = replaceExistingOnDetect,
                                        onCheckedChange = { replaceExistingOnDetect = it },
                                    )
                                }
                                Button(
                                    onClick = {
                                        onAutoDetectFromBackground(
                                            layout.backgroundImagePath,
                                            sensitivity,
                                            replaceExistingOnDetect,
                                        )
                                    },
                                    enabled = !isAnalyzingImage,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auto_detect_floorplan_button"),
                                ) {
                                    if (isAnalyzingImage) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isAnalyzingImage) "Scanning Image..." else "Auto-Setup Racks & Walls")
                                }
                                lastDetectionSummary?.let { summary ->
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = onClearFloorZones,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.LayersClear, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear All Zones & Aisle Anchors")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomMapDataDialog(
    layout: WarehouseFloorLayout,
    onDismiss: () -> Unit,
    onUpdateLayoutMetadata: (
        zonesTypes: List<FloorZoneTypeDefinition>,
        aisleTags: List<String>,
        departments: List<FloorDepartmentDefinition>,
        startLocations: List<FloorStartLocation>,
        defaultStartLocationId: String?,
    ) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var departments by remember(layout.departments) { mutableStateOf(layout.departments) }
    var aisleTags by remember(layout.standardAisleTags) { mutableStateOf(layout.standardAisleTags) }
    var zoneTypes by remember(layout.customZoneTypes) { mutableStateOf(layout.customZoneTypes) }
    var startLocations by remember(layout.startLocations) { mutableStateOf(layout.startLocations) }
    var defaultStartId by remember(layout.defaultStartLocationId) { mutableStateOf(layout.defaultStartLocationId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 600.dp),
        icon = { Icon(Icons.Rounded.Category, contentDescription = null) },
        title = { Text("Customize Floorplan Data") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Departments, aisle tags, zone types, and start locations are saved with this floorplan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Starts (${startLocations.size})", maxLines = 1) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Depts (${departments.size})", maxLines = 1) },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Aisles (${aisleTags.size})", maxLines = 1) },
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Zones (${zoneTypes.size})", maxLines = 1) },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> StartLocationsEditorSection(
                            layout = layout,
                            startLocations = startLocations,
                            defaultStartId = defaultStartId,
                            onChange = { nextList, nextDefault ->
                                startLocations = nextList
                                defaultStartId = nextDefault
                            },
                        )
                        1 -> DepartmentsEditorSection(
                            departments = departments,
                            onChange = { departments = it },
                        )
                        2 -> AisleTagsEditorSection(
                            aisleTags = aisleTags,
                            onChange = { aisleTags = it },
                        )
                        else -> ZoneTypesEditorSection(
                            zoneTypes = zoneTypes,
                            onChange = { zoneTypes = it },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUpdateLayoutMetadata(zoneTypes, aisleTags, departments, startLocations, defaultStartId)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_map_data_button"),
            ) {
                Text("Apply to Floorplan")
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
private fun StartLocationsEditorSection(
    layout: WarehouseFloorLayout,
    startLocations: List<FloorStartLocation>,
    defaultStartId: String?,
    onChange: (List<FloorStartLocation>, String?) -> Unit,
) {
    var labelDraft by remember { mutableStateOf("") }
    var xDraft by remember(layout.gridWidth) { mutableStateOf((layout.gridWidth / 2).toString()) }
    var yDraft by remember(layout.gridHeight) { mutableStateOf((layout.gridHeight - 4).coerceAtLeast(1).toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = labelDraft,
            onValueChange = { labelDraft = it },
            label = { Text("Start Location Name *") },
            placeholder = { Text("e.g. Front Registers / Dock Door 2") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_start_label_input"),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = xDraft,
                onValueChange = { raw -> xDraft = raw.filter { it.isDigit() }.take(2) },
                label = { Text("Grid X") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f),
            )
            OutlinedTextField(
                value = yDraft,
                onValueChange = { raw -> yDraft = raw.filter { it.isDigit() }.take(2) },
                label = { Text("Grid Y") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f),
            )
            FilledTonalButton(
                onClick = {
                    val clean = labelDraft.trim()
                    if (clean.isNotEmpty()) {
                        val rawX = (xDraft.toIntOrNull() ?: (layout.gridWidth / 2))
                            .coerceIn(1, (layout.gridWidth - 2).coerceAtLeast(1))
                        val rawY = (yDraft.toIntOrNull() ?: (layout.gridHeight - 2))
                            .coerceIn(1, (layout.gridHeight - 2).coerceAtLeast(1))
                        val walkable = WarehouseFloorplan.nearestWalkable(layout, GridPoint(rawX, rawY))
                        val created = FloorStartLocation(
                            id = "start_${UUID.randomUUID().toString().take(8)}",
                            label = clean,
                            x = walkable.x,
                            y = walkable.y,
                        )
                        val nextList = startLocations + created
                        val nextDefault = defaultStartId ?: created.id
                        onChange(nextList, nextDefault)
                        labelDraft = ""
                    }
                },
                enabled = labelDraft.isNotBlank(),
                modifier = Modifier.testTag("add_custom_start_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add")
            }
        }

        HorizontalDivider()

        if (startLocations.isEmpty()) {
            Text(
                text = "No custom start locations saved yet. Add one above or use the Start Pin tool on the map canvas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            startLocations.forEach { start ->
                val isDefault = defaultStartId == start.id
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = if (isDefault) ReturnEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = start.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = "Grid (${start.x}, ${start.y})${if (isDefault) " • Default Start" else ""}",
                                    style = MonoCodeStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onChange(startLocations, start.id) },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Set as default start location",
                                tint = if (isDefault) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextList = startLocations.filterNot { it.id == start.id }
                                val nextDefault = if (defaultStartId == start.id) nextList.firstOrNull()?.id else defaultStartId
                                onChange(nextList, nextDefault)
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete start location", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DepartmentsEditorSection(
    departments: List<FloorDepartmentDefinition>,
    onChange: (List<FloorDepartmentDefinition>) -> Unit,
) {
    var nameDraft by remember { mutableStateOf("") }
    var codeDraft by remember { mutableStateOf("") }
    var hintDraft by remember { mutableStateOf("") }
    var perishableDraft by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                label = { Text("Department Name") },
                placeholder = { Text("e.g. Bulk Dairy") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("custom_dept_name_input"),
            )
            OutlinedTextField(
                value = codeDraft,
                onValueChange = { codeDraft = it.uppercase().take(6) },
                label = { Text("Code") },
                placeholder = { Text("DAIRY") },
                singleLine = true,
                textStyle = MonoCodeStyle,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("custom_dept_code_input"),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = hintDraft,
                onValueChange = { hintDraft = it },
                label = { Text("Default Aisle Hint") },
                placeholder = { Text("e.g. Cooler 1") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Cold", style = MaterialTheme.typography.labelSmall)
                Switch(
                    checked = perishableDraft,
                    onCheckedChange = { perishableDraft = it },
                )
            }
            FilledTonalButton(
                onClick = {
                    val clean = nameDraft.trim()
                    if (clean.isNotEmpty()) {
                        val code = codeDraft.trim().ifEmpty { clean.take(4).uppercase() }
                        val item = FloorDepartmentDefinition(
                            id = "dept_${UUID.randomUUID().toString().take(6)}",
                            displayName = clean,
                            shortCode = code,
                            defaultAisleHint = hintDraft.trim(),
                            isPerishableDefault = perishableDraft,
                        )
                        onChange(departments + item)
                        nameDraft = ""
                        codeDraft = ""
                        hintDraft = ""
                        perishableDraft = false
                    }
                },
                enabled = nameDraft.isNotBlank(),
                modifier = Modifier.testTag("add_custom_dept_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add")
            }
        }

        HorizontalDivider()

        if (departments.isEmpty()) {
            Text(
                text = "No custom departments yet. Add departments for this floorplan above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            departments.forEach { dept ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${dept.shortCode} • ${dept.displayName}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            val meta = listOfNotNull(
                                dept.defaultAisleHint.takeIf { it.isNotBlank() },
                                if (dept.isPerishableDefault) "Cold Priority" else null,
                            ).joinToString(" • ")
                            if (meta.isNotEmpty()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(
                            onClick = { onChange(departments.filterNot { it.id == dept.id }) },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete department", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AisleTagsEditorSection(
    aisleTags: List<String>,
    onChange: (List<String>) -> Unit,
) {
    var singleTagDraft by remember { mutableStateOf("") }
    var quickRangeCount by remember { mutableStateOf("8") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = singleTagDraft,
                onValueChange = { singleTagDraft = it },
                label = { Text("Aisle or Location Tag") },
                placeholder = { Text("e.g. Row B / Aisle 14") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_aisle_tag_input"),
            )
            FilledTonalButton(
                onClick = {
                    val clean = singleTagDraft.trim()
                    if (clean.isNotEmpty() && aisleTags.none { it.equals(clean, ignoreCase = true) }) {
                        onChange(aisleTags + clean)
                        singleTagDraft = ""
                    }
                },
                enabled = singleTagDraft.isNotBlank(),
                modifier = Modifier.testTag("add_custom_aisle_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add")
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = quickRangeCount,
                onValueChange = { raw -> quickRangeCount = raw.filter { it.isDigit() }.take(2) },
                label = { Text("Quick Generate Aisles 1..N") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    val count = (quickRangeCount.toIntOrNull() ?: 6).coerceIn(1, 50)
                    val merged = LinkedHashSet(aisleTags)
                    for (i in 1..count) merged.add("Aisle $i")
                    onChange(merged.toList())
                },
            ) {
                Text("Generate")
            }
        }

        HorizontalDivider()

        if (aisleTags.isEmpty()) {
            Text(
                text = "No standard aisle tags defined yet. Add tags or generate Aisle 1..N.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                aisleTags.forEach { tag ->
                    FilterChip(
                        selected = true,
                        onClick = { onChange(aisleTags.filterNot { it == tag }) },
                        label = { Text(tag) },
                        trailingIcon = {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove $tag", modifier = Modifier.size(15.dp))
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ZoneTypesEditorSection(
    zoneTypes: List<FloorZoneTypeDefinition>,
    onChange: (List<FloorZoneTypeDefinition>) -> Unit,
) {
    var nameDraft by remember { mutableStateOf("") }
    var labelDraft by remember { mutableStateOf("") }
    var baseKind by remember { mutableStateOf(ZoneKind.RACK) }
    var kindMenuExpanded by remember { mutableStateOf(false) }
    var defaultW by remember { mutableStateOf("4") }
    var defaultH by remember { mutableStateOf("2") }
    var showEndcaps by remember { mutableStateOf(true) }
    var blocksPath by remember { mutableStateOf(true) }
    var selectedColorHex by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = nameDraft,
            onValueChange = { nameDraft = it },
            label = { Text("Zone Type Name") },
            placeholder = { Text("e.g. Bulk Lumber Rack / Garden Gate") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_zonetype_name_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExposedDropdownMenuBox(
                expanded = kindMenuExpanded,
                onExpandedChange = { kindMenuExpanded = !kindMenuExpanded },
                modifier = Modifier.weight(1.1f),
            ) {
                OutlinedTextField(
                    value = baseKind.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Base Behavior") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kindMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = kindMenuExpanded,
                    onDismissRequest = { kindMenuExpanded = false },
                ) {
                    ZoneKind.entries.forEach { k ->
                        DropdownMenuItem(
                            text = { Text(k.displayName) },
                            onClick = {
                                baseKind = k
                                showEndcaps = k == ZoneKind.RACK
                                kindMenuExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = labelDraft,
                onValueChange = { labelDraft = it },
                label = { Text("Default Map Label") },
                placeholder = { Text(baseKind.defaultLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = defaultW,
                onValueChange = { defaultW = it.filter { c -> c.isDigit() }.take(2) },
                label = { Text("Def W") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.7f),
            )
            OutlinedTextField(
                value = defaultH,
                onValueChange = { defaultH = it.filter { c -> c.isDigit() }.take(2) },
                label = { Text("Def H") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.7f),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Endcaps", style = MaterialTheme.typography.labelSmall)
                Switch(checked = showEndcaps, onCheckedChange = { showEndcaps = it })
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Blocks", style = MaterialTheme.typography.labelSmall)
                Switch(checked = blocksPath, onCheckedChange = { blocksPath = it })
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FLOORPLAN_COLOR_SWATCHES.forEach { (title, hex) ->
                val isChosen = selectedColorHex == hex
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(if (isChosen) 2.5.dp else 1.dp, if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { selectedColorHex = hex },
                    color = hex?.let { Color(android.graphics.Color.parseColor(it)) }
                        ?: MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    if (hex == null) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = {
                val cleanName = nameDraft.trim()
                if (cleanName.isNotEmpty()) {
                    val item = FloorZoneTypeDefinition(
                        id = "zt_${UUID.randomUUID().toString().take(6)}",
                        name = cleanName,
                        baseKind = baseKind,
                        defaultLabel = labelDraft.trim().ifEmpty { cleanName.take(10).uppercase() },
                        defaultWidth = (defaultW.toIntOrNull() ?: 2).coerceIn(1, 20),
                        defaultHeight = (defaultH.toIntOrNull() ?: 4).coerceIn(1, 20),
                        showEndcaps = showEndcaps,
                        blocksPath = blocksPath,
                        customColorHex = selectedColorHex,
                    )
                    onChange(zoneTypes + item)
                    nameDraft = ""
                    labelDraft = ""
                }
            },
            enabled = nameDraft.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_custom_zonetype_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Custom Zone Type")
        }

        HorizontalDivider()

        if (zoneTypes.isEmpty()) {
            Text(
                text = "Using standard structural primitives (Rack, Wall, Cooler, etc.). Add custom zone presets above anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            zoneTypes.forEach { zt ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (zt.customColorHex != null) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(zt.customColorHex))),
                                )
                            }
                            Column {
                                Text(
                                    text = "${zt.name} (${zt.defaultWidth}×${zt.defaultHeight})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = "${zt.baseKind.displayName} • ${if (zt.blocksPath) "Blocks path" else "Walkable"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onChange(zoneTypes.filterNot { it.id == zt.id }) },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete zone type", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
