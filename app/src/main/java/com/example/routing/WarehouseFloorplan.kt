package com.example.routing

import com.example.data.model.Department
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.data.model.StartZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
enum class ZoneKind(
    val displayName: String,
    val defaultLabel: String,
    val defaultSubLabel: String,
) {
    RACK("Steel Rack", "RACK", "Aisle Bays"),
    COOLER("Walk-In Cooler", "WALK-IN COOLER", "Produce & Dairy"),
    FREEZER("Freezer Case", "FREEZER CASES", "Frozen Foods"),
    BAKERY_DELI("Bakery & Deli", "BAKERY & DELI", "Fresh Prep & Meat"),
    CHECKOUT("Checkout", "CHECKOUT REGISTERS", "Cart Staging"),
    RETURNS_DESK("Returns Desk", "RETURNS", "Service Desk"),
    FRONT_FENCE("Front Fence", "FRONT FENCE", "Seasonal Impulse"),
    ACTION_ALLEY_PAD("Action Alley Pad", "AA-PAD", "Center Alley"),
    WALL_BAY("Perimeter Wall", "WALL BAY", "Department Wall"),
}

@Serializable
data class WarehouseZoneBlock(
    val id: String,
    val label: String,
    val subLabel: String,
    val xStart: Int,
    val yStart: Int,
    val xEnd: Int,
    val yEnd: Int,
    val kind: ZoneKind,
)

@Serializable
data class AisleLabelAnchor(
    val code: String,
    val title: String,
    val x: Float,
    val y: Float,
)

@Serializable
data class WarehouseFloorLayout(
    val gridWidth: Int = 26,
    val gridHeight: Int = 32,
    val zones: List<WarehouseZoneBlock>,
    val aisleAnchors: List<AisleLabelAnchor>,
)

enum class FloorplanTemplate(
    val title: String,
    val description: String,
    val gridWidth: Int,
    val gridHeight: Int,
) {
    FULL_CLUB("Standard Club (26×32)", "12 numbered aisles, cooler, freezer, bakery, action alley & front end", 26, 32),
    COMPACT_EXPRESS("Compact Express (20×24)", "6 numbered aisles, cooler, freezer & compact checkout staging", 20, 24),
    BLANK_FLOOR("Blank Warehouse Grid", "Open floor perimeter with checkout & returns desk ready to customize", 26, 32),
}

object WarehouseFloorplan {
    const val GRID_WIDTH = 26
    const val GRID_HEIGHT = 32

