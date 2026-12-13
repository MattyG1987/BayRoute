package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseXmlBundle
import com.example.data.local.WarehouseMapEntity
import com.example.routing.FloorplanSizePreset
import com.example.routing.WarehouseFloorplan
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.ReturnEmeraldBgLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarehouseManagerSheet(
    maps: List<WarehouseMapEntity>,
    activeMapId: Long,
    itemCounts: Map<Long, Int>,
    isDebugSeedAvailable: Boolean,
    onDismiss: () -> Unit,
    onSelectMap: (Long) -> Unit,
    onEditMapLayout: (Long) -> Unit,
    onCreateMap: (
        name: String,
        storeCode: String,
        gridWidth: Int,
        gridHeight: Int,
        catalogSeedOption: CatalogSeedOption,
        openEditorAfter: Boolean,
    ) -> Unit,
    onRenameMap: (mapId: Long, name: String, storeCode: String) -> Unit,
    onDuplicateMap: (WarehouseMapEntity) -> Unit,
    onDeleteMap: (Long) -> Unit,
    onExportXmlToUri: (mapId: Long, Uri, XmlExportScope) -> Unit = { _, _, _ -> },
    onParseXmlFromUri: (Uri, (WarehouseXmlBundle?, String?) -> Unit) -> Unit = { _, cb -> cb(null, null) },
    onApplyImportedXml: (
        bundle: WarehouseXmlBundle,
        createNewMap: Boolean,
        targetMapId: Long?,
        mapName: String,
        storeCode: String,
        applyFloorplan: Boolean,
        applyCatalog: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onOpenBluetoothSync: (WarehouseMapEntity) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingMap by remember { mutableStateOf<WarehouseMapEntity?>(null) }
    var deletingMap by remember { mutableStateOf<WarehouseMapEntity?>(null) }

    var exportingMap by remember { mutableStateOf<WarehouseMapEntity?>(null) }
    var pendingExportMapId by remember { mutableStateOf<Long?>(null) }
    var pendingExportScope by remember { mutableStateOf(XmlExportScope.BOTH) }
    var pendingImportBundle by remember { mutableStateOf<WarehouseXmlBundle?>(null) }

    val exportXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/xml"),
    ) { uri ->
        val mapId = pendingExportMapId
        if (uri != null && mapId != null) {
            onExportXmlToUri(mapId, uri, pendingExportScope)
        }
    }

    val importXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onParseXmlFromUri(uri) { bundle, _ ->
                if (bundle != null) {
                    pendingImportBundle = bundle
                }
            }
        }
    }

    val activeMapName = maps.firstOrNull { it.id == activeMapId }?.name ?: "Active Warehouse"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 600.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Warehouse Maps & Catalogs",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Each warehouse keeps its own floor layout, custom map data, catalog & cart queue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("create_warehouse_map_button"),
                ) {
                    Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Floor Map", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        importXmlLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_xml_map_button"),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import XML", maxLines = 1)
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = maps, key = { it.id }) { map ->
                    val isActive = map.id == activeMapId
                    val skuCount = itemCounts[map.id] ?: 0
                    Card(
                        onClick = {
                            if (!isActive) onSelectMap(map.id)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warehouse_map_card_${map.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ),
                        border = BorderStroke(
                            width = if (isActive) 1.6.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = map.storeCode,
                                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        if (isActive) {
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
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = "ACTIVE",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = map.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            append("$skuCount catalog SKUs • ${map.gridWidth}×${map.gridHeight} floor grid")
                                            if (map.lastBluetoothSyncAt != null) {
                                                append(" • Bluetooth Synced")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (map.lastBluetoothSyncAt != null) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        onSelectMap(map.id)
                                        onEditMapLayout(map.id)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_map_button_${map.id}"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Floorplan", maxLines = 1)
                                }

                                if (!isActive) {
                                    OutlinedButton(
                                        onClick = {
                                            onSelectMap(map.id)
                                            onDismiss()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use", maxLines = 1)
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        onOpenBluetoothSync(map)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("bluetooth_sync_map_button_${map.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = "Bluetooth Catalog Sync",
                                        tint = if (map.lastBluetoothSyncAt != null) ReturnEmerald else MaterialTheme.colorScheme.primary,
                                    )
                                }

                                IconButton(
                                    onClick = { exportingMap = map },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("export_xml_map_button_${map.id}"),
                                ) {
                                    Icon(Icons.Rounded.Code, contentDescription = "Export XML")
                                }

                                IconButton(
                                    onClick = { renamingMap = map },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename warehouse")
                                }

                                IconButton(
                                    onClick = { onDuplicateMap(map) },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate warehouse and catalog")
                                }

                                if (maps.size > 1) {
                                    IconButton(
                                        onClick = { deletingMap = map },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete warehouse map",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateWarehouseDialog(
            isDebugSeedAvailable = isDebugSeedAvailable,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, storeCode, gridW, gridH, catalogSeedOption, openEditorAfter ->
                onCreateMap(name, storeCode, gridW, gridH, catalogSeedOption, openEditorAfter)
                showCreateDialog = false
                if (openEditorAfter) {
                    onDismiss()
                }
            },
        )
    }

    renamingMap?.let { target ->
        RenameWarehouseDialog(
            initialName = target.name,
            initialCode = target.storeCode,
            onDismiss = { renamingMap = null },
            onConfirm = { newName, newCode ->
                onRenameMap(target.id, newName, newCode)
                renamingMap = null
            },
        )
    }

    deletingMap?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingMap = null },
            modifier = Modifier.widthIn(max = 460.dp),
            title = { Text("Delete ${target.name}?") },
            text = {
                Text(
                    "This removes the floor layout, ${itemCounts[target.id] ?: 0} saved catalog items, and any pending 6-wheel cart entries for ${target.storeCode}. This cannot be undone.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMap(target.id)
                        deletingMap = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Delete Map")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingMap = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    exportingMap?.let { target ->
        XmlExportScopeDialog(
            mapName = target.name,
            storeCode = target.storeCode,
            onDismiss = { exportingMap = null },
            onConfirmScope = { scope ->
                pendingExportMapId = target.id
                pendingExportScope = scope
                exportingMap = null
                val slug = target.storeCode.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
                val suffix = when (scope) {
                    XmlExportScope.BOTH -> "full"
                    XmlExportScope.FLOORPLAN_ONLY -> "floorplan"
                    XmlExportScope.CATALOG_ONLY -> "catalog"
                }
                exportXmlLauncher.launch("${slug}-${suffix}.xml")
            },
        )
    }

    pendingImportBundle?.let { bundle ->
        XmlImportPreviewDialog(
            bundle = bundle,
            activeMapName = activeMapName,
            onDismiss = { pendingImportBundle = null },
            onConfirmImport = { createNewMap, mapName, storeCode, applyFloorplan, applyCatalog ->
                onApplyImportedXml(
                    bundle,
                    createNewMap,
                    activeMapId,
                    mapName,
                    storeCode,
                    applyFloorplan,
                    applyCatalog,
                )
                pendingImportBundle = null
                onDismiss()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateWarehouseDialog(
    isDebugSeedAvailable: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        storeCode: String,
        gridWidth: Int,
        gridHeight: Int,
        catalogSeedOption: CatalogSeedOption,
        openEditorAfter: Boolean,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var storeCode by remember { mutableStateOf("") }
    var gridWidthDraft by remember { mutableStateOf("26") }
    var gridHeightDraft by remember { mutableStateOf("32") }
    var seedOption by remember { mutableStateOf(CatalogSeedOption.EMPTY) }
    var openEditorAfter by remember { mutableStateOf(true) }

    val availableSeedOptions = remember(isDebugSeedAvailable) {
        if (isDebugSeedAvailable) {
            CatalogSeedOption.entries
        } else {
            CatalogSeedOption.entries.filter { it != CatalogSeedOption.SAMPLE_CLUB }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 540.dp),
        icon = { Icon(Icons.Rounded.GridOn, contentDescription = null) },
        title = { Text("New Warehouse Floor Map") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Warehouse Name *") },
                    placeholder = { Text("e.g. Northgate Annex #212") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_map_name_input"),
                )
                OutlinedTextField(
                    value = storeCode,
                    onValueChange = { storeCode = it.uppercase() },
                    label = { Text("Store Code") },
                    placeholder = { Text("e.g. WH-212") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_map_code_input"),
                )

                Text(
                    text = "Floorplan Grid Dimensions (10–80)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FloorplanSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = gridWidthDraft == preset.gridWidth.toString() &&
                                gridHeightDraft == preset.gridHeight.toString(),
                            onClick = {
                                gridWidthDraft = preset.gridWidth.toString()
                                gridHeightDraft = preset.gridHeight.toString()
                            },
                            label = { Text(preset.title) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gridWidthDraft,
                        onValueChange = { raw -> gridWidthDraft = raw.filter { it.isDigit() }.take(2) },
                        label = { Text("Width") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = gridHeightDraft,
                        onValueChange = { raw -> gridHeightDraft = raw.filter { it.isDigit() }.take(2) },
                        label = { Text("Height") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = "Catalog & Map Data Starting Point",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableSeedOptions.forEach { option ->
                        FilterChip(
                            selected = seedOption == option,
                            onClick = { seedOption = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                Text(
                    text = seedOption.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Open Floor Map Editor after creating",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = openEditorAfter,
                        onCheckedChange = { openEditorAfter = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifEmpty { "Warehouse #2" }
                    val cleanCode = storeCode.trim().ifEmpty { "WH-NEW" }
                    val w = (gridWidthDraft.toIntOrNull() ?: WarehouseFloorplan.GRID_WIDTH)
                        .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
                    val h = (gridHeightDraft.toIntOrNull() ?: WarehouseFloorplan.GRID_HEIGHT)
                        .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
                    onCreate(cleanName, cleanCode, w, h, seedOption, openEditorAfter)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_map_button"),
            ) {
                Text("Create Map")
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
private fun RenameWarehouseDialog(
    initialName: String,
    initialCode: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, storeCode: String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var code by remember(initialCode) { mutableStateOf(initialCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 460.dp),
        title = { Text("Edit Warehouse Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Warehouse Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Store Code") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), code.trim()) },
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
