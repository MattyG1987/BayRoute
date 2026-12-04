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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowLeft
import androidx.compose.material.icons.rounded.ArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.GridPoint
import com.example.routing.AisleLabelAnchor
import com.example.routing.FloorplanTemplate
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import com.example.ui.theme.MonoCodeStyle
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

@Composable
fun MapEditorScreen(
    warehouseMap: WarehouseMapEntity?,
    initialLayout: WarehouseFloorLayout,
    catalogItems: List<WarehouseItemEntity>,
    onBack: () -> Unit,
    onSaveLayout: (mapId: Long, WarehouseFloorLayout) -> Unit,
    onPinItemOnMap: (mapId: Long, upc: String, gridX: Int, gridY: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftLayout by remember(warehouseMap?.id, initialLayout) { mutableStateOf(initialLayout) }
    val undoStack = remember(warehouseMap?.id) { mutableStateListOf<WarehouseFloorLayout>() }

    var activeTool by remember { mutableStateOf(EditorTool.SELECT) }
    var drawZoneKind by remember { mutableStateOf(ZoneKind.RACK) }
    var selectedZoneId by remember { mutableStateOf<String?>(null) }
    var selectedAisleIndex by remember { mutableStateOf<Int?>(null) }
    var selectedPinItemUpc by remember(catalogItems) {
        mutableStateOf(catalogItems.firstOrNull()?.upc)
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showGridConfigDialog by remember { mutableStateOf(false) }

    fun pushLayoutChange(nextLayout: WarehouseFloorLayout) {
        undoStack.add(draftLayout)
        if (undoStack.size > 25) undoStack.removeAt(0)
        draftLayout = nextLayout
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            draftLayout = undoStack.removeAt(undoStack.lastIndex)
            if (draftLayout.zones.none { it.id == selectedZoneId }) selectedZoneId = null
            if ((selectedAisleIndex ?: -1) >= draftLayout.aisleAnchors.size) selectedAisleIndex = null
        }
    }

    fun handleTapCell(cell: GridPoint) {
        when (activeTool) {
            EditorTool.SELECT -> {
                val hitZone = draftLayout.zones.lastOrNull { z ->
                    cell.x in z.xStart..z.xEnd && cell.y in z.yStart..z.yEnd
                }
                selectedZoneId = hitZone?.id
                selectedAisleIndex = null
            }

            EditorTool.ADD_ZONE -> {
                val (defaultW, defaultH) = defaultSizeForZone(drawZoneKind)
                val xs = cell.x.coerceIn(1, (draftLayout.gridWidth - 2).coerceAtLeast(1))
                val ys = cell.y.coerceIn(1, (draftLayout.gridHeight - 2).coerceAtLeast(1))
                val xe = (xs + defaultW - 1).coerceAtMost(draftLayout.gridWidth - 2)
                val ye = (ys + defaultH - 1).coerceAtMost(draftLayout.gridHeight - 2)
                val newZone = WarehouseZoneBlock(
                    id = "z_${UUID.randomUUID().toString().take(8)}",
                    label = drawZoneKind.defaultLabel,
                    subLabel = drawZoneKind.defaultSubLabel,
                    xStart = xs,
                    yStart = ys,
                    xEnd = xe,
                    yEnd = ye,
                    kind = drawZoneKind,
                )
                pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + newZone))
                selectedZoneId = newZone.id
                selectedAisleIndex = null
            }

            EditorTool.ADD_AISLE -> {
                val nextNum = draftLayout.aisleAnchors.size + 1
                val newAnchor = AisleLabelAnchor(
                    code = "A$nextNum",
                    title = "Aisle $nextNum",
                    x = cell.x.toFloat(),
                    y = cell.y.toFloat(),
                )
                val updated = draftLayout.copy(aisleAnchors = draftLayout.aisleAnchors + newAnchor)
                pushLayoutChange(updated)
                selectedAisleIndex = updated.aisleAnchors.lastIndex
                selectedZoneId = null
                activeTool = EditorTool.SELECT
            }

            EditorTool.PIN_ITEM -> {
                val mapId = warehouseMap?.id ?: return
                val upc = selectedPinItemUpc ?: return
                val walkable = WarehouseFloorplan.nearestWalkable(draftLayout, cell)
                onPinItemOnMap(mapId, upc, walkable.x, walkable.y)
            }
        }
    }

    fun handleDragDrawZone(start: GridPoint, end: GridPoint) {
        val xs = min(start.x, end.x).coerceIn(1, draftLayout.gridWidth - 2)
        val xe = max(start.x, end.x).coerceIn(xs, draftLayout.gridWidth - 2)
        val ys = min(start.y, end.y).coerceIn(1, draftLayout.gridHeight - 2)
        val ye = max(start.y, end.y).coerceIn(ys, draftLayout.gridHeight - 2)
        val newZone = WarehouseZoneBlock(
            id = "z_${UUID.randomUUID().toString().take(8)}",
            label = drawZoneKind.defaultLabel,
            subLabel = drawZoneKind.defaultSubLabel,
            xStart = xs,
            yStart = ys,
            xEnd = xe,
            yEnd = ye,
            kind = drawZoneKind,
        )
        pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + newZone))
        selectedZoneId = newZone.id
        selectedAisleIndex = null
    }

    val selectedZone = draftLayout.zones.firstOrNull { it.id == selectedZoneId }
    val selectedAisle = selectedAisleIndex?.let { draftLayout.aisleAnchors.getOrNull(it) }
    val selectedItem = catalogItems.firstOrNull { it.upc == selectedPinItemUpc }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Editor Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                            .testTag("editor_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Floor Map Editor",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${warehouseMap?.name ?: "Warehouse"} • ${draftLayout.gridWidth}×${draftLayout.gridHeight}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { undo() },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("editor_undo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { showGridConfigDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("editor_grid_settings_button"),
                    ) {
                        Icon(Icons.Rounded.GridOn, contentDescription = "Grid size & templates")
                    }
                    Button(
                        onClick = {
                            warehouseMap?.id?.let { id ->
                                onSaveLayout(id, draftLayout)
                            }
                            onBack()
                        },
                        modifier = Modifier.testTag("editor_save_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }

        // Main Editor Body (Side-by-Side Supporting Pane on Tablets >= 600dp, Stacked on Phones)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isTablet = maxWidth >= 600.dp
            val inspectorWidth = if (maxWidth >= 900.dp) 380.dp else 320.dp

            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds(),
                    ) {
                        MapEditorCanvas(
                            layout = draftLayout,
                            catalogItems = catalogItems,
                            activeTool = activeTool,
                            selectedZoneId = selectedZoneId,
                            selectedAisleIndex = selectedAisleIndex,
                            selectedItemUpc = selectedPinItemUpc,
                            drawZoneKind = drawZoneKind,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransform = { zoomDelta, panDelta, canvasSize ->
                                val newScale = (zoomScale * zoomDelta).coerceIn(1f, 3.6f)
                                val maxOffX = ((newScale - 1f) * canvasSize.width) / 2f + 80f
                                val maxOffY = ((newScale - 1f) * canvasSize.height) / 2f + 80f
                                zoomScale = newScale
                                panOffset = if (newScale <= 1.02f) {
                                    Offset.Zero
                                } else {
                                    Offset(
                                        x = (panOffset.x + panDelta.x).coerceIn(-maxOffX, maxOffX),
                                        y = (panOffset.y + panDelta.y).coerceIn(-maxOffY, maxOffY),
                                    )
                                }
                            },
                            onTapCell = ::handleTapCell,
                            onTapAisleIndex = { idx ->
                                selectedAisleIndex = idx
                                selectedZoneId = null
                            },
                            onDragDrawZone = ::handleDragDrawZone,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("map_editor_canvas"),
                        )

                        EditorZoomControls(
                            onZoomIn = { zoomScale = (zoomScale * 1.25f).coerceAtMost(3.6f) },
                            onReset = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(inspectorWidth)
                            .fillMaxHeight()
                            .testTag("editor_tablet_inspector"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            EditorToolSelector(
                                activeTool = activeTool,
                                onSelectTool = { activeTool = it },
                            )
                            HorizontalDivider()
                            EditorToolInspectorContent(
                                activeTool = activeTool,
                                layout = draftLayout,
                                drawZoneKind = drawZoneKind,
                                selectedZone = selectedZone,
                                selectedAisle = selectedAisle,
                                selectedAisleIndex = selectedAisleIndex,
                                catalogItems = catalogItems,
                                selectedItem = selectedItem,
                                onSelectDrawZoneKind = { drawZoneKind = it },
                                onUpdateZone = { updatedZone ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            zones = draftLayout.zones.map {
                                                if (it.id == updatedZone.id) updatedZone else it
                                            },
                                        ),
                                    )
                                },
                                onDeleteZone = { zoneId ->
                                    pushLayoutChange(
                                        draftLayout.copy(zones = draftLayout.zones.filterNot { it.id == zoneId }),
                                    )
                                    selectedZoneId = null
                                },
                                onUpdateAisle = { index, updatedAnchor ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            aisleAnchors = draftLayout.aisleAnchors.mapIndexed { idx, a ->
                                                if (idx == index) updatedAnchor else a
                                            },
                                        ),
                                    )
                                },
                                onDeleteAisle = { index ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            aisleAnchors = draftLayout.aisleAnchors.filterIndexed { idx, _ -> idx != index },
                                        ),
                                    )
                                    selectedAisleIndex = null
                                },
                                onSelectPinItem = { selectedPinItemUpc = it },
                            )
                        }
                    }
                }
            } else {
                // Compact Phone Layout: Tool Bar + Canvas + Collapsible Bottom Inspector
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditorTool.entries.forEach { tool ->
                                FilterChip(
                                    selected = activeTool == tool,
                                    onClick = { activeTool = tool },
                                    label = { Text(tool.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = toolIcon(tool),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("editor_tool_${tool.name}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds(),
                    ) {
                        MapEditorCanvas(
                            layout = draftLayout,
                            catalogItems = catalogItems,
                            activeTool = activeTool,
                            selectedZoneId = selectedZoneId,
                            selectedAisleIndex = selectedAisleIndex,
                            selectedItemUpc = selectedPinItemUpc,
                            drawZoneKind = drawZoneKind,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransform = { zoomDelta, panDelta, canvasSize ->
                                val newScale = (zoomScale * zoomDelta).coerceIn(1f, 3.6f)
                                val maxOffX = ((newScale - 1f) * canvasSize.width) / 2f + 80f
                                val maxOffY = ((newScale - 1f) * canvasSize.height) / 2f + 80f
                                zoomScale = newScale
                                panOffset = if (newScale <= 1.02f) {
                                    Offset.Zero
                                } else {
                                    Offset(
                                        x = (panOffset.x + panDelta.x).coerceIn(-maxOffX, maxOffX),
                                        y = (panOffset.y + panDelta.y).coerceIn(-maxOffY, maxOffY),
                                    )
                                }
                            },
                            onTapCell = ::handleTapCell,
                            onTapAisleIndex = { idx ->
                                selectedAisleIndex = idx
                                selectedZoneId = null
                            },
                            onDragDrawZone = ::handleDragDrawZone,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("map_editor_canvas"),
                        )

                        EditorZoomControls(
                            onZoomIn = { zoomScale = (zoomScale * 1.25f).coerceAtMost(3.6f) },
                            onReset = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditorToolInspectorContent(
                                activeTool = activeTool,
                                layout = draftLayout,
                                drawZoneKind = drawZoneKind,
                                selectedZone = selectedZone,
                                selectedAisle = selectedAisle,
                                selectedAisleIndex = selectedAisleIndex,
                                catalogItems = catalogItems,
                                selectedItem = selectedItem,
                                onSelectDrawZoneKind = { drawZoneKind = it },
                                onUpdateZone = { updatedZone ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            zones = draftLayout.zones.map {
                                                if (it.id == updatedZone.id) updatedZone else it
                                            },
                                        ),
                                    )
                                },
                                onDeleteZone = { zoneId ->
                                    pushLayoutChange(
                                        draftLayout.copy(zones = draftLayout.zones.filterNot { it.id == zoneId }),
                                    )
                                    selectedZoneId = null
                                },
                                onUpdateAisle = { index, updatedAnchor ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            aisleAnchors = draftLayout.aisleAnchors.mapIndexed { idx, a ->
                                                if (idx == index) updatedAnchor else a
                                            },
                                        ),
                                    )
                                },
                                onDeleteAisle = { index ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            aisleAnchors = draftLayout.aisleAnchors.filterIndexed { idx, _ -> idx != index },
                                        ),
                                    )
                                    selectedAisleIndex = null
                                },
                                onSelectPinItem = { selectedPinItemUpc = it },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGridConfigDialog) {
        GridAndTemplateDialog(
            currentWidth = draftLayout.gridWidth,
            currentHeight = draftLayout.gridHeight,
            onDismiss = { showGridConfigDialog = false },
            onApplyGridSize = { w, h ->
                pushLayoutChange(WarehouseFloorplan.resizeLayout(draftLayout, w, h))
                showGridConfigDialog = false
            },
            onApplyTemplate = { template ->
                pushLayoutChange(WarehouseFloorplan.createLayoutFromTemplate(template))
                selectedZoneId = null
                selectedAisleIndex = null
                showGridConfigDialog = false
            },
        )
    }
}

