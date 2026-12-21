package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ZoomIn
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WarehouseXmlBundle
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.routing.AisleLabelAnchor
import com.example.routing.FloorZoneTypeDefinition
import com.example.routing.FloorplanDetectionResult
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import com.example.ui.components.XmlExportScope
import com.example.ui.components.XmlExportScopeDialog
import com.example.ui.components.XmlImportPreviewDialog
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.rememberAdaptiveLayoutSpec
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
    onImportBackgroundImage: (mapId: Long, Uri, (String?) -> Unit) -> Unit,
    onAnalyzeBackgroundImage: (imagePath: String, gridW: Int, gridH: Int, sensitivity: Float, (FloorplanDetectionResult?) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    onExportXmlToUri: (mapId: Long, Uri, WarehouseFloorLayout, XmlExportScope) -> Unit = { _, _, _, _ -> },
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
) {
    var draftLayout by remember(warehouseMap?.id, initialLayout) { mutableStateOf(initialLayout) }
    val undoStack = remember(warehouseMap?.id) { mutableStateListOf<WarehouseFloorLayout>() }

    var activeTool by remember { mutableStateOf(EditorTool.SELECT) }
    var drawZoneKind by remember { mutableStateOf(ZoneKind.RACK) }
    var drawOrientation by remember { mutableStateOf(ElementOrientation.AUTO) }
    var activeCustomPreset by remember { mutableStateOf<FloorZoneTypeDefinition?>(null) }

    var selectedZoneId by remember { mutableStateOf<String?>(null) }
    var selectedAisleIndex by remember { mutableStateOf<Int?>(null) }
    var selectedStartId by remember { mutableStateOf<String?>(null) }
    var selectedPinItemUpc by remember(catalogItems) {
        mutableStateOf(catalogItems.firstOrNull()?.upc)
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showGridConfigDialog by remember { mutableStateOf(false) }
    var showMapDataDialog by remember { mutableStateOf(false) }
    var compactInspectorExpanded by remember { mutableStateOf(true) }
    var isAnalyzingImage by remember { mutableStateOf(false) }
    var lastDetectionSummary by remember { mutableStateOf<String?>(null) }
    val rootAdaptive = rememberAdaptiveLayoutSpec()

    var showExportScopeDialog by remember { mutableStateOf(false) }
    var pendingExportScope by remember { mutableStateOf(XmlExportScope.BOTH) }
    var pendingImportBundle by remember { mutableStateOf<WarehouseXmlBundle?>(null) }

    val exportXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/xml"),
    ) { uri ->
        val mapId = warehouseMap?.id
        if (uri != null && mapId != null) {
            onExportXmlToUri(mapId, uri, draftLayout, pendingExportScope)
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
            if (draftLayout.startLocations.none { it.id == selectedStartId }) selectedStartId = null
        }
    }

    fun buildPlacedZone(xs: Int, ys: Int, xe: Int, ye: Int): WarehouseZoneBlock {
        val preset = activeCustomPreset
        val baseKind = preset?.baseKind ?: drawZoneKind
        return WarehouseZoneBlock(
            id = "z_${UUID.randomUUID().toString().take(8)}",
            label = preset?.defaultLabel ?: baseKind.defaultLabel,
            subLabel = preset?.defaultSubLabel ?: baseKind.defaultSubLabel,
            xStart = xs,
            yStart = ys,
            xEnd = xe,
            yEnd = ye,
            kind = baseKind,
            orientation = drawOrientation,
            showEndcaps = preset?.showEndcaps ?: (baseKind == ZoneKind.RACK),
            blocksPath = preset?.blocksPath ?: true,
            customColorHex = preset?.customColorHex,
            customTypeName = preset?.name,
        )
    }

    fun handleTapCell(cell: GridPoint) {
        when (activeTool) {
            EditorTool.SELECT -> {
                val hitZone = draftLayout.zones.lastOrNull { z ->
                    cell.x in z.xStart..z.xEnd && cell.y in z.yStart..z.yEnd
                }
                selectedZoneId = hitZone?.id
                selectedAisleIndex = null
                selectedStartId = null
                if (hitZone != null) compactInspectorExpanded = true
            }

            EditorTool.ADD_ZONE -> {
                val preset = activeCustomPreset
                val rawW = preset?.defaultWidth ?: defaultSizeForZone(drawZoneKind, drawOrientation).first
                val rawH = preset?.defaultHeight ?: defaultSizeForZone(drawZoneKind, drawOrientation).second
                val (placedW, placedH) = when (drawOrientation) {
                    ElementOrientation.HORIZONTAL -> max(rawW, rawH) to min(rawW, rawH)
                    ElementOrientation.VERTICAL -> min(rawW, rawH) to max(rawW, rawH)
                    ElementOrientation.AUTO -> rawW to rawH
                }
                val xs = cell.x.coerceIn(1, (draftLayout.gridWidth - 2).coerceAtLeast(1))
                val ys = cell.y.coerceIn(1, (draftLayout.gridHeight - 2).coerceAtLeast(1))
                val xe = (xs + placedW - 1).coerceAtMost(draftLayout.gridWidth - 2)
                val ye = (ys + placedH - 1).coerceAtMost(draftLayout.gridHeight - 2)
                val newZone = buildPlacedZone(xs, ys, xe, ye)
                pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + newZone))
                selectedZoneId = newZone.id
                selectedAisleIndex = null
                selectedStartId = null
            }

            EditorTool.ADD_AISLE -> {
                val nextNum = draftLayout.aisleAnchors.size + 1
                val newAnchor = AisleLabelAnchor(
                    code = "A$nextNum",
                    title = "Aisle $nextNum",
                    x = cell.x.toFloat(),
                    y = cell.y.toFloat(),
                )
                val nextTags = if (draftLayout.standardAisleTags.any { it.equals("Aisle $nextNum", ignoreCase = true) }) {
                    draftLayout.standardAisleTags
                } else {
                    draftLayout.standardAisleTags + "Aisle $nextNum"
                }
                val updated = draftLayout.copy(
                    aisleAnchors = draftLayout.aisleAnchors + newAnchor,
                    standardAisleTags = nextTags,
                )
                pushLayoutChange(updated)
                selectedAisleIndex = updated.aisleAnchors.lastIndex
                selectedZoneId = null
                selectedStartId = null
                activeTool = EditorTool.SELECT
                compactInspectorExpanded = true
            }

            EditorTool.ADD_START -> {
                val hitZone = draftLayout.zones.lastOrNull { z ->
                    cell.x in z.xStart..z.xEnd && cell.y in z.yStart..z.yEnd
                }
                val walkable = if (hitZone != null) {
                    WarehouseFloorplan.zoneWalkablePoint(draftLayout, hitZone)
                } else {
                    WarehouseFloorplan.nearestWalkable(draftLayout, cell)
                }
                val label = if (hitZone != null) {
                    hitZone.label.ifBlank { hitZone.kind.displayName }
                } else {
                    "Start #${draftLayout.startLocations.size + 1}"
                }
                val newStart = FloorStartLocation(
                    id = "start_${UUID.randomUUID().toString().take(8)}",
                    label = label,
                    x = walkable.x,
                    y = walkable.y,
                    linkedZoneId = hitZone?.id,
                )
                val nextDefault = draftLayout.defaultStartLocationId ?: newStart.id
                pushLayoutChange(
                    draftLayout.copy(
                        startLocations = draftLayout.startLocations + newStart,
                        defaultStartLocationId = nextDefault,
                    ),
                )
                selectedStartId = newStart.id
                selectedZoneId = null
                selectedAisleIndex = null
                activeTool = EditorTool.SELECT
                compactInspectorExpanded = true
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
        val newZone = buildPlacedZone(xs, ys, xe, ye)
        pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + newZone))
        selectedZoneId = newZone.id
        selectedAisleIndex = null
        selectedStartId = null
    }

    val selectedZone = draftLayout.zones.firstOrNull { it.id == selectedZoneId }
    val selectedAisle = selectedAisleIndex?.let { draftLayout.aisleAnchors.getOrNull(it) }
    val selectedStart = draftLayout.startLocations.firstOrNull { it.id == selectedStartId }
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
                    .padding(
                        horizontal = if (rootAdaptive.isCompactHeight) 6.dp else 6.dp,
                        vertical = if (rootAdaptive.isCompactHeight) 2.dp else 6.dp,
                    ),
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
                            .size(44.dp)
                            .testTag("editor_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Floor Map Editor",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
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
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { undo() },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("editor_undo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { showMapDataDialog = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("editor_map_data_button"),
                    ) {
                        Icon(Icons.Rounded.Category, contentDescription = "Customize zones, aisles & departments")
                    }
                    IconButton(
                        onClick = { showGridConfigDialog = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("editor_grid_settings_button"),
                    ) {
                        Icon(Icons.Rounded.GridOn, contentDescription = "Grid size & background image")
                    }
                    Button(
                        onClick = {
                            warehouseMap?.id?.let { id ->
                                onSaveLayout(id, draftLayout)
                            }
                            onBack()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("editor_save_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            }
        }

        // Main Editor Body (Side-by-Side Supporting Pane in Landscape / Expanded Tablets, Stacked on Portrait Phones & Portrait Tablets)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val adaptive = rememberAdaptiveLayoutSpec(
                availableWidth = maxWidth,
                availableHeight = maxHeight,
            )
            val isSideBySide = adaptive.useSideBySidePanes
            val inspectorWidth = adaptive.inspectorPaneWidth

            if (isSideBySide) {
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
                            selectedStartId = selectedStartId,
                            selectedItemUpc = selectedPinItemUpc,
                            drawZoneKind = activeCustomPreset?.baseKind ?: drawZoneKind,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransform = { zoomDelta, panDelta, canvasSize ->
                                val newScale = (zoomScale * zoomDelta).coerceIn(1f, 6.0f)
                                val maxOffX = ((newScale - 1f) * canvasSize.width) / 2f + 120f
                                val maxOffY = ((newScale - 1f) * canvasSize.height) / 2f + 120f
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
                                selectedStartId = null
                            },
                            onTapStartId = { sId ->
                                selectedStartId = sId
                                selectedZoneId = null
                                selectedAisleIndex = null
                            },
                            onDragDrawZone = ::handleDragDrawZone,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("map_editor_canvas"),
                        )

                        EditorZoomControls(
                            onZoomIn = { zoomScale = (zoomScale * 1.25f).coerceAtMost(6.0f) },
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
                            .navigationBarsPadding()
                            .testTag("editor_tablet_inspector"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(if (adaptive.isCompactHeight) 10.dp else 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 8.dp else 12.dp),
                        ) {
                            EditorToolSelector(
                                activeTool = activeTool,
                                onSelectTool = { activeTool = it },
                            )
                            QuickEditorActionsRow(
                                onOpenMapData = { showMapDataDialog = true },
                                onOpenGridAndImage = { showGridConfigDialog = true },
                                onExportXml = { showExportScopeDialog = true },
                                onImportXml = {
                                    importXmlLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                                },
                            )
                            HorizontalDivider()
                            EditorToolInspectorContent(
                                activeTool = activeTool,
                                layout = draftLayout,
                                drawZoneKind = drawZoneKind,
                                drawOrientation = drawOrientation,
                                activeCustomPreset = activeCustomPreset,
                                selectedZone = selectedZone,
                                selectedAisle = selectedAisle,
                                selectedAisleIndex = selectedAisleIndex,
                                selectedStart = selectedStart,
                                catalogItems = catalogItems,
                                selectedItem = selectedItem,
                                onSelectDrawZoneKind = { kind ->
                                    drawZoneKind = kind
                                    activeCustomPreset = null
                                },
                                onSelectDrawOrientation = { drawOrientation = it },
                                onSelectCustomPreset = { preset ->
                                    activeCustomPreset = preset
                                    drawZoneKind = preset.baseKind
                                },
                                onUpdateZone = { updatedZone ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            zones = draftLayout.zones.map {
                                                if (it.id == updatedZone.id) updatedZone else it
                                            },
                                        ),
                                    )
                                },
                                onDuplicateZone = { source ->
                                    val dx = if (source.xEnd + 2 < draftLayout.gridWidth - 1) 1 else 0
                                    val dy = if (dx == 0 && source.yEnd + 2 < draftLayout.gridHeight - 1) 1 else 0
                                    val copyZone = source.copy(
                                        id = "z_${UUID.randomUUID().toString().take(8)}",
                                        xStart = (source.xStart + dx).coerceIn(1, draftLayout.gridWidth - 2),
                                        xEnd = (source.xEnd + dx).coerceIn(1, draftLayout.gridWidth - 2),
                                        yStart = (source.yStart + dy).coerceIn(1, draftLayout.gridHeight - 2),
                                        yEnd = (source.yEnd + dy).coerceIn(1, draftLayout.gridHeight - 2),
                                    )
                                    pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + copyZone))
                                    selectedZoneId = copyZone.id
                                },
                                onCreateStartFromZone = { zone ->
                                    val pt = WarehouseFloorplan.zoneWalkablePoint(draftLayout, zone)
                                    val startPin = FloorStartLocation(
                                        id = "start_${UUID.randomUUID().toString().take(8)}",
                                        label = zone.label.ifBlank { zone.kind.displayName },
                                        x = pt.x,
                                        y = pt.y,
                                        linkedZoneId = zone.id,
                                    )
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            startLocations = draftLayout.startLocations + startPin,
                                            defaultStartLocationId = draftLayout.defaultStartLocationId ?: startPin.id,
                                        ),
                                    )
                                    selectedStartId = startPin.id
                                    selectedZoneId = null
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
                                onUpdateStartLocation = { updatedStart ->
                                    pushLayoutChange(
                                        draftLayout.copy(
                                            startLocations = draftLayout.startLocations.map {
                                                if (it.id == updatedStart.id) updatedStart else it
                                            },
                                        ),
                                    )
                                },
                                onSetDefaultStartLocation = { startId ->
                                    pushLayoutChange(draftLayout.copy(defaultStartLocationId = startId))
                                },
                                onDeleteStartLocation = { startId ->
                                    val nextList = draftLayout.startLocations.filterNot { it.id == startId }
                                    val nextDef = if (draftLayout.defaultStartLocationId == startId) {
                                        nextList.firstOrNull()?.id
                                    } else {
                                        draftLayout.defaultStartLocationId
                                    }
                                    pushLayoutChange(
                                        draftLayout.copy(startLocations = nextList, defaultStartLocationId = nextDef),
                                    )
                                    selectedStartId = null
                                },
                                onSelectPinItem = { selectedPinItemUpc = it },
                            )
                        }
                    }
                }
            } else {
                // Compact Phone Layout: Tool Bar + Canvas + Scrollable/Collapsible Bottom Inspector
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
                                    onClick = {
                                        activeTool = tool
                                        compactInspectorExpanded = true
                                    },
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
                            selectedStartId = selectedStartId,
                            selectedItemUpc = selectedPinItemUpc,
                            drawZoneKind = activeCustomPreset?.baseKind ?: drawZoneKind,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransform = { zoomDelta, panDelta, canvasSize ->
                                val newScale = (zoomScale * zoomDelta).coerceIn(1f, 6.0f)
                                val maxOffX = ((newScale - 1f) * canvasSize.width) / 2f + 120f
                                val maxOffY = ((newScale - 1f) * canvasSize.height) / 2f + 120f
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
                                selectedStartId = null
                                compactInspectorExpanded = true
                            },
                            onTapStartId = { sId ->
                                selectedStartId = sId
                                selectedZoneId = null
                                selectedAisleIndex = null
                                compactInspectorExpanded = true
                            },
                            onDragDrawZone = ::handleDragDrawZone,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("map_editor_canvas"),
                        )

                        EditorZoomControls(
                            onZoomIn = { zoomScale = (zoomScale * 1.25f).coerceAtMost(6.0f) },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { compactInspectorExpanded = !compactInspectorExpanded }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val summaryText = when {
                                    selectedZone != null -> "Selected: ${selectedZone.label} (${selectedZone.widthCells}×${selectedZone.heightCells})"
                                    selectedAisle != null -> "Selected Aisle: ${selectedAisle.code}"
                                    selectedStart != null -> "Start Pin: ${selectedStart.label} (${selectedStart.x}, ${selectedStart.y})"
                                    else -> "${activeTool.label} • ${draftLayout.zones.size} zones • ${draftLayout.startLocations.size} starts"
                                }
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (compactInspectorExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = if (compactInspectorExpanded) "Collapse inspector" else "Expand inspector",
                                )
                            }

                            AnimatedVisibility(visible = compactInspectorExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = adaptive.compactInspectorMaxHeight)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QuickEditorActionsRow(
                                        onOpenMapData = { showMapDataDialog = true },
                                        onOpenGridAndImage = { showGridConfigDialog = true },
                                        onExportXml = { showExportScopeDialog = true },
                                        onImportXml = {
                                            importXmlLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                                        },
                                    )
                                    EditorToolInspectorContent(
                                        activeTool = activeTool,
                                        layout = draftLayout,
                                        drawZoneKind = drawZoneKind,
                                        drawOrientation = drawOrientation,
                                        activeCustomPreset = activeCustomPreset,
                                        selectedZone = selectedZone,
                                        selectedAisle = selectedAisle,
                                        selectedAisleIndex = selectedAisleIndex,
                                        selectedStart = selectedStart,
                                        catalogItems = catalogItems,
                                        selectedItem = selectedItem,
                                        onSelectDrawZoneKind = { kind ->
                                            drawZoneKind = kind
                                            activeCustomPreset = null
                                        },
                                        onSelectDrawOrientation = { drawOrientation = it },
                                        onSelectCustomPreset = { preset ->
                                            activeCustomPreset = preset
                                            drawZoneKind = preset.baseKind
                                        },
                                        onUpdateZone = { updatedZone ->
                                            pushLayoutChange(
                                                draftLayout.copy(
                                                    zones = draftLayout.zones.map {
                                                        if (it.id == updatedZone.id) updatedZone else it
                                                    },
                                                ),
                                            )
                                        },
                                        onDuplicateZone = { source ->
                                            val dx = if (source.xEnd + 2 < draftLayout.gridWidth - 1) 1 else 0
                                            val dy = if (dx == 0 && source.yEnd + 2 < draftLayout.gridHeight - 1) 1 else 0
                                            val copyZone = source.copy(
                                                id = "z_${UUID.randomUUID().toString().take(8)}",
                                                xStart = (source.xStart + dx).coerceIn(1, draftLayout.gridWidth - 2),
                                                xEnd = (source.xEnd + dx).coerceIn(1, draftLayout.gridWidth - 2),
                                                yStart = (source.yStart + dy).coerceIn(1, draftLayout.gridHeight - 2),
                                                yEnd = (source.yEnd + dy).coerceIn(1, draftLayout.gridHeight - 2),
                                            )
                                            pushLayoutChange(draftLayout.copy(zones = draftLayout.zones + copyZone))
                                            selectedZoneId = copyZone.id
                                        },
                                        onCreateStartFromZone = { zone ->
                                            val pt = WarehouseFloorplan.zoneWalkablePoint(draftLayout, zone)
                                            val startPin = FloorStartLocation(
                                                id = "start_${UUID.randomUUID().toString().take(8)}",
                                                label = zone.label.ifBlank { zone.kind.displayName },
                                                x = pt.x,
                                                y = pt.y,
                                                linkedZoneId = zone.id,
                                            )
                                            pushLayoutChange(
                                                draftLayout.copy(
                                                    startLocations = draftLayout.startLocations + startPin,
                                                    defaultStartLocationId = draftLayout.defaultStartLocationId ?: startPin.id,
                                                ),
                                            )
                                            selectedStartId = startPin.id
                                            selectedZoneId = null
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
                                        onUpdateStartLocation = { updatedStart ->
                                            pushLayoutChange(
                                                draftLayout.copy(
                                                    startLocations = draftLayout.startLocations.map {
                                                        if (it.id == updatedStart.id) updatedStart else it
                                                    },
                                                ),
                                            )
                                        },
                                        onSetDefaultStartLocation = { startId ->
                                            pushLayoutChange(draftLayout.copy(defaultStartLocationId = startId))
                                        },
                                        onDeleteStartLocation = { startId ->
                                            val nextList = draftLayout.startLocations.filterNot { it.id == startId }
                                            val nextDef = if (draftLayout.defaultStartLocationId == startId) {
                                                nextList.firstOrNull()?.id
                                            } else {
                                                draftLayout.defaultStartLocationId
                                            }
                                            pushLayoutChange(
                                                draftLayout.copy(startLocations = nextList, defaultStartLocationId = nextDef),
                                            )
                                            selectedStartId = null
                                        },
                                        onSelectPinItem = { selectedPinItemUpc = it },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGridConfigDialog) {
        GridResizeAndBackgroundDialog(
            layout = draftLayout,
            isAnalyzingImage = isAnalyzingImage,
            lastDetectionSummary = lastDetectionSummary,
            onDismiss = { showGridConfigDialog = false },
            onApplyGridSize = { w, h, scaleZones ->
                val updated = if (scaleZones) {
                    WarehouseFloorplan.scaleLayout(draftLayout, w, h)
                } else {
                    WarehouseFloorplan.resizeLayout(draftLayout, w, h)
                }
                pushLayoutChange(updated)
            },
            onClearFloorZones = {
                pushLayoutChange(
                    WarehouseFloorplan.createEmptyLayout(
                        width = draftLayout.gridWidth,
                        height = draftLayout.gridHeight,
                        preserveMetadataFrom = draftLayout,
                    ),
                )
                selectedZoneId = null
                selectedAisleIndex = null
            },
            onPickBackgroundImage = { uri ->
                val mapId = warehouseMap?.id ?: return@GridResizeAndBackgroundDialog
                onImportBackgroundImage(mapId, uri) { savedPath ->
                    if (savedPath != null) {
                        lastDetectionSummary = null
                        pushLayoutChange(draftLayout.copy(backgroundImagePath = savedPath))
                    }
                }
            },
            onUpdateBackgroundOpacity = { opacity ->
                draftLayout = draftLayout.copy(backgroundOpacity = opacity)
            },
            onRemoveBackgroundImage = {
                lastDetectionSummary = null
                pushLayoutChange(draftLayout.copy(backgroundImagePath = null))
            },
            onAutoDetectFromBackground = { path, sensitivity, replaceExisting ->
                isAnalyzingImage = true
                onAnalyzeBackgroundImage(path, draftLayout.gridWidth, draftLayout.gridHeight, sensitivity) { result ->
                    isAnalyzingImage = false
                    if (result != null) {
                        val mergedZones = if (replaceExisting) {
                            result.zones
                        } else {
                            draftLayout.zones + result.zones
                        }
                        val mergedAnchors = if (replaceExisting) {
                            result.aisleAnchors
                        } else {
                            draftLayout.aisleAnchors + result.aisleAnchors
                        }
                        val detectedTags = (draftLayout.standardAisleTags + result.aisleAnchors.map { it.title }).distinct()
                        pushLayoutChange(
                            draftLayout.copy(
                                zones = mergedZones,
                                aisleAnchors = mergedAnchors,
                                standardAisleTags = detectedTags,
                            ),
                        )
                        selectedZoneId = null
                        selectedAisleIndex = null
                        lastDetectionSummary = "Detected ${result.wallCount} walls, ${result.rackCount} racks (${result.horizontalRackCount} horiz, ${result.verticalRackCount} vert)"
                    } else {
                        lastDetectionSummary = "Could not detect walls or racks from image. Adjust sensitivity or draw manually."
                    }
                }
            },
        )
    }

    if (showMapDataDialog) {
        CustomMapDataDialog(
            layout = draftLayout,
            onDismiss = { showMapDataDialog = false },
            onUpdateLayoutMetadata = { customZoneTypes, aisleTags, departments, startLocations, defaultStartId ->
                pushLayoutChange(
                    draftLayout.copy(
                        customZoneTypes = customZoneTypes,
                        standardAisleTags = aisleTags,
                        departments = departments,
                        startLocations = startLocations,
                        defaultStartLocationId = defaultStartId,
                    ),
                )
            },
        )
    }

    if (showExportScopeDialog) {
        XmlExportScopeDialog(
            mapName = warehouseMap?.name ?: "Warehouse",
            storeCode = warehouseMap?.storeCode ?: "MAIN",
            onDismiss = { showExportScopeDialog = false },
            onConfirmScope = { scope ->
                pendingExportScope = scope
                showExportScopeDialog = false
                val codeSlug = (warehouseMap?.storeCode ?: "warehouse")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_-]"), "_")
                val suffix = when (scope) {
                    XmlExportScope.BOTH -> "full"
                    XmlExportScope.FLOORPLAN_ONLY -> "floorplan"
                    XmlExportScope.CATALOG_ONLY -> "catalog"
                }
                exportXmlLauncher.launch("${codeSlug}-${suffix}.xml")
            },
        )
    }

    pendingImportBundle?.let { bundle ->
        XmlImportPreviewDialog(
            bundle = bundle,
            activeMapName = warehouseMap?.name ?: "Warehouse",
            onDismiss = { pendingImportBundle = null },
            onConfirmImport = { createNewMap, mapName, storeCode, applyFloorplan, applyCatalog ->
                if (!createNewMap && applyFloorplan && bundle.hasFloorplan && bundle.layout != null) {
                    pushLayoutChange(bundle.layout)
                }
                onApplyImportedXml(
                    bundle,
                    createNewMap,
                    warehouseMap?.id,
                    mapName,
                    storeCode,
                    applyFloorplan,
                    applyCatalog,
                )
                pendingImportBundle = null
            },
        )
    }
}