    private val layoutJsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val zoneBlocks: List<WarehouseZoneBlock> = listOf(
        // Top Perimeter
        WarehouseZoneBlock("cooler", "WALK-IN COOLER", "Produce & Dairy", 1, 1, 8, 3, ZoneKind.COOLER),
        WarehouseZoneBlock("bakery", "BAKERY & DELI", "Fresh Prep & Meat", 9, 1, 16, 3, ZoneKind.BAKERY_DELI),
        WarehouseZoneBlock("freezer", "FREEZER CASES", "Frozen Foods", 17, 1, 24, 3, ZoneKind.FREEZER),

        // Back Section Steel Racks (Y = 7..13) -> Aisles 7..12
        WarehouseZoneBlock("rack_b1", "RACK B1", "A7 / A8", 3, 7, 4, 13, ZoneKind.RACK),
        WarehouseZoneBlock("rack_b2", "RACK B2", "A8 / A9", 7, 7, 8, 13, ZoneKind.RACK),
        WarehouseZoneBlock("rack_b3", "RACK B3", "A9 / A10", 11, 7, 12, 13, ZoneKind.RACK),
        WarehouseZoneBlock("rack_b4", "RACK B4", "A10 / A11", 15, 7, 16, 13, ZoneKind.RACK),
        WarehouseZoneBlock("rack_b5", "RACK B5", "A11 / A12", 19, 7, 20, 13, ZoneKind.RACK),
        WarehouseZoneBlock("wall_elec", "ELECTRONICS", "Lockup & Office", 23, 7, 24, 13, ZoneKind.WALL_BAY),

        // Center Action Alley Pallet Displays (Y = 16)
        WarehouseZoneBlock("pad_west", "AA-W", "Action Alley", 6, 16, 6, 16, ZoneKind.ACTION_ALLEY_PAD),
        WarehouseZoneBlock("pad_mid", "AA-C", "Action Alley", 12, 16, 12, 16, ZoneKind.ACTION_ALLEY_PAD),
        WarehouseZoneBlock("pad_east", "AA-E", "Action Alley", 18, 16, 18, 16, ZoneKind.ACTION_ALLEY_PAD),

        // Front Section Steel Racks (Y = 19..25) -> Aisles 1..6
        WarehouseZoneBlock("rack_f1", "RACK F1", "A1 / A2", 3, 19, 4, 25, ZoneKind.RACK),
        WarehouseZoneBlock("rack_f2", "RACK F2", "A2 / A3", 7, 19, 8, 25, ZoneKind.RACK),
        WarehouseZoneBlock("rack_f3", "RACK F3", "A3 / A4", 11, 19, 12, 25, ZoneKind.RACK),
        WarehouseZoneBlock("rack_f4", "RACK F4", "A4 / A5", 15, 19, 16, 25, ZoneKind.RACK),
        WarehouseZoneBlock("rack_f5", "RACK F5", "A5 / A6", 19, 19, 20, 25, ZoneKind.RACK),
        WarehouseZoneBlock("wall_seas", "SEASONAL", "Patio & Garden", 23, 19, 24, 25, ZoneKind.WALL_BAY),

        // Front End (Y = 29..30)
        WarehouseZoneBlock("returns", "RETURNS", "Service Desk", 1, 29, 3, 30, ZoneKind.RETURNS_DESK),
        WarehouseZoneBlock("checkout", "CHECKOUT REGISTERS", "6-Wheel Cart Staging", 5, 29, 17, 30, ZoneKind.CHECKOUT),
        WarehouseZoneBlock("fence", "FRONT FENCE", "Seasonal Impulse", 19, 29, 24, 30, ZoneKind.FRONT_FENCE),
    )

    val aisleAnchors: List<AisleLabelAnchor> = listOf(
        AisleLabelAnchor("A1", "Apparel", 1.5f, 22.0f),
        AisleLabelAnchor("A2", "HBC", 5.5f, 22.0f),
        AisleLabelAnchor("A3", "Snacks", 9.5f, 22.0f),
        AisleLabelAnchor("A4", "Grocery", 13.5f, 22.0f),
        AisleLabelAnchor("A5", "Bev", 17.5f, 22.0f),
        AisleLabelAnchor("A6", "Seasonal", 21.5f, 22.0f),
        AisleLabelAnchor("A7", "Home", 1.5f, 10.0f),
        AisleLabelAnchor("A8", "Paper", 5.5f, 10.0f),
        AisleLabelAnchor("A9", "Clean", 9.5f, 10.0f),
        AisleLabelAnchor("A10", "Hardlines", 13.5f, 10.0f),
        AisleLabelAnchor("A11", "Auto", 17.5f, 10.0f),
        AisleLabelAnchor("A12", "Elec", 21.5f, 10.0f),
    )

    val defaultLayout: WarehouseFloorLayout = WarehouseFloorLayout(
        gridWidth = GRID_WIDTH,
        gridHeight = GRID_HEIGHT,
        zones = zoneBlocks,
        aisleAnchors = aisleAnchors,
    )

