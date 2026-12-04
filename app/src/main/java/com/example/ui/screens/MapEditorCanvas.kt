package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.GridPoint
import com.example.routing.WarehouseFloorLayout
import com.example.routing.ZoneKind
import com.example.ui.theme.EndcapPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ReturnEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WarehouseAmber
import com.example.ui.theme.WarehouseNavy
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class EditorTool(val label: String) {
    SELECT("Select / Edit"),
    ADD_ZONE("Draw Zone"),
    ADD_AISLE("Aisle Label"),
    PIN_ITEM("Pin Item"),
}

private data class EditorTransform(
    val originX: Float,
    val originY: Float,
    val cellSize: Float,
    val boardWidth: Float,
    val boardHeight: Float,
) {
    fun screenToGrid(pos: Offset, gridWidth: Int, gridHeight: Int): GridPoint? {
        val gx = floor((pos.x - originX) / cellSize).toInt()
        val gy = floor((pos.y - originY) / cellSize).toInt()
        if (gx !in 1 until (gridWidth - 1) || gy !in 1 until (gridHeight - 1)) return null
        return GridPoint(gx, gy)
    }

    fun cellCenter(x: Int, y: Int): Offset =
        Offset(originX + (x + 0.5f) * cellSize, originY + (y + 0.5f) * cellSize)
}

private fun computeEditorTransform(
    canvasWidth: Float,
    canvasHeight: Float,
    gridWidth: Int,
    gridHeight: Int,
    zoomScale: Float,
    panOffset: Offset,
): EditorTransform {
    val padding = 16f
    val availW = (canvasWidth - padding * 2f).coerceAtLeast(100f)
    val availH = (canvasHeight - padding * 2f).coerceAtLeast(100f)
    val baseCell = min(availW / gridWidth.toFloat(), availH / gridHeight.toFloat())
    val cellSize = baseCell * zoomScale
    val boardW = cellSize * gridWidth
    val boardH = cellSize * gridHeight
    val originX = (canvasWidth - boardW) / 2f + panOffset.x
    val originY = (canvasHeight - boardH) / 2f + panOffset.y
    return EditorTransform(originX, originY, cellSize, boardW, boardH)
}

