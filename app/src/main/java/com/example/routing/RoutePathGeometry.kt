package com.example.routing

import com.example.data.model.GridPoint
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class FloatPoint(
    val x: Float,
    val y: Float,
)

data class StyledRouteLane(
    val legIndex: Int,
    val points: List<FloatPoint>,
    val totalLengthGrid: Float,
)

data class RouteBridgeCrossing(
    val point: FloatPoint,
    val lowerLegIndex: Int,
    val upperLegIndex: Int,
    val upperDirX: Float,
    val upperDirY: Float,
)

data class RouteRenderGeometry(
    val lanes: List<StyledRouteLane>,
    val crossings: List<RouteBridgeCrossing>,
)

data class SampledPolylinePoint(
    val point: FloatPoint,
    val angleRadians: Float,
)

data class RouteColorPreset(
    val id: String,
    val label: String,
    val hex: String,
)

object RouteColorPresets {
    val options: List<RouteColorPreset> = listOf(
        RouteColorPreset(id = "amber", label = "Amber", hex = "#E65100"),
        RouteColorPreset(id = "emerald", label = "Emerald", hex = "#0F9D58"),
        RouteColorPreset(id = "cobalt", label = "Cobalt", hex = "#0284C7"),
        RouteColorPreset(id = "crimson", label = "Crimson", hex = "#D81B60"),
        RouteColorPreset(id = "violet", label = "Violet", hex = "#7C3AED"),
        RouteColorPreset(id = "teal", label = "Teal", hex = "#00897B"),
    )
}

private data class UndirectedEdgeKey(
    val ax: Int,
    val ay: Int,
    val bx: Int,
    val by: Int,
) {
    companion object {
        fun of(p: GridPoint, q: GridPoint): UndirectedEdgeKey {
            return if (p.y < q.y || (p.y == q.y && p.x <= q.x)) {
                UndirectedEdgeKey(p.x, p.y, q.x, q.y)
            } else {
                UndirectedEdgeKey(q.x, q.y, p.x, p.y)
            }
        }
    }
}

private data class EdgePassRef(
    val legIndex: Int,
    val stepIndex: Int,
    val forwardFromA: Boolean,
)

private data class ShiftedStep(
    val legIndex: Int,
    val stepIndex: Int,
    val start: FloatPoint,
    val end: FloatPoint,
    val dirX: Float,
    val dirY: Float,
    val offset: Float,
)

object RoutePathGeometry {