    fun createLayoutFromTemplate(
        template: FloorplanTemplate,
        width: Int = template.gridWidth,
        height: Int = template.gridHeight,
    ): WarehouseFloorLayout {
        val safeW = width.coerceIn(14, 40)
        val safeH = height.coerceIn(16, 44)
        return when (template) {
            FloorplanTemplate.FULL_CLUB -> {
                if (safeW == GRID_WIDTH && safeH == GRID_HEIGHT) {
                    defaultLayout
                } else {
                    scaleLayout(defaultLayout, safeW, safeH)
                }
            }
            FloorplanTemplate.COMPACT_EXPRESS -> createCompactLayout(safeW, safeH)
            FloorplanTemplate.BLANK_FLOOR -> createBlankLayout(safeW, safeH)
        }
    }

    fun createCompactLayout(width: Int = 20, height: Int = 24): WarehouseFloorLayout {
        val w = width.coerceIn(16, 36)
        val h = height.coerceIn(18, 40)
        val bottomY = h - 3
        val zones = listOf(
            WarehouseZoneBlock("c_cooler", "WALK-IN COOLER", "Dairy & Produce", 1, 1, 8, 3, ZoneKind.COOLER),
            WarehouseZoneBlock("c_bakery", "FRESH DELI", "Grab & Go", 9, 1, 13, 3, ZoneKind.BAKERY_DELI),
            WarehouseZoneBlock("c_freezer", "FREEZER", "Frozen", 14, 1, w - 2, 3, ZoneKind.FREEZER),
            WarehouseZoneBlock("c_rack1", "RACK 1", "A1 / A2", 3, 7, 4, 13, ZoneKind.RACK),
            WarehouseZoneBlock("c_rack2", "RACK 2", "A2 / A3", 7, 7, 8, 13, ZoneKind.RACK),
            WarehouseZoneBlock("c_rack3", "RACK 3", "A3 / A4", 11, 7, 12, 13, ZoneKind.RACK),
            WarehouseZoneBlock("c_rack4", "RACK 4", "A4 / A5", 15, 7, 16, 13, ZoneKind.RACK),
            WarehouseZoneBlock("c_pad1", "AA-W", "Center Display", 5, 16, 5, 16, ZoneKind.ACTION_ALLEY_PAD),
            WarehouseZoneBlock("c_pad2", "AA-E", "Center Display", 13, 16, 13, 16, ZoneKind.ACTION_ALLEY_PAD),
            WarehouseZoneBlock("c_returns", "RETURNS", "Service", 1, bottomY, 3, bottomY + 1, ZoneKind.RETURNS_DESK),
            WarehouseZoneBlock("c_checkout", "CHECKOUT", "Registers", 5, bottomY, (w - 6).coerceAtLeast(8), bottomY + 1, ZoneKind.CHECKOUT),
            WarehouseZoneBlock("c_fence", "FENCE", "Impulse", (w - 4).coerceAtLeast(10), bottomY, w - 2, bottomY + 1, ZoneKind.FRONT_FENCE),
        )
        val anchors = listOf(
            AisleLabelAnchor("A1", "Snacks", 1.5f, 10.0f),
            AisleLabelAnchor("A2", "Grocery", 5.5f, 10.0f),
            AisleLabelAnchor("A3", "Bev", 9.5f, 10.0f),
            AisleLabelAnchor("A4", "Paper", 13.5f, 10.0f),
            AisleLabelAnchor("A5", "Home", 17.5f, 10.0f),
        )
        return WarehouseFloorLayout(
            gridWidth = w,
            gridHeight = h,
            zones = zones,
            aisleAnchors = anchors,
        )
    }

    fun createBlankLayout(width: Int = GRID_WIDTH, height: Int = GRID_HEIGHT): WarehouseFloorLayout {
        val w = width.coerceIn(14, 40)
        val h = height.coerceIn(16, 44)
        val bottomY = h - 3
        return WarehouseFloorLayout(
            gridWidth = w,
            gridHeight = h,
            zones = listOf(
                WarehouseZoneBlock("b_returns", "RETURNS", "Service Desk", 1, bottomY, 3, bottomY + 1, ZoneKind.RETURNS_DESK),
                WarehouseZoneBlock("b_checkout", "CHECKOUT", "Cart Staging", 5, bottomY, (w / 2 + 3).coerceAtMost(w - 2), bottomY + 1, ZoneKind.CHECKOUT),
            ),
            aisleAnchors = emptyList(),
        )
    }