@Composable
private fun QuickEditorActionsRow(
    onOpenMapData: () -> Unit,
    onOpenGridAndImage: () -> Unit,
    onExportXml: () -> Unit,
    onImportXml: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenGridAndImage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_grid_image_button"),
            ) {
                Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Size & Image", maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenMapData,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_map_data_button"),
            ) {
                Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Map Data", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onExportXml,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_export_xml_button"),
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export XML", maxLines = 1)
            }
            OutlinedButton(
                onClick = onImportXml,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_import_xml_button"),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import XML", maxLines = 1)
            }
        }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditorToolInspectorContent(
    activeTool: EditorTool,
    layout: WarehouseFloorLayout,
    drawZoneKind: ZoneKind,
    drawOrientation: ElementOrientation,
    activeCustomPreset: FloorZoneTypeDefinition?,
    selectedZone: WarehouseZoneBlock?,
    selectedAisle: AisleLabelAnchor?,
    selectedAisleIndex: Int?,
    selectedStart: FloorStartLocation?,
    catalogItems: List<WarehouseItemEntity>,
    selectedItem: WarehouseItemEntity?,
    onSelectDrawZoneKind: (ZoneKind) -> Unit,
    onSelectDrawOrientation: (ElementOrientation) -> Unit,
    onSelectCustomPreset: (FloorZoneTypeDefinition) -> Unit,
    onUpdateZone: (WarehouseZoneBlock) -> Unit,
    onDuplicateZone: (WarehouseZoneBlock) -> Unit,
    onCreateStartFromZone: (WarehouseZoneBlock) -> Unit,
    onDeleteZone: (String) -> Unit,
    onUpdateAisle: (Int, AisleLabelAnchor) -> Unit,
    onDeleteAisle: (Int) -> Unit,
    onUpdateStartLocation: (FloorStartLocation) -> Unit,
    onSetDefaultStartLocation: (String) -> Unit,
    onDeleteStartLocation: (String) -> Unit,
    onSelectPinItem: (String) -> Unit,
) {
    when (activeTool) {
        EditorTool.ADD_ZONE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (layout.customZoneTypes.isNotEmpty()) {
                    Text(
                        text = "CUSTOM FLOORPLAN ZONE PRESETS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        layout.customZoneTypes.forEach { preset ->
                            FilterChip(
                                selected = activeCustomPreset?.id == preset.id,
                                onClick = { onSelectCustomPreset(preset) },
                                label = { Text(preset.name) },
                            )
                        }
                    }
                }

                Text(
                    text = "STRUCTURAL ELEMENTS (TAP OR DRAG ON GRID)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ZoneKind.entries.forEach { kind ->
                        FilterChip(
                            selected = activeCustomPreset == null && drawZoneKind == kind,
                            onClick = { onSelectDrawZoneKind(kind) },
                            label = { Text(kind.displayName) },
                            modifier = Modifier.testTag("zone_palette_${kind.name}"),
                        )
                    }
                }

                Text(
                    text = "PLACEMENT ORIENTATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ElementOrientation.entries.forEach { orient ->
                        FilterChip(
                            selected = drawOrientation == orient,
                            onClick = { onSelectDrawOrientation(orient) },
                            label = {
                                Text(
                                    when (orient) {
                                        ElementOrientation.AUTO -> "Auto"
                                        ElementOrientation.HORIZONTAL -> "Horizontal (L/R)"
                                        ElementOrientation.VERTICAL -> "Vertical (T/B)"
                                    },
                                )
                            },
                            modifier = Modifier.testTag("draw_orient_${orient.name}"),
                        )
                    }
                }
                Text(
                    text = "Tap to stamp or drag a box on the floor grid. Use Horizontal for left/right racks & walls.",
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

        EditorTool.ADD_START -> {
            Text(
                text = "Tap any walkable cell or floorplan element to drop an editable start location pin. You can also manage all saved start locations in Map Data → Starts.",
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
                            catalogItems.take(50).forEach { item ->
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
                selectedStart != null -> {
                    StartLocationInspectorCard(
                        startLocation = selectedStart,
                        isDefault = layout.defaultStartLocationId == selectedStart.id,
                        gridWidth = layout.gridWidth,
                        gridHeight = layout.gridHeight,
                        onUpdate = onUpdateStartLocation,
                        onSetDefault = { onSetDefaultStartLocation(selectedStart.id) },
                        onDelete = { onDeleteStartLocation(selectedStart.id) },
                    )
                }

                selectedZone != null -> {
                    ZoneInspectorCard(
                        zone = selectedZone,
                        gridWidth = layout.gridWidth,
                        gridHeight = layout.gridHeight,
                        onUpdate = onUpdateZone,
                        onDuplicate = { onDuplicateZone(selectedZone) },
                        onCreateStartHere = { onCreateStartFromZone(selectedZone) },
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
                        text = "Tap any rack, wall, start pin, cooler, checkout zone, or aisle code on the floorplan to move, resize, rotate, color, or rename it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ZoneInspectorCard(
    zone: WarehouseZoneBlock,
    gridWidth: Int,
    gridHeight: Int,
    onUpdate: (WarehouseZoneBlock) -> Unit,
    onDuplicate: () -> Unit,
    onCreateStartHere: () -> Unit,
    onDelete: () -> Unit,
) {
    val widthCells = zone.widthCells
    val heightCells = zone.heightCells
    var labelDraft by remember(zone.id, zone.label) { mutableStateOf(zone.label) }
    var subLabelDraft by remember(zone.id, zone.subLabel) { mutableStateOf(zone.subLabel) }
    var kindMenuExpanded by remember(zone.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val orientBadge = if (zone.effectiveOrientation() == ElementOrientation.HORIZONTAL) "HORIZ" else "VERT"
                Text(
                    text = "${zone.customTypeName ?: zone.kind.displayName} (${widthCells}×${heightCells} • $orientBadge)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("editor_duplicate_zone_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate zone")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("editor_delete_zone_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete zone",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Element Type Selector
            ExposedDropdownMenuBox(
                expanded = kindMenuExpanded,
                onExpandedChange = { kindMenuExpanded = !kindMenuExpanded },
            ) {
                OutlinedTextField(
                    value = zone.kind.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Element Type") },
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
                                onUpdate(
                                    zone.copy(
                                        kind = k,
                                        showEndcaps = if (k == ZoneKind.RACK) true else false,
                                    ),
                                )
                                kindMenuExpanded = false
                            },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = {
                        labelDraft = it
                        onUpdate(zone.copy(label = it))
                    },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = subLabelDraft,
                    onValueChange = {
                        subLabelDraft = it
                        onUpdate(zone.copy(subLabel = it))
                    },
                    label = { Text("Sub-Info / Aisle") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Position Nudge Row (separated so nothing clips)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "MOVE POSITION (X:${zone.xStart}, Y:${zone.yStart})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.xStart > 1) onUpdate(zone.copy(xStart = zone.xStart - 1, xEnd = zone.xEnd - 1))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("zone_move_left"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move left")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.yStart > 1) onUpdate(zone.copy(yStart = zone.yStart - 1, yEnd = zone.yEnd - 1))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("zone_move_up"),
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.yEnd < gridHeight - 2) onUpdate(zone.copy(yStart = zone.yStart + 1, yEnd = zone.yEnd + 1))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("zone_move_down"),
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (zone.xEnd < gridWidth - 2) onUpdate(zone.copy(xStart = zone.xStart + 1, xEnd = zone.xEnd + 1))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("zone_move_right"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move right")
                    }
                }
            }

            // Size & Rotate 90° FlowRow (guaranteed never to clip off screen)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "DIMENSIONS & ROTATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (zone.xEnd > zone.xStart) onUpdate(zone.copy(xEnd = zone.xEnd - 1)) },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.testTag("zone_w_minus"),
                    ) { Text("W-") }
                    OutlinedButton(
                        onClick = { if (zone.xEnd < gridWidth - 2) onUpdate(zone.copy(xEnd = zone.xEnd + 1)) },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.testTag("zone_w_plus"),
                    ) { Text("W+") }
                    OutlinedButton(
                        onClick = { if (zone.yEnd > zone.yStart) onUpdate(zone.copy(yEnd = zone.yEnd - 1)) },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.testTag("zone_h_minus"),
                    ) { Text("H-") }
                    OutlinedButton(
                        onClick = { if (zone.yEnd < gridHeight - 2) onUpdate(zone.copy(yEnd = zone.yEnd + 1)) },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.testTag("zone_h_plus"),
                    ) { Text("H+") }
                    FilledTonalButton(
                        onClick = {
                            val newW = heightCells
                            val newH = widthCells
                            val nextXe = (zone.xStart + newW - 1).coerceAtMost(gridWidth - 2)
                            val nextYe = (zone.yStart + newH - 1).coerceAtMost(gridHeight - 2)
                            val nextOrient = if (zone.effectiveOrientation() == ElementOrientation.HORIZONTAL) {
                                ElementOrientation.VERTICAL
                            } else {
                                ElementOrientation.HORIZONTAL
                            }
                            onUpdate(
                                zone.copy(
                                    xEnd = nextXe,
                                    yEnd = nextYe,
                                    orientation = nextOrient,
                                ),
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.testTag("zone_rotate_90"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rotate 90°")
                    }
                }
            }

            // Orientation & Endcaps / Walkable Attributes
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ORIENTATION & ENDCAP SIDE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ElementOrientation.entries.forEach { orient ->
                        FilterChip(
                            selected = zone.orientation == orient,
                            onClick = { onUpdate(zone.copy(orientation = orient)) },
                            label = {
                                Text(
                                    when (orient) {
                                        ElementOrientation.AUTO -> "Auto"
                                        ElementOrientation.HORIZONTAL -> "Horiz (L/R Caps)"
                                        ElementOrientation.VERTICAL -> "Vert (T/B Caps)"
                                    },
                                )
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Blocks Walking Path", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = zone.blocksPath,
                    onCheckedChange = { onUpdate(zone.copy(blocksPath = it)) },
                    modifier = Modifier.testTag("zone_blocks_path_switch"),
                )
            }

            if (zone.kind == ZoneKind.RACK) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show Rack Endcaps", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = zone.showEndcaps,
                        onCheckedChange = { onUpdate(zone.copy(showEndcaps = it)) },
                        modifier = Modifier.testTag("zone_show_endcaps_switch"),
                    )
                }
            }

            // Color Swatches
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ELEMENT COLOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FLOORPLAN_COLOR_SWATCHES.forEach { (_, hex) ->
                        val isChosen = zone.customColorHex == hex
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(
                                width = if (isChosen) 2.5.dp else 1.dp,
                                color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ),
                            color = hex?.let { Color(android.graphics.Color.parseColor(it)) }
                                ?: MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onUpdate(zone.copy(customColorHex = hex)) },
                        ) {
                            if (hex == null) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("A", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            if (zone.kind != ZoneKind.WALL) {
                FilledTonalButton(
                    onClick = onCreateStartHere,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zone_create_start_pin_button"),
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Start Pin Here")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
                    label = { Text("Department / Hint") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartLocationInspectorCard(
    startLocation: FloorStartLocation,
    isDefault: Boolean,
    gridWidth: Int,
    gridHeight: Int,
    onUpdate: (FloorStartLocation) -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit,
) {
    var labelDraft by remember(startLocation.id, startLocation.label) {
        mutableStateOf(startLocation.label)
    }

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
                    text = "START PIN (${startLocation.x}, ${startLocation.y})" + if (isDefault) " • DEFAULT" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = ReturnEmerald,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("editor_delete_start_button"),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete start pin",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            OutlinedTextField(
                value = labelDraft,
                onValueChange = {
                    labelDraft = it
                    onUpdate(startLocation.copy(label = it))
                },
                label = { Text("Start Location Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_pin_label_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (startLocation.x > 1) onUpdate(startLocation.copy(x = startLocation.x - 1))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move left")
                }
                FilledTonalIconButton(
                    onClick = {
                        if (startLocation.y > 1) onUpdate(startLocation.copy(y = startLocation.y - 1))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                }
                FilledTonalIconButton(
                    onClick = {
                        if (startLocation.y < gridHeight - 2) onUpdate(startLocation.copy(y = startLocation.y + 1))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                }
                FilledTonalIconButton(
                    onClick = {
                        if (startLocation.x < gridWidth - 2) onUpdate(startLocation.copy(x = startLocation.x + 1))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move right")
                }
            }

            FilledTonalButton(
                onClick = onSetDefault,
                enabled = !isDefault,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_pin_set_default_button"),
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isDefault) "Default Map Start Location" else "Set as Default Start Location")
            }
        }
    }
}

private fun defaultSizeForZone(kind: ZoneKind, orientation: ElementOrientation): Pair<Int, Int> {
    val base = when (kind) {
        ZoneKind.RACK -> 2 to 6
        ZoneKind.WALL -> 6 to 1
        ZoneKind.COOLER -> 6 to 3
        ZoneKind.FREEZER -> 6 to 3
        ZoneKind.BAKERY_DELI -> 6 to 3
        ZoneKind.CHECKOUT -> 8 to 2
        ZoneKind.RETURNS_DESK -> 3 to 2
        ZoneKind.FRONT_FENCE -> 5 to 2
        ZoneKind.ACTION_ALLEY_PAD -> 1 to 1
        ZoneKind.WALL_BAY -> 2 to 5
    }
    return when (orientation) {
        ElementOrientation.HORIZONTAL -> max(base.first, base.second) to min(base.first, base.second)
        ElementOrientation.VERTICAL -> min(base.first, base.second) to max(base.first, base.second)
        ElementOrientation.AUTO -> base
    }
}

private fun toolIcon(tool: EditorTool) = when (tool) {
    EditorTool.SELECT -> Icons.Rounded.TouchApp
    EditorTool.ADD_ZONE -> Icons.Rounded.AddBox
    EditorTool.ADD_AISLE -> Icons.AutoMirrored.Rounded.Label
    EditorTool.ADD_START -> Icons.Rounded.MyLocation
    EditorTool.PIN_ITEM -> Icons.Rounded.PushPin
}