    /**
     * Converts ordered navigation legs into continuous screen-ready fractional-grid polylines.
     * Shared / backtracking corridor edges automatically separate into parallel side-by-side lanes,
     * and intersecting legs emit explicit [RouteBridgeCrossing] points for clean overpass rendering.
     */
    fun buildGeometry(
        legs: List<List<GridPoint>>,
        laneSpacingGrid: Float = 0.28f,
    ): RouteRenderGeometry {
        val cleanLegs = legs.map { raw ->
            raw.fold(mutableListOf<GridPoint>()) { acc, pt ->
                if (acc.lastOrNull() != pt) acc.add(pt)
                acc
            }
        }.filter { it.size >= 2 }

        if (cleanLegs.isEmpty()) {
            return RouteRenderGeometry(lanes = emptyList(), crossings = emptyList())
        }

        // 1. Collect all directed steps grouped by their undirected grid edge
        val edgePasses = LinkedHashMap<UndirectedEdgeKey, MutableList<EdgePassRef>>()
        cleanLegs.forEachIndexed { legIdx, leg ->
            for (stepIdx in 0 until leg.lastIndex) {
                val p = leg[stepIdx]
                val q = leg[stepIdx + 1]
                if (p == q) continue
                val key = UndirectedEdgeKey.of(p, q)
                val forward = (p.x == key.ax && p.y == key.ay)
                edgePasses.getOrPut(key) { mutableListOf() }
                    .add(EdgePassRef(legIdx, stepIdx, forward))
            }
        }

        // 2. Assign perpendicular lane offsets per (legIdx, stepIdx) along the canonical edge normal.
        // Forward-from-A passes sit on +normal (natural right-hand lane), return passes on -normal.
        val assignedOffsets = HashMap<Pair<Int, Int>, Float>()
        edgePasses.forEach { (_, passes) ->
            val count = passes.size
            if (count <= 1) {
                passes.forEach { assignedOffsets[it.legIndex to it.stepIndex] = 0f }
            } else {
                val maxSpread = 0.68f
                val spacing = min(laneSpacingGrid, maxSpread / (count - 1).coerceAtLeast(1))
                // Order opposite directions cleanly apart (return passes first at negative normal, forward passes positive)
                val sorted = passes.sortedWith(
                    compareBy<EdgePassRef> { if (it.forwardFromA) 1 else 0 }
                        .thenBy { it.legIndex }
                        .thenBy { it.stepIndex },
                )
                sorted.forEachIndexed { slotIdx, pass ->
                    val centeredOffset = (slotIdx - (count - 1) / 2f) * spacing
                    assignedOffsets[pass.legIndex to pass.stepIndex] = centeredOffset
                }
            }
        }

        // 3. Build shifted steps for each leg and stitch corners cleanly
        val styledLanes = cleanLegs.mapIndexed { legIdx, leg ->
            val shiftedSteps = mutableListOf<ShiftedStep>()
            for (stepIdx in 0 until leg.lastIndex) {
                val p = leg[stepIdx]
                val q = leg[stepIdx + 1]
                if (p == q) continue
                val key = UndirectedEdgeKey.of(p, q)
                val cdx = (key.bx - key.ax).toFloat()
                val cdy = (key.by - key.ay).toFloat()
                val cLen = hypot(cdx, cdy).coerceAtLeast(1e-4f)
                // Canonical edge unit vector and its left/right normal
                val cnx = -cdy / cLen
                val cny = cdx / cLen
                val laneOffset = assignedOffsets[legIdx to stepIdx] ?: 0f

                val sdx = (q.x - p.x).toFloat()
                val sdy = (q.y - p.y).toFloat()
                val sLen = hypot(sdx, sdy).coerceAtLeast(1e-4f)

                shiftedSteps.add(
                    ShiftedStep(
                        legIndex = legIdx,
                        stepIndex = stepIdx,
                        start = FloatPoint(p.x + 0.5f + cnx * laneOffset, p.y + 0.5f + cny * laneOffset),
                        end = FloatPoint(q.x + 0.5f + cnx * laneOffset, q.y + 0.5f + cny * laneOffset),
                        dirX = sdx / sLen,
                        dirY = sdy / sLen,
                        offset = laneOffset,
                    ),
                )
            }

            val polyline = stitchStepsIntoPolyline(shiftedSteps)
            StyledRouteLane(
                legIndex = legIdx,
                points = polyline,
                totalLengthGrid = computePolylineLength(polyline),
            )
        }

        // 4. Detect crossings between different legs (or bridge transitions)
        val crossings = detectCrossings(styledLanes)

        return RouteRenderGeometry(
            lanes = styledLanes,
            crossings = crossings,
        )
    }

    private fun stitchStepsIntoPolyline(steps: List<ShiftedStep>): List<FloatPoint> {
        if (steps.isEmpty()) return emptyList()
        val raw = mutableListOf<FloatPoint>()
        raw.add(steps.first().start)

        for (i in 0 until steps.lastIndex) {
            val cur = steps[i]
            val next = steps[i + 1]
            val cross = cur.dirX * next.dirY - cur.dirY * next.dirX

            if (abs(cross) > 0.1f) {
                // Perpendicular / angled corner: intersect the two shifted lines so corners join crisply
                val corner = intersectLines(cur.start, cur.end, next.start, next.end)
                if (corner != null &&
                    hypot(corner.x - cur.end.x, corner.y - cur.end.y) < 0.75f
                ) {
                    raw.add(corner)
                } else {
                    raw.add(cur.end)
                    raw.add(next.start)
                }
            } else {
                // Parallel continuation or 180-degree U-turn: emit smooth transition if lane offset changed
                if (hypot(cur.end.x - next.start.x, cur.end.y - next.start.y) > 0.02f) {
                    raw.add(cur.end)
                    raw.add(next.start)
                }
            }
        }
        raw.add(steps.last().end)

        // Deduplicate tiny near-zero consecutive vertices
        val compact = mutableListOf<FloatPoint>()
        raw.forEach { pt ->
            val prev = compact.lastOrNull()
            if (prev == null || hypot(pt.x - prev.x, pt.y - prev.y) > 0.015f) {
                compact.add(pt)
            }
        }
        return compact
    }

