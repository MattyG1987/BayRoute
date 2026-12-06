package com.example.routing

import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.data.model.StartZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class ZoneKind(
    val displayName: String,
    val defaultLabel: String,
    val defaultSubLabel: String,
) {
    RACK("Steel Rack", "RACK", "Aisle Bays"),
    WALL("Structural Wall", "WALL", "Solid Barrier"),
    COOLER("Walk-In Cooler", "COOLER", "Cold Storage"),
    FREEZER("Freezer Case", "FREEZER", "Frozen Bay"),
    BAKERY_DELI("Fresh / Prep Bay", "PREP", "Fresh Zone"),
    CHECKOUT("Checkout", "CHECKOUT", "Staging"),
    RETURNS_DESK("Service Desk", "RETURNS", "Desk"),
    FRONT_FENCE("Front Fence", "FENCE", "Display"),
    ACTION_ALLEY_PAD("Center Pad", "PAD", "Island"),
    WALL_BAY("Perimeter Wall", "WALL BAY", "Department"),
}

@Serializable
data class FloorZoneTypeDefinition(
    val id: String,
    val name: String,
    val baseKind: ZoneKind,
    val defaultLabel: String,
    val defaultSubLabel: String = "",
    val defaultWidth: Int = 2,
    val defaultHeight: Int = 5,
    val showEndcaps: Boolean = baseKind == ZoneKind.RACK,
    val blocksPath: Boolean = true,
    val customColorHex: String? = null,
)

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
    val orientation: ElementOrientation = ElementOrientation.AUTO,
    val showEndcaps: Boolean = kind == ZoneKind.RACK,
    val blocksPath: Boolean = true,
    val customColorHex: String? = null,
    val customTypeName: String? = null,
) {
    val widthCells: Int
        get() = (xEnd - xStart + 1).coerceAtLeast(1)

    val heightCells: Int
        get() = (yEnd - yStart + 1).coerceAtLeast(1)

    fun effectiveOrientation(): ElementOrientation {
        return when (orientation) {
            ElementOrientation.HORIZONTAL -> ElementOrientation.HORIZONTAL
            ElementOrientation.VERTICAL -> ElementOrientation.VERTICAL
            ElementOrientation.AUTO ->
                if (widthCells > heightCells) ElementOrientation.HORIZONTAL else ElementOrientation.VERTICAL
        }
    }
}

@Serializable
data class AisleLabelAnchor(
    val code: String,
    val title: String,
    val x: Float,
    val y: Float,
)

@Serializable
data class WarehouseFloorLayout(
    val gridWidth: Int = WarehouseFloorplan.GRID_WIDTH,
    val gridHeight: Int = WarehouseFloorplan.GRID_HEIGHT,
    val zones: List<WarehouseZoneBlock> = emptyList(),
    val aisleAnchors: List<AisleLabelAnchor> = emptyList(),
    val customZoneTypes: List<FloorZoneTypeDefinition> = emptyList(),
    val standardAisleTags: List<String> = emptyList(),
    val departments: List<FloorDepartmentDefinition> = emptyList(),
    val backgroundImagePath: String? = null,
    val backgroundOpacity: Float = 0.35f,
)

enum class FloorplanSizePreset(
    val title: String,
    val description: String,
    val gridWidth: Int,
    val gridHeight: Int,
) {
    STANDARD_PORTRAIT("26×32 Standard", "Balanced vertical warehouse grid", 26, 32),
    WIDE_CLUB("44×26 Wide Club", "Horizontal wide-aisle store layout", 44, 26),
    MEGA_FLOOR("56×36 Mega Club", "Large warehouse with multiple wings", 56, 36),
    NARROW_DEEP("20×42 Deep Corridor", "Long narrow warehouse or backroom", 20, 42),
    COMPACT_SQUARE("20×24 Compact", "Smaller express depot footprint", 20, 24),
}

object WarehouseFloorplan {
    const val GRID_WIDTH = 26
    const val GRID_HEIGHT = 32
    const val MIN_GRID_SIZE = 10
    const val MAX_GRID_SIZE = 80

    private val layoutJsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val blankLayout: WarehouseFloorLayout = WarehouseFloorLayout(
        gridWidth = GRID_WIDTH,
        gridHeight = GRID_HEIGHT,
        zones = emptyList(),
        aisleAnchors = emptyList(),
        customZoneTypes = emptyList(),
        standardAisleTags = emptyList(),
        departments = emptyList(),
    )

    fun createEmptyLayout(
        width: Int = GRID_WIDTH,
        height: Int = GRID_HEIGHT,
        preserveMetadataFrom: WarehouseFloorLayout? = null,
    ): WarehouseFloorLayout {
        val w = width.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
        val h = height.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
        return WarehouseFloorLayout(
            gridWidth = w,
            gridHeight = h,
            zones = emptyList(),
            aisleAnchors = emptyList(),
            customZoneTypes = preserveMetadataFrom?.customZoneTypes ?: emptyList(),
            standardAisleTags = preserveMetadataFrom?.standardAisleTags ?: emptyList(),
            departments = preserveMetadataFrom?.departments ?: emptyList(),
            backgroundImagePath = preserveMetadataFrom?.backgroundImagePath,
            backgroundOpacity = preserveMetadataFrom?.backgroundOpacity ?: 0.35f,
        )
    }

