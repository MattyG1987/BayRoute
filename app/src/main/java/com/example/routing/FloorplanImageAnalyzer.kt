package com.example.routing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.data.model.ElementOrientation
import java.io.File
import kotlin.math.max
import kotlin.math.min

data class FloorplanDetectionResult(
    val zones: List<WarehouseZoneBlock>,
    val aisleAnchors: List<AisleLabelAnchor>,
    val wallCount: Int,
    val rackCount: Int,
    val horizontalRackCount: Int,
    val verticalRackCount: Int,
)

/**
 * Offline image-to-floorplan structural detector.
 * Samples an uploaded floorplan graphic into the active warehouse grid and extracts
 * structural walls (thin linear barriers) and horizontal/vertical steel racks.
 */
object FloorplanImageAnalyzer {

    fun analyzeBitmapFile(
        imagePath: String,
        gridWidth: Int,
        gridHeight: Int,
        sensitivity: Float = 0.55f,
    ): FloorplanDetectionResult? {
        val file = File(imagePath)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 900) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeFile(imagePath, decodeOpts) ?: return null
        return try {
            analyzeBitmap(bitmap, gridWidth, gridHeight, sensitivity)
        } finally {
            bitmap.recycle()
        }
    }

    fun analyzeBitmap(
        bitmap: Bitmap,
        gridWidth: Int,
        gridHeight: Int,
        sensitivity: Float = 0.55f,
    ): FloorplanDetectionResult {
        val w = gridWidth.coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val h = gridHeight.coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val bmpW = bitmap.width.coerceAtLeast(1)
        val bmpH = bitmap.height.coerceAtLeast(1)

        // Compute average luminance per grid cell [0f..1f]
        val cellLum = Array(h) { FloatArray(w) }
        val lumSamples = ArrayList<Float>(w * h)

        for (gy in 0 until h) {
            val pyStart = ((gy.toFloat() / h) * bmpH).toInt().coerceIn(0, bmpH - 1)
            val pyEnd = (((gy + 1).toFloat() / h) * bmpH).toInt().coerceIn(pyStart + 1, bmpH)
            for (gx in 0 until w) {
                val pxStart = ((gx.toFloat() / w) * bmpW).toInt().coerceIn(0, bmpW - 1)
                val pxEnd = (((gx + 1).toFloat() / w) * bmpW).toInt().coerceIn(pxStart + 1, bmpW)

                val stepX = max(1, (pxEnd - pxStart) / 4)
                val stepY = max(1, (pyEnd - pyStart) / 4)
                var sumLum = 0f
                var count = 0
                var py = pyStart
                while (py < pyEnd) {
                    var px = pxStart
                    while (px < pxEnd) {
                        val pixel = bitmap.getPixel(px, py)
                        val alpha = Color.alpha(pixel) / 255f
                        val r = Color.red(pixel)
                        val g = Color.green(pixel)
                        val b = Color.blue(pixel)
                        val rawLum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                        // Blend transparent pixels against white canvas
                        val effectiveLum = rawLum * alpha + (1f - alpha)
                        sumLum += effectiveLum
                        count++
                        px += stepX
                    }
                    py += stepY
                }
                val avg = if (count > 0) sumLum / count else 1f
                cellLum[gy][gx] = avg
                lumSamples.add(avg)
            }
        }

        // Detect whether background is dark blueprint (< 0.45 median) or light floorplan (>= 0.45)
        lumSamples.sort()
        val medianLum = lumSamples[lumSamples.size / 2]
        val darkBackground = medianLum < 0.45f

        // Higher sensitivity => detects subtler strokes as structures
        val contrastDelta = (0.42f - sensitivity.coerceIn(0.15f, 0.9f) * 0.30f).coerceIn(0.08f, 0.36f)
        val occupied = Array(h) { BooleanArray(w) }

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val lum = cellLum[y][x]
                occupied[y][x] = if (darkBackground) {
                    lum > medianLum + contrastDelta
                } else {
                    lum < medianLum - contrastDelta
                }
            }
        }

        return analyzeOccupancyGrid(occupied, w, h)
    }

    /**
     * Converts a 2D occupancy grid [gridHeight][gridWidth] into merged structural WALLs,
     * horizontal/vertical RACKs, and nearby corridor AisleLabelAnchors.
     */
    fun analyzeOccupancyGrid(
        occupied: Array<BooleanArray>,
        gridWidth: Int,
        gridHeight: Int,
    ): FloorplanDetectionResult {
        val w = gridWidth.coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val h = gridHeight.coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val visited = Array(h) { BooleanArray(w) }

        val detectedZones = ArrayList<WarehouseZoneBlock>()
        var wallSeq = 1
        var rackSeq = 1
        var horizontalCount = 0
        var verticalCount = 0

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                if (!occupied[y][x] || visited[y][x]) continue

                // Candidate A: expand horizontally first, then downwards
                var hxe = x
                while (hxe + 1 < w - 1 && occupied[y][hxe + 1] && !visited[y][hxe + 1]) {
                    hxe++
                }
                var hye = y
                while (hye + 1 < h - 1 && rowSpanFree(occupied, visited, x, hxe, hye + 1)) {
                    hye++
                }
                val hArea = (hxe - x + 1) * (hye - y + 1)

                // Candidate B: expand vertically first, then rightwards
                var vye = y
                while (vye + 1 < h - 1 && occupied[vye + 1][x] && !visited[vye + 1][x]) {
                    vye++
                }
                var vxe = x
                while (vxe + 1 < w - 1 && colSpanFree(occupied, visited, vxe + 1, y, vye)) {
                    vxe++
                }
                val vArea = (vxe - x + 1) * (vye - y + 1)

                val xs = x
                val ys = y
                val xe: Int
                val ye: Int
                if (hArea >= vArea) {
                    xe = hxe
                    ye = hye
                } else {
                    xe = vxe
                    ye = vye
                }

                for (cy in ys..ye) {
                    for (cx in xs..xe) {
                        visited[cy][cx] = true
                    }
                }

                val bw = xe - xs + 1
                val bh = ye - ys + 1
                val area = bw * bh

                // Ignore tiny isolated single-cell noise specks
                if (area < 2) continue

                val touchesOuterFrame = xs <= 1 || ys <= 1 || xe >= w - 2 || ye >= h - 2
                val isThinLongLine = min(bw, bh) == 1 && max(bw, bh) >= 5
                val isWall = isThinLongLine || (touchesOuterFrame && min(bw, bh) == 1 && max(bw, bh) >= 3)

                if (isWall) {
                    detectedZones.add(
                        WarehouseZoneBlock(
                            id = "auto_wall_$wallSeq",
                            label = "WALL $wallSeq",
                            subLabel = "Detected Wall",
                            xStart = xs,
                            yStart = ys,
                            xEnd = xe,
                            yEnd = ye,
                            kind = ZoneKind.WALL,
                            orientation = ElementOrientation.AUTO,
                            showEndcaps = false,
                            blocksPath = true,
                        ),
                    )
                    wallSeq++
                } else {
                    val isHorizontal = bw > bh
                    if (isHorizontal) horizontalCount++ else verticalCount++
                    val aisleNum = rackSeq
                    detectedZones.add(
                        WarehouseZoneBlock(
                            id = "auto_rack_$rackSeq",
                            label = "RACK $rackSeq",
                            subLabel = if (isHorizontal) "Horiz • A$aisleNum" else "Vert • A$aisleNum",
                            xStart = xs,
                            yStart = ys,
                            xEnd = xe,
                            yEnd = ye,
                            kind = ZoneKind.RACK,
                            orientation = ElementOrientation.AUTO,
                            showEndcaps = true,
                            blocksPath = true,
                        ),
                    )
                    rackSeq++
                }
            }
        }

        // Generate aisle anchors in open corridors adjacent to detected racks
        val anchors = ArrayList<AisleLabelAnchor>()
        val racks = detectedZones.filter { it.kind == ZoneKind.RACK }
        racks.forEachIndexed { idx, rack ->
            val midX = (rack.xStart + rack.xEnd) / 2f
            val midY = (rack.yStart + rack.yEnd) / 2f
            val anchorPos = if (rack.effectiveOrientation() == ElementOrientation.HORIZONTAL) {
                val topY = (rack.yStart - 1).coerceAtLeast(1)
                val botY = (rack.yEnd + 1).coerceAtMost(h - 2)
                when {
                    detectedZones.none { midX.toInt() in it.xStart..it.xEnd && topY in it.yStart..it.yEnd } ->
                        midX to topY.toFloat()
                    else -> midX to botY.toFloat()
                }
            } else {
                val leftX = (rack.xStart - 1).coerceAtLeast(1)
                val rightX = (rack.xEnd + 1).coerceAtMost(w - 2)
                when {
                    detectedZones.none { leftX in it.xStart..it.xEnd && midY.toInt() in it.yStart..it.yEnd } ->
                        leftX.toFloat() to midY
                    else -> rightX.toFloat() to midY
                }
            }
            anchors.add(
                AisleLabelAnchor(
                    code = "A${idx + 1}",
                    title = "Aisle ${idx + 1}",
                    x = anchorPos.first,
                    y = anchorPos.second,
                ),
            )
        }

        return FloorplanDetectionResult(
            zones = detectedZones,
            aisleAnchors = anchors,
            wallCount = wallSeq - 1,
            rackCount = rackSeq - 1,
            horizontalRackCount = horizontalCount,
            verticalRackCount = verticalCount,
        )
    }

    private fun rowSpanFree(
        occupied: Array<BooleanArray>,
        visited: Array<BooleanArray>,
        xs: Int,
        xe: Int,
        y: Int,
    ): Boolean {
        for (x in xs..xe) {
            if (!occupied[y][x] || visited[y][x]) return false
        }
        return true
    }

    private fun colSpanFree(
        occupied: Array<BooleanArray>,
        visited: Array<BooleanArray>,
        x: Int,
        ys: Int,
        ye: Int,
    ): Boolean {
        for (y in ys..ye) {
            if (!occupied[y][x] || visited[y][x]) return false
        }
        return true
    }
}