    private fun detectCrossings(lanes: List<StyledRouteLane>): List<RouteBridgeCrossing> {
        if (lanes.size < 2) return emptyList()
        val crossings = mutableListOf<RouteBridgeCrossing>()

        for (i in 0 until lanes.lastIndex) {
            val laneA = lanes[i]
            val ptsA = laneA.points
            if (ptsA.size < 2) continue

            for (j in (i + 1) until lanes.size) {
                val laneB = lanes[j]
                val ptsB = laneB.points
                if (ptsB.size < 2) continue

                val consecutiveHandoff = if (j == i + 1) ptsA.last() else null

                for (sa in 0 until ptsA.lastIndex) {
                    val a1 = ptsA[sa]
                    val a2 = ptsA[sa + 1]
                    for (sb in 0 until ptsB.lastIndex) {
                        val b1 = ptsB[sb]
                        val b2 = ptsB[sb + 1]
                        val inter = intersectSegments(a1, a2, b1, b2) ?: continue

                        // Skip intersections right at the consecutive leg handoff pin
                        if (consecutiveHandoff != null &&
                            hypot(inter.x - consecutiveHandoff.x, inter.y - consecutiveHandoff.y) < 0.22f
                        ) {
                            continue
                        }

                        // Avoid cluttering right on top of a previous crossing within 0.3 cells
                        val alreadyNear = crossings.any { existing ->
                            hypot(existing.point.x - inter.x, existing.point.y - inter.y) < 0.30f
                        }
                        if (!alreadyNear) {
                            val bdx = b2.x - b1.x
                            val bdy = b2.y - b1.y
                            val bLen = hypot(bdx, bdy).coerceAtLeast(1e-4f)
                            crossings.add(
                                RouteBridgeCrossing(
                                    point = inter,
                                    lowerLegIndex = laneA.legIndex,
                                    upperLegIndex = laneB.legIndex,
                                    upperDirX = bdx / bLen,
                                    upperDirY = bdy / bLen,
                                ),
                            )
                        }
                    }
                }
            }
        }
        return crossings
    }

    private fun intersectLines(
        p1: FloatPoint,
        p2: FloatPoint,
        p3: FloatPoint,
        p4: FloatPoint,
    ): FloatPoint? {
        val a1 = p2.y - p1.y
        val b1 = p1.x - p2.x
        val c1 = a1 * p1.x + b1 * p1.y

        val a2 = p4.y - p3.y
        val b2 = p3.x - p4.x
        val c2 = a2 * p3.x + b2 * p3.y

        val det = a1 * b2 - a2 * b1
        if (abs(det) < 1e-4f) return null
        return FloatPoint(
            x = (b2 * c1 - b1 * c2) / det,
            y = (a1 * c2 - a2 * c1) / det,
        )
    }

    private fun intersectSegments(
        p1: FloatPoint,
        p2: FloatPoint,
        q1: FloatPoint,
        q2: FloatPoint,
    ): FloatPoint? {
        val rX = p2.x - p1.x
        val rY = p2.y - p1.y
        val sX = q2.x - q1.x
        val sY = q2.y - q1.y

        val denom = rX * sY - rY * sX
        if (abs(denom) < 1e-4f) return null // Parallel or collinear

        val qpX = q1.x - p1.x
        val qpY = q1.y - p1.y
        val t = (qpX * sY - qpY * sX) / denom
        val u = (qpX * rY - qpY * rX) / denom

        // Strict interior crossing check so tangent corners don't falsely register as bridges
        val margin = 0.04f
        if (t in margin..(1f - margin) && u in margin..(1f - margin)) {
            return FloatPoint(
                x = p1.x + t * rX,
                y = p1.y + t * rY,
            )
        }
        return null
    }