    fun resizeLayout(layout: WarehouseFloorLayout, newWidth: Int, newHeight: Int): WarehouseFloorLayout {
        val w = newWidth.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
        val h = newHeight.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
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

    fun scaleLayout(source: WarehouseFloorLayout, targetW: Int, targetH: Int): WarehouseFloorLayout {
        val w = targetW.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
        val h = targetH.coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE)
        val sx = w.toFloat() / source.gridWidth.coerceAtLeast(1).toFloat()
        val sy = h.toFloat() / source.gridHeight.coerceAtLeast(1).toFloat()
        val scaledZones = source.zones.map { z ->
            val xs = (z.xStart * sx).roundToInt().coerceIn(1, w - 2)
            val ys = (z.yStart * sy).roundToInt().coerceIn(1, h - 2)
            val xe = (z.xEnd * sx).roundToInt().coerceIn(xs, w - 2)
            val ye = (z.yEnd * sy).roundToInt().coerceIn(ys, h - 2)
            z.copy(xStart = xs, yStart = ys, xEnd = xe, yEnd = ye)
        }
        val scaledAnchors = source.aisleAnchors.map { a ->
            a.copy(
                x = (a.x * sx).coerceIn(1f, (w - 2).toFloat()),
                y = (a.y * sy).coerceIn(1f, (h - 2).toFloat()),
            )
        }
        return source.copy(
            gridWidth = w,
            gridHeight = h,
            zones = scaledZones,
            aisleAnchors = scaledAnchors,
        )
    }

    fun encodeLayout(layout: WarehouseFloorLayout): String {
        return layoutJsonCodec.encodeToString(WarehouseFloorLayout.serializer(), layout)
    }

    fun decodeLayout(raw: String): WarehouseFloorLayout {
        if (raw.isBlank()) return blankLayout
        return runCatching {
            layoutJsonCodec.decodeFromString(WarehouseFloorLayout.serializer(), raw)
        }.getOrDefault(blankLayout)
    }

