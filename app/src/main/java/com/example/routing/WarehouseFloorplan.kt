package com.example.routing

import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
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
    val startLocations: List<FloorStartLocation> = emptyList(),
    val defaultStartLocationId: String? = null,
    val backgroundImagePath: String? = null,
    val backgroundOpacity: Float = 0.35f,
)

enum class StartOptionSource(val groupTitle: String) {
    SELECTED_POSITION("Selected on Floorplan"),
    SAVED_START("Saved Start Locations"),
    DEPARTMENT("Departments"),
    FLOOR_ELEMENT("Floorplan Elements"),
    DEFAULT_FALLBACK("Floorplan Origin"),
}

data class ResolvedStartOption(
    val id: String,
    val label: String,
    val detail: String,
    val point: GridPoint,
    val source: StartOptionSource,
    val linkedZoneId: String? = null,
    val linkedDepartmentId: String? = null,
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
        val clampedStarts = layout.startLocations.map { s ->
            s.copy(
                x = s.x.coerceIn(1, (w - 2).coerceAtLeast(1)),
                y = s.y.coerceIn(1, (h - 2).coerceAtLeast(1)),
            )
        }
        return layout.copy(
            gridWidth = w,
            gridHeight = h,
            zones = clampedZones,
            aisleAnchors = clampedAnchors,
            startLocations = clampedStarts,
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
        val scaledStarts = source.startLocations.map { s ->
            s.copy(
                x = (s.x * sx).roundToInt().coerceIn(1, (w - 2).coerceAtLeast(1)),
                y = (s.y * sy).roundToInt().coerceIn(1, (h - 2).coerceAtLeast(1)),
            )
        }
        return source.copy(
            gridWidth = w,
            gridHeight = h,
            zones = scaledZones,
            aisleAnchors = scaledAnchors,
            startLocations = scaledStarts,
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

    fun zoneWalkablePoint(layout: WarehouseFloorLayout, zone: WarehouseZoneBlock): GridPoint {
        val midX = (zone.xStart + zone.xEnd) / 2
        val midY = (zone.yStart + zone.yEnd) / 2
        if (!zone.blocksPath) {
            return nearestWalkable(layout, GridPoint(midX, midY))
        }
        val candidates = if (midY >= layout.gridHeight / 2) {
            listOf(
                GridPoint(midX, zone.yStart - 1),
                GridPoint(midX, zone.yEnd + 1),
                GridPoint(zone.xStart - 1, midY),
                GridPoint(zone.xEnd + 1, midY),
            )
        } else {
            listOf(
                GridPoint(midX, zone.yEnd + 1),
                GridPoint(midX, zone.yStart - 1),
                GridPoint(zone.xStart - 1, midY),
                GridPoint(zone.xEnd + 1, midY),
            )
        }
        candidates.firstOrNull { isWalkable(layout, it.x, it.y) }?.let { return it }
        return nearestWalkable(layout, GridPoint(midX, midY))
    }

    fun resolveStartOptions(
        layout: WarehouseFloorLayout,
        departments: List<FloorDepartmentDefinition> = layout.departments,
        selectedFloorPoint: GridPoint? = null,
        selectedZoneId: String? = null,
    ): List<ResolvedStartOption> {
        val options = ArrayList<ResolvedStartOption>()

        // 1. Currently selected floorplan element or tapped floor position
        val selectedZone = selectedZoneId?.let { id -> layout.zones.firstOrNull { it.id == id } }
        if (selectedZone != null) {
            val pt = zoneWalkablePoint(layout, selectedZone)
            val zoneName = selectedZone.label.ifBlank { selectedZone.kind.displayName }
            options += ResolvedStartOption(
                id = "selected:zone:${selectedZone.id}",
                label = "Selected: $zoneName",
                detail = "${selectedZone.kind.displayName} • (${pt.x}, ${pt.y})",
                point = pt,
                source = StartOptionSource.SELECTED_POSITION,
                linkedZoneId = selectedZone.id,
            )
        } else if (selectedFloorPoint != null) {
            val walkable = nearestWalkable(layout, selectedFloorPoint)
            val nearbyAnchor = layout.aisleAnchors.firstOrNull { anchor ->
                abs(anchor.x - selectedFloorPoint.x) <= 0.9f && abs(anchor.y - selectedFloorPoint.y) <= 0.9f
            }
            val posLabel = if (nearbyAnchor != null) {
                "Selected: ${nearbyAnchor.title.ifBlank { nearbyAnchor.code }} (${walkable.x}, ${walkable.y})"
            } else {
                "Selected Pos (${walkable.x}, ${walkable.y})"
            }
            options += ResolvedStartOption(
                id = "selected:pos:${walkable.x},${walkable.y}",
                label = posLabel,
                detail = "Tapped floorplan position (${walkable.x}, ${walkable.y})",
                point = walkable,
                source = StartOptionSource.SELECTED_POSITION,
            )
        }

        // 2. Saved editable start locations belonging to this floorplan
        layout.startLocations.forEach { start ->
            val walkable = nearestWalkable(layout, GridPoint(start.x, start.y))
            val isDefault = layout.defaultStartLocationId == start.id
            options += ResolvedStartOption(
                id = "saved:${start.id}",
                label = start.label,
                detail = "${if (isDefault) "Default • " else ""}(${walkable.x}, ${walkable.y})",
                point = walkable,
                source = StartOptionSource.SAVED_START,
                linkedZoneId = start.linkedZoneId,
                linkedDepartmentId = start.linkedDepartmentId,
            )
        }

        // 3. Synced custom departments from the floorplan & catalog
        val mergedDepts = if (departments.isNotEmpty()) departments else layout.departments
        mergedDepts.forEach { dept ->
            val pt = suggestCoordinates(
                layout = layout,
                aisle = dept.defaultAisleHint,
                positionType = PositionType.AISLE_SHELF,
                departmentName = dept.displayName,
            )
            options += ResolvedStartOption(
                id = "dept:${dept.id}",
                label = dept.displayName,
                detail = buildString {
                    append(dept.shortCode)
                    if (dept.defaultAisleHint.isNotBlank()) {
                        append(" • ")
                        append(dept.defaultAisleHint)
                    }
                    append(" (${pt.x}, ${pt.y})")
                },
                point = pt,
                source = StartOptionSource.DEPARTMENT,
                linkedDepartmentId = dept.id,
            )
        }

        // 4. Synced floorplan elements (zones & racks except structural barriers)
        layout.zones
            .filter { it.kind != ZoneKind.WALL }
            .forEach { zone ->
                val pt = zoneWalkablePoint(layout, zone)
                val zoneTitle = zone.label.ifBlank { zone.kind.displayName }
                options += ResolvedStartOption(
                    id = "zone:${zone.id}",
                    label = zoneTitle,
                    detail = buildString {
                        append(zone.customTypeName ?: zone.kind.displayName)
                        if (zone.subLabel.isNotBlank()) {
                            append(" • ")
                            append(zone.subLabel)
                        }
                        append(" (${pt.x}, ${pt.y})")
                    },
                    point = pt,
                    source = StartOptionSource.FLOOR_ELEMENT,
                    linkedZoneId = zone.id,
                )
            }

        // 5. Fallback if floorplan has no start locations, departments, or zones yet
        if (options.isEmpty()) {
            val center = nearestWalkable(
                layout,
                GridPoint((layout.gridWidth / 2).coerceAtLeast(1), (layout.gridHeight / 2).coerceAtLeast(1)),
            )
            options += ResolvedStartOption(
                id = "fallback:origin",
                label = "Floorplan Center",
                detail = "Default walkable origin (${center.x}, ${center.y})",
                point = center,
                source = StartOptionSource.DEFAULT_FALLBACK,
            )
        }

        return options
    }

    fun resolveActiveStartOption(
        layout: WarehouseFloorLayout,
        selectedStartId: String?,
        departments: List<FloorDepartmentDefinition> = layout.departments,
        selectedFloorPoint: GridPoint? = null,
        selectedZoneId: String? = null,
    ): ResolvedStartOption {
        val options = resolveStartOptions(
            layout = layout,
            departments = departments,
            selectedFloorPoint = selectedFloorPoint,
            selectedZoneId = selectedZoneId,
        )
        if (!selectedStartId.isNullOrBlank()) {
            options.firstOrNull { it.id == selectedStartId }?.let { return it }
            if (selectedStartId.startsWith("selected:pos:")) {
                val raw = selectedStartId.removePrefix("selected:pos:").split(",")
                val px = raw.getOrNull(0)?.toIntOrNull()
                val py = raw.getOrNull(1)?.toIntOrNull()
                if (px != null && py != null) {
                    val walkable = nearestWalkable(layout, GridPoint(px, py))
                    return ResolvedStartOption(
                        id = selectedStartId,
                        label = "Selected Pos (${walkable.x}, ${walkable.y})",
                        detail = "Custom floorplan position (${walkable.x}, ${walkable.y})",
                        point = walkable,
                        source = StartOptionSource.SELECTED_POSITION,
                    )
                }
            }
        }
        layout.defaultStartLocationId?.let { defId ->
            options.firstOrNull { it.id == "saved:$defId" }?.let { return it }
        }
        return options.firstOrNull { it.source == StartOptionSource.SAVED_START }
            ?: options.firstOrNull { it.source == StartOptionSource.FLOOR_ELEMENT }
            ?: options.firstOrNull { it.source == StartOptionSource.DEPARTMENT }
            ?: options.first()
    }

    fun suggestLabelForCell(
        layout: WarehouseFloorLayout,
        point: GridPoint,
        zoneId: String? = null,
    ): String {
        zoneId?.let { id ->
            layout.zones.firstOrNull { it.id == id }?.let { zone ->
                return zone.label.ifBlank { zone.kind.displayName }
            }
        }
        layout.aisleAnchors.firstOrNull {
            abs(it.x - point.x) <= 1.0f && abs(it.y - point.y) <= 1.0f
        }?.let { anchor ->
            return anchor.title.ifBlank { anchor.code }
        }
        return "Start (${point.x}, ${point.y})"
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