@Composable
private fun EditorZoomControls(
    onZoomIn: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilledTonalIconButton(
            onClick = onZoomIn,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
        }
        FilledTonalIconButton(
            onClick = onReset,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset zoom")
        }
    }
}

@Composable
private fun EditorToolSelector(
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "EDITOR TOOLS",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EditorTool.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { tool ->
                        FilterChip(
                            selected = activeTool == tool,
                            onClick = { onSelectTool(tool) },
                            label = { Text(tool.label, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    imageVector = toolIcon(tool),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_tool_${tool.name}"),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorToolInspectorContent(
    activeTool: EditorTool,
    layout: WarehouseFloorLayout,
    drawZoneKind: ZoneKind,
    selectedZone: WarehouseZoneBlock?,
    selectedAisle: AisleLabelAnchor?,
    selectedAisleIndex: Int?,
    catalogItems: List<WarehouseItemEntity>,
    selectedItem: WarehouseItemEntity?,
    onSelectDrawZoneKind: (ZoneKind) -> Unit,
    onUpdateZone: (WarehouseZoneBlock) -> Unit,
    onDeleteZone: (String) -> Unit,
    onUpdateAisle: (Int, AisleLabelAnchor) -> Unit,
    onDeleteAisle: (Int) -> Unit,
    onSelectPinItem: (String) -> Unit,
) {
    when (activeTool) {
        EditorTool.ADD_ZONE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "DRAW ZONE TYPE (TAP OR DRAG ON GRID)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ZoneKind.entries.forEach { kind ->
                        FilterChip(
                            selected = drawZoneKind == kind,
                            onClick = { onSelectDrawZoneKind(kind) },
                            label = { Text(kind.displayName) },
                            modifier = Modifier.testTag("zone_palette_${kind.name}"),
                        )
                    }
                }
                Text(
                    text = "Drag a rectangle on the floor grid to place a ${drawZoneKind.displayName}, or switch to Select / Edit to nudge & rename blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        EditorTool.ADD_AISLE -> {
            Text(
                text = "Tap any walkable corridor cell on the map to drop a numbered aisle label (e.g. A1, A2).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        EditorTool.PIN_ITEM -> {
            var itemMenuExpanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TAP GRID CELL TO PIN ITEM LOCATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (catalogItems.isEmpty()) {
                    Text(
                        text = "This warehouse catalog has no items yet. Add items in Catalog or Scan first, then pin them anywhere on this map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = itemMenuExpanded,
                        onExpandedChange = { itemMenuExpanded = !itemMenuExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedItem?.let { "${it.aisle}: ${it.name}" } ?: "Select Catalog Item",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Active Item Pin") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = itemMenuExpanded,
                            onDismissRequest = { itemMenuExpanded = false },
                        ) {
                            catalogItems.take(40).forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.aisle} • ${item.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        onSelectPinItem(item.upc)
                                        itemMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    selectedItem?.let { item ->
                        Text(
                            text = "Pinned at Grid (${item.gridX}, ${item.gridY}) • ${item.shelfNumber}. Tap anywhere on the map to relocate this item.",
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        EditorTool.SELECT -> {
            when {
                selectedZone != null -> {
                    ZoneInspectorCard(
                        zone = selectedZone,
                        gridWidth = layout.gridWidth,
                        gridHeight = layout.gridHeight,
                        onUpdate = onUpdateZone,
                        onDelete = { onDeleteZone(selectedZone.id) },
                    )
                }

                selectedAisle != null && selectedAisleIndex != null -> {
                    AisleInspectorCard(
                        aisle = selectedAisle,
                        gridWidth = layout.gridWidth,
                        gridHeight = layout.gridHeight,
                        onUpdate = { onUpdateAisle(selectedAisleIndex, it) },
                        onDelete = { onDeleteAisle(selectedAisleIndex) },
                    )
                }

                else -> {
                    Text(
                        text = "Tap any rack, cooler, checkout zone, or aisle code on the floorplan to move, resize, rename, or delete it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneInspectorCard(
    zone: WarehouseZoneBlock,
    gridWidth: Int,
    gridHeight: Int,
    onUpdate: (WarehouseZoneBlock) -> Unit,
    onDelete: () -> Unit,
) {
    val widthCells = zone.xEnd - zone.xStart + 1
    val heightCells = zone.yEnd - zone.yStart + 1
    var labelDraft by remember(zone.id, zone.label) { mutableStateOf(zone.label) }
    var subLabelDraft by remember(zone.id, zone.subLabel) { mutableStateOf(zone.subLabel) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${zone.kind.displayName} (${widthCells}×${heightCells})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("editor_delete_zone_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete zone",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = {
                        labelDraft = it
                        onUpdate(zone.copy(label = it))
                    },
                    label = { Text("Zone Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = subLabelDraft,
                    onValueChange = {
                        subLabelDraft = it
                        onUpdate(zone.copy(subLabel = it))
                    },
                    label = { Text("Bay / Info") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Nudge Position & Resize Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.xStart > 1) onUpdate(zone.copy(xStart = zone.xStart - 1, xEnd = zone.xEnd - 1))
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowLeft, contentDescription = "Move left")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.yStart > 1) onUpdate(zone.copy(yStart = zone.yStart - 1, yEnd = zone.yEnd - 1))
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.yEnd < gridHeight - 2) onUpdate(zone.copy(yStart = zone.yStart + 1, yEnd = zone.yEnd + 1))
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.xEnd < gridWidth - 2) onUpdate(zone.copy(xStart = zone.xStart + 1, xEnd = zone.xEnd + 1))
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowRight, contentDescription = "Move right")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = { if (zone.xEnd > zone.xStart) onUpdate(zone.copy(xEnd = zone.xEnd - 1)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("W-") }
                    OutlinedButton(
                        onClick = { if (zone.xEnd < gridWidth - 2) onUpdate(zone.copy(xEnd = zone.xEnd + 1)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("W+") }
                    OutlinedButton(
                        onClick = { if (zone.yEnd > zone.yStart) onUpdate(zone.copy(yEnd = zone.yEnd - 1)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("H-") }
                    OutlinedButton(
                        onClick = { if (zone.yEnd < gridHeight - 2) onUpdate(zone.copy(yEnd = zone.yEnd + 1)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("H+") }
                }
            }
        }
    }
}

@Composable
private fun AisleInspectorCard(
    aisle: AisleLabelAnchor,
    gridWidth: Int,
    gridHeight: Int,
    onUpdate: (AisleLabelAnchor) -> Unit,
    onDelete: () -> Unit,
) {
    var codeDraft by remember(aisle) { mutableStateOf(aisle.code) }
    var titleDraft by remember(aisle) { mutableStateOf(aisle.title) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AISLE LABEL • ${aisle.code}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete aisle label", tint = MaterialTheme.colorScheme.error)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = codeDraft,
                    onValueChange = {
                        codeDraft = it
                        onUpdate(aisle.copy(code = it))
                    },
                    label = { Text("Code (e.g. A1)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = {
                        titleDraft = it
                        onUpdate(aisle.copy(title = it))
                    },
                    label = { Text("Department") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = { onUpdate(aisle.copy(x = (aisle.x - 0.5f).coerceAtLeast(1f))) },
                ) { Text("←") }
                FilledTonalButton(
                    onClick = { onUpdate(aisle.copy(y = (aisle.y - 0.5f).coerceAtLeast(1f))) },
                ) { Text("↑") }
                FilledTonalButton(
                    onClick = { onUpdate(aisle.copy(y = (aisle.y + 0.5f).coerceAtMost((gridHeight - 2).toFloat()))) },
                ) { Text("↓") }
                FilledTonalButton(
                    onClick = { onUpdate(aisle.copy(x = (aisle.x + 0.5f).coerceAtMost((gridWidth - 2).toFloat()))) },
                ) { Text("→") }
            }
        }
    }
}

@Composable
private fun GridAndTemplateDialog(
    currentWidth: Int,
    currentHeight: Int,
    onDismiss: () -> Unit,
    onApplyGridSize: (Int, Int) -> Unit,
    onApplyTemplate: (FloorplanTemplate) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 520.dp),
        title = { Text("Grid Size & Layout Templates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "RESIZE FLOOR GRID (CURRENT: ${currentWidth}×${currentHeight})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(20 to 24, 26 to 32, 32 to 38).forEach { (w, h) ->
                        FilterChip(
                            selected = currentWidth == w && currentHeight == h,
                            onClick = { onApplyGridSize(w, h) },
                            label = { Text("${w}×${h}") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = "RESET TO LAYOUT TEMPLATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FloorplanTemplate.entries.forEach { template ->
                    OutlinedButton(
                        onClick = { onApplyTemplate(template) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                        ) {
                            Text(template.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = template.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private fun defaultSizeForZone(kind: ZoneKind): Pair<Int, Int> = when (kind) {
    ZoneKind.RACK -> 2 to 6
    ZoneKind.COOLER -> 6 to 3
    ZoneKind.FREEZER -> 6 to 3
    ZoneKind.BAKERY_DELI -> 6 to 3
    ZoneKind.CHECKOUT -> 8 to 2
    ZoneKind.RETURNS_DESK -> 3 to 2
    ZoneKind.FRONT_FENCE -> 5 to 2
    ZoneKind.ACTION_ALLEY_PAD -> 1 to 1
    ZoneKind.WALL_BAY -> 2 to 5
}

private fun toolIcon(tool: EditorTool) = when (tool) {
    EditorTool.SELECT -> Icons.Rounded.TouchApp
    EditorTool.ADD_ZONE -> Icons.Rounded.AddBox
    EditorTool.ADD_AISLE -> Icons.Rounded.Label
    EditorTool.PIN_ITEM -> Icons.Rounded.PushPin
}