@Composable
fun MapEditorCanvas(
    layout: WarehouseFloorLayout,
    catalogItems: List<WarehouseItemEntity>,
    activeTool: EditorTool,
    selectedZoneId: String?,
    selectedAisleIndex: Int?,
    selectedItemUpc: String?,
    drawZoneKind: ZoneKind,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (zoomDelta: Float, panDelta: Offset, canvasSize: IntSize) -> Unit,
    onTapCell: (GridPoint) -> Unit,
    onTapAisleIndex: (Int) -> Unit,
    onDragDrawZone: (start: GridPoint, end: GridPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStartCell by remember { mutableStateOf<GridPoint?>(null) }
    var dragEndCell by remember { mutableStateOf<GridPoint?>(null) }

    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val floorBg = if (isDark) Color(0xFF0E151D) else Color(0xFFE7ECF2)
    val walkwayColor = if (isDark) Color(0xFF17212C) else Color(0xFFFAFCFE)
    val gridLineColor = if (isDark) Color(0xFF28394B) else Color(0xFFD0DAE5)
    val rackColor = if (isDark) Color(0xFF2B3D50) else Color(0xFF33475B)
    val rackStrokeColor = if (isDark) Color(0xFF47607A) else Color(0xFF1B2B3A)
    val coolerColor = if (isDark) Color(0xFF0E3954) else Color(0xFFCAE9FA)
    val freezerColor = if (isDark) Color(0xFF122C54) else Color(0xFFD6E4FF)
    val bakeryColor = if (isDark) Color(0xFF4A2E14) else Color(0xFFFFECD2)
    val checkoutColor = if (isDark) Color(0xFF1C3526) else Color(0xFFD8F3DC)
    val labelInk = if (isDark) Color(0xFFD7E3F0) else Color(0xFF1E2D3D)

    val drawGestureModifier = if (activeTool == EditorTool.ADD_ZONE) {
        Modifier.pointerInput(layout.gridWidth, layout.gridHeight, zoomScale, panOffset, canvasSize, drawZoneKind) {
            detectDragGestures(
                onDragStart = { startOffset ->
                    val tr = computeEditorTransform(
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat(),
                        layout.gridWidth,
                        layout.gridHeight,
                        zoomScale,
                        panOffset,
                    )
                    val cell = tr.screenToGrid(startOffset, layout.gridWidth, layout.gridHeight)
                    dragStartCell = cell
                    dragEndCell = cell
                },
                onDrag = { change, _ ->
                    change.consume()
                    val tr = computeEditorTransform(
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat(),
                        layout.gridWidth,
                        layout.gridHeight,
                        zoomScale,
                        panOffset,
                    )
                    tr.screenToGrid(change.position, layout.gridWidth, layout.gridHeight)?.let {
                        dragEndCell = it
                    }
                },
                onDragEnd = {
                    val s = dragStartCell
                    val e = dragEndCell
                    if (s != null && e != null) {
                        onDragDrawZone(s, e)
                    }
                    dragStartCell = null
                    dragEndCell = null
                },
                onDragCancel = {
                    dragStartCell = null
                    dragEndCell = null
                },
            )
        }
    } else {
        Modifier.pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                onTransform(zoom, pan, canvasSize)
            }
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .then(drawGestureModifier)
            .pointerInput(layout, activeTool, zoomScale, panOffset, canvasSize) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    val tr = computeEditorTransform(
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat(),
                        layout.gridWidth,
                        layout.gridHeight,
                        zoomScale,
                        panOffset,
                    )

                    if (activeTool == EditorTool.SELECT && layout.aisleAnchors.isNotEmpty()) {
                        val hitAisleIdx = layout.aisleAnchors.indexOfFirst { anchor ->
                            val cx = tr.originX + (anchor.x + 0.5f) * tr.cellSize
                            val cy = tr.originY + (anchor.y + 0.5f) * tr.cellSize
                            hypot((tapOffset.x - cx).toDouble(), (tapOffset.y - cy).toDouble()) <= tr.cellSize * 0.9f
                        }
                        if (hitAisleIdx >= 0) {
                            onTapAisleIndex(hitAisleIdx)
                            return@detectTapGestures
                        }
                    }

                    val cell = tr.screenToGrid(tapOffset, layout.gridWidth, layout.gridHeight) ?: return@detectTapGestures
                    onTapCell(cell)
                }
            },
    ) {
        drawRect(color = floorBg)
        val tr = computeEditorTransform(
            size.width,
            size.height,
            layout.gridWidth,
            layout.gridHeight,
            zoomScale,
            panOffset,
        )

        // Floor slab
        drawRoundRect(
            color = walkwayColor,
            topLeft = Offset(tr.originX, tr.originY),
            size = Size(tr.boardWidth, tr.boardHeight),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )

        // Perimeter non-walkable border cells shaded subtly
        val wallTint = rackStrokeColor.copy(alpha = 0.22f)
        drawRect(color = wallTint, topLeft = Offset(tr.originX, tr.originY), size = Size(tr.boardWidth, tr.cellSize))
        drawRect(
            color = wallTint,
            topLeft = Offset(tr.originX, tr.originY + (layout.gridHeight - 1) * tr.cellSize),
            size = Size(tr.boardWidth, tr.cellSize),
        )
        drawRect(color = wallTint, topLeft = Offset(tr.originX, tr.originY), size = Size(tr.cellSize, tr.boardHeight))
        drawRect(
            color = wallTint,
            topLeft = Offset(tr.originX + (layout.gridWidth - 1) * tr.cellSize, tr.originY),
            size = Size(tr.cellSize, tr.boardHeight),
        )

        // Editor Grid Lines (clearly visible so placement is easy)
        for (gx in 1 until layout.gridWidth) {
            val xPos = tr.originX + gx * tr.cellSize
            drawLine(
                color = gridLineColor,
                start = Offset(xPos, tr.originY),
                end = Offset(xPos, tr.originY + tr.boardHeight),
                strokeWidth = if (gx % 4 == 0) 1.4f else 0.75f,
            )
        }
        for (gy in 1 until layout.gridHeight) {
            val yPos = tr.originY + gy * tr.cellSize
            drawLine(
                color = gridLineColor,
                start = Offset(tr.originX, yPos),
                end = Offset(tr.originX + tr.boardWidth, yPos),
                strokeWidth = if (gy % 4 == 0) 1.4f else 0.75f,
            )
        }

        // Draw Zone Blocks
        layout.zones.forEach { block ->
            val left = tr.originX + block.xStart * tr.cellSize + 1.5f
            val top = tr.originY + block.yStart * tr.cellSize + 1.5f
            val width = (block.xEnd - block.xStart + 1) * tr.cellSize - 3f
            val height = (block.yEnd - block.yStart + 1) * tr.cellSize - 3f
            val isSelected = block.id == selectedZoneId

            val fillColor = when (block.kind) {
                ZoneKind.RACK -> rackColor
                ZoneKind.COOLER -> coolerColor
                ZoneKind.FREEZER -> freezerColor
                ZoneKind.BAKERY_DELI -> bakeryColor
                ZoneKind.CHECKOUT -> checkoutColor
                ZoneKind.RETURNS_DESK -> WarehouseNavy.copy(alpha = if (isDark) 0.7f else 0.22f)
                ZoneKind.FRONT_FENCE -> EndcapPurple.copy(alpha = if (isDark) 0.35f else 0.18f)
                ZoneKind.ACTION_ALLEY_PAD -> WarehouseAmber.copy(alpha = if (isDark) 0.55f else 0.38f)
                ZoneKind.WALL_BAY -> rackColor.copy(alpha = 0.85f)
            }

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )

            if (block.kind == ZoneKind.RACK && height > tr.cellSize * 1.5f) {
                val capHeight = (tr.cellSize * 0.35f).coerceAtLeast(3f)
                drawRect(
                    color = EndcapPurple.copy(alpha = 0.85f),
                    topLeft = Offset(left + 2f, top + 1f),
                    size = Size(width - 4f, capHeight),
                )
                drawRect(
                    color = EndcapPurple.copy(alpha = 0.85f),
                    topLeft = Offset(left + 2f, top + height - capHeight - 1f),
                    size = Size(width - 4f, capHeight),
                )
            }

            drawRoundRect(
                color = if (isSelected) WarehouseAmber else rackStrokeColor.copy(alpha = 0.65f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = if (isSelected) {
                    Stroke(
                        width = 3.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
                    )
                } else {
                    Stroke(width = 1.2f)
                },
            )

            val labelText = if (width < tr.cellSize * 2.5f) block.label.take(6) else block.label
            drawCenteredEditorText(
                textMeasurer = textMeasurer,
                text = labelText,
                center = Offset(left + width / 2f, top + height / 2f),
                style = TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (tr.cellSize * 0.38f).coerceIn(7f, 11f).sp,
                    color = if (block.kind == ZoneKind.RACK || block.kind == ZoneKind.WALL_BAY) Color.White else labelInk,
                ),
            )
        }

        // Draw Aisle Anchors
        layout.aisleAnchors.forEachIndexed { idx, anchor ->
            val center = Offset(
                x = tr.originX + (anchor.x + 0.5f) * tr.cellSize,
                y = tr.originY + (anchor.y + 0.5f) * tr.cellSize,
            )
            val isSelected = idx == selectedAisleIndex
            if (isSelected) {
                drawCircle(
                    color = WarehouseAmber.copy(alpha = 0.25f),
                    radius = (tr.cellSize * 0.72f).coerceAtLeast(10f),
                    center = center,
                )
                drawCircle(
                    color = WarehouseAmber,
                    radius = (tr.cellSize * 0.72f).coerceAtLeast(10f),
                    center = center,
                    style = Stroke(width = 2.2f),
                )
            }
            drawCenteredEditorText(
                textMeasurer = textMeasurer,
                text = anchor.code,
                center = center,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (tr.cellSize * 0.46f).coerceIn(8f, 12f).sp,
                    color = if (isSelected) WarehouseAmber else labelInk.copy(alpha = 0.85f),
                ),
            )
        }

        // Draw Catalog Item Pins (especially helpful in Pin Item mode or to check bay placement)
        val dotRadius = (tr.cellSize * 0.26f).coerceIn(3.5f, 8f)
        catalogItems.forEach { item ->
            val isFocused = item.upc == selectedItemUpc
            if (activeTool == EditorTool.PIN_ITEM || isFocused) {
                val center = tr.cellCenter(item.gridX, item.gridY)
                if (isFocused) {
                    drawCircle(
                        color = WarehouseAmber.copy(alpha = 0.28f),
                        radius = dotRadius * 2.4f,
                        center = center,
                    )
                    drawCircle(color = WarehouseAmber, radius = dotRadius * 1.45f, center = center)
                    drawCircle(
                        color = Color.White,
                        radius = dotRadius * 1.45f,
                        center = center,
                        style = Stroke(width = 2f),
                    )
                } else {
                    drawCircle(
                        color = ReturnEmerald.copy(alpha = 0.8f),
                        radius = dotRadius,
                        center = center,
                    )
                }
            }
        }

        // Live Drag Draw Preview Box
        val ds = dragStartCell
        val de = dragEndCell
        if (ds != null && de != null) {
            val minX = min(ds.x, de.x)
            val maxX = max(ds.x, de.x)
            val minY = min(ds.y, de.y)
            val maxY = max(ds.y, de.y)
            drawRoundRect(
                color = WarehouseAmber.copy(alpha = 0.35f),
                topLeft = Offset(tr.originX + minX * tr.cellSize, tr.originY + minY * tr.cellSize),
                size = Size((maxX - minX + 1) * tr.cellSize, (maxY - minY + 1) * tr.cellSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = WarehouseAmber,
                topLeft = Offset(tr.originX + minX * tr.cellSize, tr.originY + minY * tr.cellSize),
                size = Size((maxX - minX + 1) * tr.cellSize, (maxY - minY + 1) * tr.cellSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 2.6f),
            )
        }

        // Outer Boundary
        drawRoundRect(
            color = rackStrokeColor,
            topLeft = Offset(tr.originX, tr.originY),
            size = Size(tr.boardWidth, tr.boardHeight),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 2.5f),
        )
    }
}

private fun DrawScope.drawCenteredEditorText(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
) {
    val result = textMeasurer.measure(text = text, style = style)
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            x = center.x - result.size.width / 2f,
            y = center.y - result.size.height / 2f,
        ),
    )
}