    fun resizeLayout(layout: WarehouseFloorLayout, newWidth: Int, newHeight: Int): WarehouseFloorLayout {
        val w = newWidth.coerceIn(14, 40)
        val h = newHeight.coerceIn(16, 44)
        val clampedZones = layout.zones.mapNotNull { z ->
            val xs = z.xStart.coerceIn(1, w - 2)
            val ys = z.yStart.coerceIn(1, h - 2)
            val xe = z.xEnd.coerceIn(xs, w - 2)
            val ye = z.yEnd.coerceIn(ys, h - 2)
            if (xs <= xe && ys <= ye) z.copy(xStart = xs, yStart = ys, xEnd = xe, yEnd = ye) else null
        }
        val clampedAnchors = layout.aisleAnchors.map { a ->
            a.copy(
                x = a.x.coerceIn(1f, (w - 2).toFloat()),
                y = a.y.coerceIn(1f, (h - 2).toFloat()),
            )
        }
        return layout.copy(
            gridWidth = w,
            gridHeight = h,
            zones = clampedZones,
            aisleAnchors = clampedAnchors,
        )
    }

    private fun scaleLayout(source: WarehouseFloorLayout, targetW: Int, targetH: Int): WarehouseFloorLayout {
        val sx = targetW.toFloat() / source.gridWidth.toFloat()
        val sy = targetH.toFloat() / source.gridHeight.toFloat()
        val scaledZones = source.zones.map { z ->
            val xs = (z.xStart * sx).roundToInt().coerceIn(1, targetW - 2)
            val ys = (z.yStart * sy).roundToInt().coerceIn(1, targetH - 2)
            val xe = (z.xEnd * sx).roundToInt().coerceIn(xs, targetW - 2)
            val ye = (z.yEnd * sy).roundToInt().coerceIn(ys, targetH - 2)
            z.copy(xStart = xs, yStart = ys, xEnd = xe, yEnd = ye)
        }
        val scaledAnchors = source.aisleAnchors.map { a ->
            a.copy(
                x = (a.x * sx).coerceIn(1f, (targetW - 2).toFloat()),
                y = (a.y * sy).coerceIn(1f, (targetH - 2).toFloat()),
            )
        }
        return WarehouseFloorLayout(targetW, targetH, scaledZones, scaledAnchors)
    }

    fun encodeLayout(layout: WarehouseFloorLayout): String {
        return layoutJsonCodec.encodeToString(WarehouseFloorLayout.serializer(), layout)
    }

    fun decodeLayout(raw: String): WarehouseFloorLayout {
        if (raw.isBlank()) return defaultLayout
        return runCatching {
            layoutJsonCodec.decodeFromString(WarehouseFloorLayout.serializer(), raw)
        }.getOrDefault(defaultLayout)
    }

    fun isWalkable(layout: WarehouseFloorLayout, x: Int, y: Int): Boolean {
        if (x <= 0 || x >= layout.gridWidth - 1 || y <= 0 || y >= layout.gridHeight - 1) return false
        return layout.zones.none { block ->
            x in block.xStart..block.xEnd && y in block.yStart..block.yEnd
        }
    }

    fun isWalkable(x: Int, y: Int): Boolean = isWalkable(defaultLayout, x, y)