    fun isWalkable(layout: WarehouseFloorLayout, x: Int, y: Int): Boolean {
        if (x <= 0 || x >= layout.gridWidth - 1 || y <= 0 || y >= layout.gridHeight - 1) return false
        return layout.zones.none { block ->
            block.blocksPath && x in block.xStart..block.xEnd && y in block.yStart..block.yEnd
        }
    }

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
        return GridPoint((layout.gridWidth / 2).coerceAtLeast(1), (layout.gridHeight / 2).coerceAtLeast(1))
    }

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
            x = (startZone.relativeX * layout.gridWidth).roundToInt(),
            y = (startZone.relativeY * layout.gridHeight).roundToInt(),
        )
        return nearestWalkable(layout, zoneTarget ?: fallback)
    }

    fun availableAislesFor(layout: WarehouseFloorLayout): List<String> {
        val dynamic = LinkedHashSet<String>()
        layout.standardAisleTags.forEach { tag ->
            val trimmed = tag.trim()
            if (trimmed.isNotEmpty()) dynamic.add(trimmed)
        }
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
                ZoneKind.WALL -> Unit
                ZoneKind.CHECKOUT, ZoneKind.RETURNS_DESK -> Unit
                else -> {
                    if (zone.label.isNotBlank()) dynamic.add(zone.label.trim())
                }
            }
        }
        return dynamic.toList()
    }

    fun availableDepartmentsFor(layout: WarehouseFloorLayout): List<FloorDepartmentDefinition> {
        return layout.departments
    }

    fun zoneTypesFor(layout: WarehouseFloorLayout): List<FloorZoneTypeDefinition> {
        if (layout.customZoneTypes.isNotEmpty()) return layout.customZoneTypes
        return ZoneKind.entries.map { kind ->
            FloorZoneTypeDefinition(
                id = kind.name.lowercase(),
                name = kind.displayName,
                baseKind = kind,
                defaultLabel = kind.defaultLabel,
                defaultSubLabel = kind.defaultSubLabel,
                defaultWidth = when (kind) {
                    ZoneKind.RACK -> 2
                    ZoneKind.WALL -> 6
                    ZoneKind.CHECKOUT -> 8
                    ZoneKind.ACTION_ALLEY_PAD -> 1
                    else -> 5
                },
                defaultHeight = when (kind) {
                    ZoneKind.RACK -> 6
                    ZoneKind.WALL -> 1
                    ZoneKind.ACTION_ALLEY_PAD -> 1
                    else -> 2
                },
                showEndcaps = kind == ZoneKind.RACK,
                blocksPath = true,
            )
        }
    }

    fun suggestCoordinates(
        layout: WarehouseFloorLayout,
        aisle: String,
        positionType: PositionType,
        departmentName: String = "",
    ): GridPoint {
        val normalized = aisle.trim().lowercase()
        val deptNorm = departmentName.trim().lowercase()

        // 1. Match aisle anchor in the current floorplan layout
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
            // Find closest rack to this aisle anchor so endcap coordinates adapt cleanly to horizontal OR vertical racks
            val nearestRack = layout.zones
                .filter { it.kind == ZoneKind.RACK }
                .minByOrNull { rack ->
                    val cx = (rack.xStart + rack.xEnd) / 2f
                    val cy = (rack.yStart + rack.yEnd) / 2f
                    abs(cx - matchingAnchor.x) + abs(cy - matchingAnchor.y)
                }

            if (nearestRack != null) {
                val isHorizontal = nearestRack.effectiveOrientation() == ElementOrientation.HORIZONTAL
                val midX = (nearestRack.xStart + nearestRack.xEnd) / 2
                val midY = (nearestRack.yStart + nearestRack.yEnd) / 2
                val target = if (isHorizontal) {
                    when (positionType) {
                        PositionType.LEFT_ENDCAP, PositionType.BACK_ENDCAP ->
                            GridPoint((nearestRack.xStart - 1).coerceAtLeast(1), midY)
                        PositionType.RIGHT_ENDCAP, PositionType.FRONT_ENDCAP ->
                            GridPoint((nearestRack.xEnd + 1).coerceAtMost(layout.gridWidth - 2), midY)
                        else -> GridPoint(matchingAnchor.x.roundToInt(), matchingAnchor.y.roundToInt())
                    }
                } else {
                    when (positionType) {
                        PositionType.FRONT_ENDCAP, PositionType.RIGHT_ENDCAP ->
                            GridPoint(midX, (nearestRack.yEnd + 1).coerceAtMost(layout.gridHeight - 2))
                        PositionType.BACK_ENDCAP, PositionType.LEFT_ENDCAP ->
                            GridPoint(midX, (nearestRack.yStart - 1).coerceAtLeast(1))
                        else -> GridPoint(matchingAnchor.x.roundToInt(), matchingAnchor.y.roundToInt())
                    }
                }
                return nearestWalkable(layout, target)
            }

            val baseX = matchingAnchor.x.roundToInt()
            val baseY = when (positionType) {
                PositionType.FRONT_ENDCAP -> matchingAnchor.y.roundToInt() + 3
                PositionType.BACK_ENDCAP -> matchingAnchor.y.roundToInt() - 3
                else -> matchingAnchor.y.roundToInt()
            }
            return nearestWalkable(layout, GridPoint(baseX, baseY))
        }

        // 2. Match zone block by type/label/sublabel/department hint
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
                (aisle.isNotBlank() && (
                    it.label.equals(aisle.trim(), ignoreCase = true) ||
                        it.subLabel.equals(aisle.trim(), ignoreCase = true) ||
                        it.label.lowercase().contains(normalized) ||
                        it.subLabel.lowercase().contains(normalized)
                    )) ||
                    (deptNorm.isNotEmpty() && (
                        it.label.lowercase().contains(deptNorm) ||
                            it.subLabel.lowercase().contains(deptNorm)
                        ))
            }
        }
        if (matchingZone != null) {
            val isHorizontal = matchingZone.effectiveOrientation() == ElementOrientation.HORIZONTAL
            val cx = (matchingZone.xStart + matchingZone.xEnd) / 2
            val cy = (matchingZone.yStart + matchingZone.yEnd) / 2
            val target = when (positionType) {
                PositionType.LEFT_ENDCAP -> GridPoint((matchingZone.xStart - 1).coerceAtLeast(1), cy)
                PositionType.RIGHT_ENDCAP -> GridPoint((matchingZone.xEnd + 1).coerceAtMost(layout.gridWidth - 2), cy)
                PositionType.BACK_ENDCAP -> if (isHorizontal) {
                    GridPoint((matchingZone.xStart - 1).coerceAtLeast(1), cy)
                } else {
                    GridPoint(cx, (matchingZone.yStart - 1).coerceAtLeast(1))
                }
                PositionType.FRONT_ENDCAP -> if (isHorizontal) {
                    GridPoint((matchingZone.xEnd + 1).coerceAtMost(layout.gridWidth - 2), cy)
                } else {
                    GridPoint(cx, (matchingZone.yEnd + 1).coerceAtMost(layout.gridHeight - 2))
                }
                else -> if (matchingZone.yEnd < layout.gridHeight / 2) {
                    GridPoint(cx, matchingZone.yEnd + 1)
                } else {
                    GridPoint(cx, matchingZone.yStart - 1)
                }
            }
            return nearestWalkable(layout, target)
        }

        // 3. Generic fallback: center walkable area of this floorplan (zero hardcoded club layout)
        return nearestWalkable(
            layout,
            GridPoint(
                x = (layout.gridWidth / 2).coerceAtLeast(1),
                y = (layout.gridHeight / 2).coerceAtLeast(1),
            ),
        )
    }
}