    fun computePolylineLength(points: List<FloatPoint>): Float {
        if (points.size < 2) return 0f
        var total = 0f
        for (i in 0 until points.lastIndex) {
            total += hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
        }
        return total
    }

    /**
     * Samples a point and forward tangent angle at [distance] along [points] in the direction of travel.
     */
    fun samplePointAndTangent(
        points: List<FloatPoint>,
        distance: Float,
    ): SampledPolylinePoint? {
        if (points.size < 2) return null
        val total = computePolylineLength(points)
        if (total <= 1e-4f) return null
        val clamped = distance.coerceIn(0f, total)
        var accumulated = 0f
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            val segLen = hypot(b.x - a.x, b.y - a.y)
            if (segLen <= 1e-5f) continue
            if (accumulated + segLen >= clamped || i == points.lastIndex - 1) {
                val localFrac = ((clamped - accumulated) / segLen).coerceIn(0f, 1f)
                val pt = FloatPoint(
                    x = a.x + (b.x - a.x) * localFrac,
                    y = a.y + (b.y - a.y) * localFrac,
                )
                val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble()).toFloat()
                return SampledPolylinePoint(pt, angle)
            }
            accumulated += segLen
        }
        return null
    }

    fun parseColorInt(hex: String?, fallbackArgb: Int = 0xFFE65100.toInt()): Int {
        if (hex.isNullOrBlank()) return fallbackArgb
        val normalized = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
        return runCatching {
            val clean = normalized.removePrefix("#")
            when (clean.length) {
                6 -> (0xFF000000L or clean.toLong(16)).toInt()
                8 -> clean.toLong(16).toInt()
                else -> fallbackArgb
            }
        }.getOrDefault(fallbackArgb)
    }

    /**
     * Produces harmonious per-leg lane colors derived from the chosen base color so side-by-side
     * parallel legs and return passes remain distinctly legible while honoring the user's selected color.
     */
    fun deriveLanePaletteArgb(baseArgb: Int, legIndex: Int, totalLegs: Int): Int {
        if (totalLegs <= 1 || legIndex == 0) return baseArgb
        val a = (baseArgb ushr 24) and 0xFF
        val r = ((baseArgb ushr 16) and 0xFF) / 255f
        val g = ((baseArgb ushr 8) and 0xFF) / 255f
        val b = (baseArgb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val d = maxC - minC

        var hue = when {
            d < 1e-4f -> 0f
            maxC == r -> 60f * (((g - b) / d) % 6f)
            maxC == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }
        if (hue < 0f) hue += 360f
        val sat = if (maxC < 1e-4f) 0f else d / maxC
        val value = maxC

        // Shift hue & lightness moderately per leg for crisp parallel lane differentiation
        val hueOffset = ((legIndex % 5) * 26f) * (if (legIndex % 2 == 1) 1f else -0.7f)
        val newHue = ((hue + hueOffset) % 360f + 360f) % 360f
        val newSat = (sat * 0.92f).coerceIn(0.45f, 1f)
        val newVal = (if (legIndex % 2 == 1) value * 1.12f else value * 0.88f).coerceIn(0.55f, 1f)

        val c = newVal * newSat
        val x = c * (1f - abs((newHue / 60f) % 2f - 1f))
        val m = newVal - c
        val (rf, gf, bf) = when {
            newHue < 60f -> Triple(c, x, 0f)
            newHue < 120f -> Triple(x, c, 0f)
            newHue < 180f -> Triple(0f, c, x)
            newHue < 240f -> Triple(0f, x, c)
            newHue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val ir = (((rf + m) * 255f).toInt()).coerceIn(0, 255)
        val ig = (((gf + m) * 255f).toInt()).coerceIn(0, 255)
        val ib = (((bf + m) * 255f).toInt()).coerceIn(0, 255)
        return (a shl 24) or (ir shl 16) or (ig shl 8) or ib
    }
}
