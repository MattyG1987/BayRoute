package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.WarehouseXmlBundle
import com.example.ui.theme.MonoCodeStyle

enum class XmlExportScope(val label: String, val includeFloorplan: Boolean, val includeCatalog: Boolean) {
    BOTH("Floorplan + Catalog", true, true),
    FLOORPLAN_ONLY("Floorplan Only", true, false),
    CATALOG_ONLY("Catalog Only", false, true),
}

@Composable
fun XmlExportScopeDialog(
    mapName: String,
    storeCode: String,
    onDismiss: () -> Unit,
    onConfirmScope: (XmlExportScope) -> Unit,
) {
    var selectedScope by remember { mutableStateOf(XmlExportScope.BOTH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 480.dp),
        icon = { Icon(Icons.Rounded.Code, contentDescription = null) },
        title = { Text("Export XML Data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Export $mapName ($storeCode) to an editable XML file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                XmlExportScope.entries.forEach { scope ->
                    val chosen = selectedScope == scope
                    FilterChip(
                        selected = chosen,
                        onClick = { selectedScope = scope },
                        label = { Text(scope.label) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_scope_${scope.name}"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmScope(selectedScope) },
                modifier = Modifier.testTag("confirm_export_xml_button"),
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save .XML File")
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
fun XmlImportPreviewDialog(
    bundle: WarehouseXmlBundle,
    activeMapName: String,
    onDismiss: () -> Unit,
    onConfirmImport: (
        createNewMap: Boolean,
        mapName: String,
        storeCode: String,
        applyFloorplan: Boolean,
        applyCatalog: Boolean,
    ) -> Unit,
) {
    var createNewMap by remember { mutableStateOf(bundle.hasFloorplan) }
    var nameDraft by remember(bundle.mapName) {
        mutableStateOf(bundle.mapName?.takeIf { it.isNotBlank() } ?: "Imported Warehouse")
    }
    var codeDraft by remember(bundle.storeCode) {
        mutableStateOf(bundle.storeCode?.takeIf { it.isNotBlank() } ?: "XML-IMP")
    }
    var applyFloorplan by remember(bundle.hasFloorplan) { mutableStateOf(bundle.hasFloorplan) }
    var applyCatalog by remember(bundle.hasCatalog) { mutableStateOf(bundle.hasCatalog) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 520.dp),
        icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
        title = { Text("Import Warehouse XML") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "DETECTED XML CONTENTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (bundle.hasFloorplan && bundle.layout != null) {
                            Text(
                                text = "Floorplan: ${bundle.layout.gridWidth}×${bundle.layout.gridHeight} • ${bundle.layout.zones.size} elements • ${bundle.layout.startLocations.size} start locations • ${bundle.layout.departments.size} depts",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            Text(
                                text = "Floorplan: Not included in XML",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (bundle.hasCatalog) {
                                "Catalog: ${bundle.items.size} SKUs with aisle, shelf & grid positions"
                            } else {
                                "Catalog: Not included in XML"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Text(
                    text = "IMPORT TARGET",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = createNewMap,
                        onClick = { createNewMap = true },
                        label = { Text("New Map") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("xml_import_target_new"),
                    )
                    FilterChip(
                        selected = !createNewMap,
                        onClick = { createNewMap = false },
                        label = { Text("Update Active") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("xml_import_target_active"),
                    )
                }

                if (createNewMap) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("New Warehouse Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = codeDraft,
                        onValueChange = { codeDraft = it.uppercase() },
                        label = { Text("Store Code") },
                        singleLine = true,
                        textStyle = MonoCodeStyle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = "Will update \"$activeMapName\" with the selected XML sections below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider()

                if (bundle.hasFloorplan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Import Floorplan, Depts & Start Locations", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = applyFloorplan, onCheckedChange = { applyFloorplan = it })
                    }
                }
                if (bundle.hasCatalog) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Import ${bundle.items.size} Catalog Items", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = applyCatalog, onCheckedChange = { applyCatalog = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(
                        createNewMap,
                        nameDraft.trim().ifEmpty { "Imported Warehouse" },
                        codeDraft.trim().ifEmpty { "XML-IMP" },
                        applyFloorplan,
                        applyCatalog,
                    )
                },
                enabled = applyFloorplan || applyCatalog,
                modifier = Modifier.testTag("confirm_import_xml_button"),
            ) {
                Text("Import XML")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