    fun nearestWalkable(layout: WarehouseFloorLayout, target: GridPoint): GridPoint {
        val clamped = GridPoint(
            x = target.x.coerceIn(1, (layout.gridWidth - 2).coerceAtLeast(1)),
            y = target.y.coerceIn(1, (layout.gridHeight - 2).coerceAtLeast(1)),
        )
        if (isWalkable(layout, clamped.x, clamped.y)) return clamped
        val maxRadius = maxOf(layout.gridWidth, layout.gridHeight)
        for (radius in 1..maxRadius) {
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    val nx = clamped.x + dx
                    val ny = clamped.y + dy
                    if (isWalkable(layout, nx, ny)) return GridPoint(nx, ny)
                }
            }
        }
        return GridPoint(layout.gridWidth / 2, (layout.gridHeight - 4).coerceAtLeast(1))
    }

    fun nearestWalkable(target: GridPoint): GridPoint = nearestWalkable(defaultLayout, target)

    fun resolveStartPoint(layout: WarehouseFloorLayout, startZone: StartZone): GridPoint {
        val zoneTarget = when (startZone) {
            StartZone.FRONT_REGISTERS -> {
                layout.zones.firstOrNull { it.kind == ZoneKind.CHECKOUT }?.let {
                    GridPoint((it.xStart + it.xEnd) / 2, (it.yStart - 1).coerceAtLeast(1))
                }
            }
            StartZone.RETURNS_DESK -> {
                layout.zones.firstOrNull { it.kind == ZoneKind.RETURNS_DESK }?.let {
                    GridPoint((it.xStart + it.xEnd) / 2, (it.yStart - 1).coerceAtLeast(1))
                }
            }
            StartZone.CENTER_ACTION_ALLEY -> {
                layout.zones.firstOrNull { it.kind == ZoneKind.ACTION_ALLEY_PAD }?.let {
                    GridPoint(it.xStart, (it.yStart - 1).coerceAtLeast(1))
                }
            }
            StartZone.COOLER_CORNER -> {
                layout.zones.firstOrNull { it.kind == ZoneKind.COOLER }?.let {
                    GridPoint((it.xStart + it.xEnd) / 2, (it.yEnd + 1).coerceAtMost(layout.gridHeight - 2))
                }
            }
            StartZone.BACK_RECEIVING -> null
        }

        val fallback = GridPoint(
            x = ((startZone.gridX.toFloat() / GRID_WIDTH) * layout.gridWidth).roundToInt(),
            y = ((startZone.gridY.toFloat() / GRID_HEIGHT) * layout.gridHeight).roundToInt(),
        )
        return nearestWalkable(layout, zoneTarget ?: fallback)
    }

    val availableAisles: List<String> = listOf(
        "Aisle 1",
        "Aisle 2",
        "Aisle 3",
        "Aisle 4",
        "Aisle 5",
        "Aisle 6",
        "Aisle 7",
        "Aisle 8",
        "Aisle 9",
        "Aisle 10",
        "Aisle 11",
        "Aisle 12",
        "Cooler 1",
        "Cooler 2",
        "Freezer 1",
        "Freezer 2",
        "Bakery Wall",
        "Center Alley",
        "Front Fence",
    )

    fun availableAislesFor(layout: WarehouseFloorLayout): List<String> {
        val dynamic = LinkedHashSet<String>()
        layout.aisleAnchors.forEach { anchor ->
            val code = anchor.code.trim()
            if (code.startsWith("A", ignoreCase = true) && code.drop(1).all { it.isDigit() } && code.length > 1) {
                dynamic.add("Aisle ${code.drop(1)}")
            } else if (code.isNotEmpty()) {
                dynamic.add(code)
            }
        }
        layout.zones.forEach { zone ->
            when (zone.kind) {
                ZoneKind.COOLER -> {
                    dynamic.add("Cooler 1")
                    if (zone.label.isNotBlank()) dynamic.add(zone.label)
                }
                ZoneKind.FREEZER -> {
                    dynamic.add("Freezer 1")
                    if (zone.label.isNotBlank()) dynamic.add(zone.label)
                }
                ZoneKind.BAKERY_DELI -> dynamic.add("Bakery Wall")
                ZoneKind.ACTION_ALLEY_PAD -> dynamic.add("Center Alley")
                ZoneKind.FRONT_FENCE -> dynamic.add("Front Fence")
                ZoneKind.WALL_BAY -> if (zone.label.isNotBlank()) dynamic.add(zone.label)
                else -> Unit
            }
        }
        availableAisles.forEach { dynamic.add(it) }
        return dynamic.toList()
    }

    fun suggestCoordinates(
        aisle: String,
        positionType: PositionType,
        department: Department,
    ): GridPoint = suggestCoordinates(defaultLayout, aisle, positionType, department)

    fun suggestCoordinates(
        layout: WarehouseFloorLayout,
        aisle: String,
        positionType: PositionType,
        department: Department,
    ): GridPoint {
        val normalized = aisle.trim().lowercase()

        // 1. Check custom aisle anchors inside the map layout first
        val matchingAnchor = layout.aisleAnchors.firstOrNull { anchor ->
            val codeNorm = anchor.code.trim().lowercase()
            val num = Regex("\\d+").find(normalized)?.value
            codeNorm == normalized ||
                (num != null && (codeNorm == "a$num" || codeNorm == num)) ||
                anchor.title.trim().lowercase() == normalized
        }
        if (matchingAnchor != null &&
            positionType != PositionType.WALK_IN_COOLER &&
            positionType != PositionType.FREEZER_CASE &&
            positionType != PositionType.FRONT_END_FENCE
        ) {
            val baseX = matchingAnchor.x.roundToInt()
            val baseY = when (positionType) {
                PositionType.FRONT_ENDCAP -> matchingAnchor.y.roundToInt() + 4
                PositionType.BACK_ENDCAP -> matchingAnchor.y.roundToInt() - 4
                else -> matchingAnchor.y.roundToInt()
            }
            return nearestWalkable(layout, GridPoint(baseX, baseY))
        }

        // 2. Check custom zone blocks in this layout (Cooler, Freezer, Bakery, Fence, Action Alley, Wall)
        val matchingZone = when {
            normalized.contains("cooler") || positionType == PositionType.WALK_IN_COOLER ->
                layout.zones.firstOrNull { it.kind == ZoneKind.COOLER }
            normalized.contains("freezer") || positionType == PositionType.FREEZER_CASE ->
                layout.zones.firstOrNull { it.kind == ZoneKind.FREEZER }
            normalized.contains("bakery") || normalized.contains("deli") || normalized.contains("meat") ->
                layout.zones.firstOrNull { it.kind == ZoneKind.BAKERY_DELI }
            normalized.contains("fence") || positionType == PositionType.FRONT_END_FENCE ->
                layout.zones.firstOrNull { it.kind == ZoneKind.FRONT_FENCE }
            normalized.contains("alley") || positionType == PositionType.CENTER_ACTION_ALLEY ->
                layout.zones.firstOrNull { it.kind == ZoneKind.ACTION_ALLEY_PAD }
            else -> layout.zones.firstOrNull {
                it.label.equals(aisle.trim(), ignoreCase = true) ||
                    it.subLabel.equals(aisle.trim(), ignoreCase = true)
            }
        }
        if (matchingZone != null) {
            val cx = (matchingZone.xStart + matchingZone.xEnd) / 2
            val cy = if (matchingZone.yEnd < layout.gridHeight / 2) {
                matchingZone.yEnd + 1
            } else {
                matchingZone.yStart - 1
            }
            return nearestWalkable(layout, GridPoint(cx, cy))
        }

        // 3. Fallback standard aisle mapping (scaled if map grid dimensions differ)
        val rawDefault = when {
            normalized.contains("cooler") || positionType == PositionType.WALK_IN_COOLER -> {
                if (normalized.contains("2")) GridPoint(6, 4) else GridPoint(3, 4)
            }
            normalized.contains("freezer") || positionType == PositionType.FREEZER_CASE -> {
                if (normalized.contains("2") || normalized.contains("3")) GridPoint(22, 4) else GridPoint(18, 4)
            }
            normalized.contains("bakery") || normalized.contains("deli") || normalized.contains("meat") -> {
                GridPoint(12, 4)
            }
            normalized.contains("fence") || positionType == PositionType.FRONT_END_FENCE -> {
                GridPoint(21, 28)
            }
            normalized.contains("alley") || positionType == PositionType.CENTER_ACTION_ALLEY -> {
                when (department) {
                    Department.APPAREL_HOME, Department.HEALTH_BEAUTY -> GridPoint(6, 15)
                    Department.ELECTRONICS, Department.SEASONAL_PATIO, Department.HARDLINES_AUTO -> GridPoint(18, 15)
                    else -> GridPoint(12, 15)
                }
            }
            else -> {
                val aisleNum = Regex("\\d+").find(normalized)?.value?.toIntOrNull()
                when (aisleNum) {
                    1 -> frontRackPoint(x = 2, rackCenterX = 3, positionType)
                    2 -> frontRackPoint(x = 6, rackCenterX = 7, positionType)
                    3 -> frontRackPoint(x = 10, rackCenterX = 11, positionType)
                    4 -> frontRackPoint(x = 14, rackCenterX = 15, positionType)
                    5 -> frontRackPoint(x = 18, rackCenterX = 19, positionType)
                    6 -> frontRackPoint(x = 22, rackCenterX = 22, positionType)
                    7 -> backRackPoint(x = 2, rackCenterX = 3, positionType)
                    8 -> backRackPoint(x = 6, rackCenterX = 7, positionType)
                    9 -> backRackPoint(x = 10, rackCenterX = 11, positionType)
                    10 -> backRackPoint(x = 14, rackCenterX = 15, positionType)
                    11 -> backRackPoint(x = 18, rackCenterX = 19, positionType)
                    12 -> backRackPoint(x = 22, rackCenterX = 22, positionType)
                    13, 14 -> backRackPoint(x = 10, rackCenterX = 11, positionType)
                    15, 16 -> backRackPoint(x = 18, rackCenterX = 19, positionType)
                    else -> when (department) {
                        Department.PRODUCE_COOLER -> GridPoint(4, 4)
                        Department.FREEZER -> GridPoint(20, 4)
                        Department.BAKERY_DELI -> GridPoint(12, 4)
                        Department.ELECTRONICS -> GridPoint(22, 10)
                        Department.SEASONAL_PATIO -> GridPoint(22, 22)
                        else -> GridPoint(14, 22)
                    }
                }
            }
        }
        val scaled = if (layout.gridWidth == GRID_WIDTH && layout.gridHeight == GRID_HEIGHT) {
            rawDefault
        } else {
            GridPoint(
                x = ((rawDefault.x.toFloat() / GRID_WIDTH) * layout.gridWidth).roundToInt(),
                y = ((rawDefault.y.toFloat() / GRID_HEIGHT) * layout.gridHeight).roundToInt(),
            )
        }
        return nearestWalkable(layout, scaled)
    }

    private fun frontRackPoint(x: Int, rackCenterX: Int, positionType: PositionType): GridPoint {
        return when (positionType) {
            PositionType.FRONT_ENDCAP -> GridPoint(rackCenterX, 26)
            PositionType.BACK_ENDCAP -> GridPoint(rackCenterX, 18)
            else -> GridPoint(x, 22)
        }
    }

    private fun backRackPoint(x: Int, rackCenterX: Int, positionType: PositionType): GridPoint {
        return when (positionType) {
            PositionType.FRONT_ENDCAP -> GridPoint(rackCenterX, 14)
            PositionType.BACK_ENDCAP -> GridPoint(rackCenterX, 6)
            else -> GridPoint(x, 10)
        }
    }
}
