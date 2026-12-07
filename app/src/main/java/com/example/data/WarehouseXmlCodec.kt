package com.example.data

import com.example.data.local.WarehouseItemEntity
import com.example.data.model.ElementOrientation
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.PositionType
import com.example.routing.AisleLabelAnchor
import com.example.routing.FloorZoneTypeDefinition
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehouseZoneBlock
import com.example.routing.ZoneKind
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class WarehouseXmlBundle(
    val mapName: String?,
    val storeCode: String?,
    val layout: WarehouseFloorLayout?,
    val items: List<WarehouseItemEntity>,
    val hasFloorplan: Boolean,
    val hasCatalog: Boolean,
)

object WarehouseXmlCodec {

    fun exportToXml(
        mapName: String,
        storeCode: String,
        layout: WarehouseFloorLayout?,
        items: List<WarehouseItemEntity>,
        includeFloorplan: Boolean = true,
        includeCatalog: Boolean = true,
    ): String {
        val sb = StringBuilder(4096)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<bayroute-warehouse version=\"1\"")
        sb.append(" name=\"").append(escapeAttr(mapName)).append('"')
        sb.append(" storeCode=\"").append(escapeAttr(storeCode)).append('"')
        sb.append(">\n")

        if (includeFloorplan && layout != null) {
            sb.append("  <floorplan")
            sb.append(" gridWidth=\"").append(layout.gridWidth).append('"')
            sb.append(" gridHeight=\"").append(layout.gridHeight).append('"')
            layout.defaultStartLocationId?.let { defId ->
                sb.append(" defaultStartLocationId=\"").append(escapeAttr(defId)).append('"')
            }
            sb.append(" backgroundOpacity=\"").append(layout.backgroundOpacity).append('"')
            sb.append(">\n")

            sb.append("    <start-locations>\n")
            layout.startLocations.forEach { start ->
                sb.append("      <start-location")
                sb.append(" id=\"").append(escapeAttr(start.id)).append('"')
                sb.append(" label=\"").append(escapeAttr(start.label)).append('"')
                sb.append(" x=\"").append(start.x).append('"')
                sb.append(" y=\"").append(start.y).append('"')
                start.linkedZoneId?.let { sb.append(" linkedZoneId=\"").append(escapeAttr(it)).append('"') }
                start.linkedDepartmentId?.let { sb.append(" linkedDepartmentId=\"").append(escapeAttr(it)).append('"') }
                sb.append(" />\n")
            }
            sb.append("    </start-locations>\n")

            sb.append("    <departments>\n")
            layout.departments.forEach { dept ->
                sb.append("      <department")
                sb.append(" id=\"").append(escapeAttr(dept.id)).append('"')
                sb.append(" displayName=\"").append(escapeAttr(dept.displayName)).append('"')
                sb.append(" shortCode=\"").append(escapeAttr(dept.shortCode)).append('"')
                sb.append(" defaultAisleHint=\"").append(escapeAttr(dept.defaultAisleHint)).append('"')
                sb.append(" isPerishableDefault=\"").append(dept.isPerishableDefault).append('"')
                sb.append(" />\n")
            }
            sb.append("    </departments>\n")

            sb.append("    <aisle-tags>\n")
            layout.standardAisleTags.forEach { tag ->
                sb.append("      <tag value=\"").append(escapeAttr(tag)).append("\" />\n")
            }
            sb.append("    </aisle-tags>\n")

            sb.append("    <custom-zone-types>\n")
            layout.customZoneTypes.forEach { zt ->
                sb.append("      <zone-type")
                sb.append(" id=\"").append(escapeAttr(zt.id)).append('"')
                sb.append(" name=\"").append(escapeAttr(zt.name)).append('"')
                sb.append(" baseKind=\"").append(zt.baseKind.name).append('"')
                sb.append(" defaultLabel=\"").append(escapeAttr(zt.defaultLabel)).append('"')
                sb.append(" defaultSubLabel=\"").append(escapeAttr(zt.defaultSubLabel)).append('"')
                sb.append(" defaultWidth=\"").append(zt.defaultWidth).append('"')
                sb.append(" defaultHeight=\"").append(zt.defaultHeight).append('"')
                sb.append(" showEndcaps=\"").append(zt.showEndcaps).append('"')
                sb.append(" blocksPath=\"").append(zt.blocksPath).append('"')
                zt.customColorHex?.let { sb.append(" customColorHex=\"").append(escapeAttr(it)).append('"') }
                sb.append(" />\n")
            }
            sb.append("    </custom-zone-types>\n")

            sb.append("    <zones>\n")
            layout.zones.forEach { z ->
                sb.append("      <zone")
                sb.append(" id=\"").append(escapeAttr(z.id)).append('"')
                sb.append(" label=\"").append(escapeAttr(z.label)).append('"')
                sb.append(" subLabel=\"").append(escapeAttr(z.subLabel)).append('"')
                sb.append(" xStart=\"").append(z.xStart).append('"')
                sb.append(" yStart=\"").append(z.yStart).append('"')
                sb.append(" xEnd=\"").append(z.xEnd).append('"')
                sb.append(" yEnd=\"").append(z.yEnd).append('"')
                sb.append(" kind=\"").append(z.kind.name).append('"')
                sb.append(" orientation=\"").append(z.orientation.name).append('"')
                sb.append(" showEndcaps=\"").append(z.showEndcaps).append('"')
                sb.append(" blocksPath=\"").append(z.blocksPath).append('"')
                z.customColorHex?.let { sb.append(" customColorHex=\"").append(escapeAttr(it)).append('"') }
                z.customTypeName?.let { sb.append(" customTypeName=\"").append(escapeAttr(it)).append('"') }
                sb.append(" />\n")
            }
            sb.append("    </zones>\n")

            sb.append("    <aisle-anchors>\n")
            layout.aisleAnchors.forEach { a ->
                sb.append("      <anchor")
                sb.append(" code=\"").append(escapeAttr(a.code)).append('"')
                sb.append(" title=\"").append(escapeAttr(a.title)).append('"')
                sb.append(" x=\"").append(a.x).append('"')
                sb.append(" y=\"").append(a.y).append('"')
                sb.append(" />\n")
            }
            sb.append("    </aisle-anchors>\n")
            sb.append("  </floorplan>\n")
        }

        if (includeCatalog) {
            sb.append("  <catalog>\n")
            items.forEach { item ->
                sb.append("    <item")
                sb.append(" upc=\"").append(escapeAttr(item.upc)).append('"')
                sb.append(" sku=\"").append(escapeAttr(item.sku)).append('"')
                sb.append(" name=\"").append(escapeAttr(item.name)).append('"')
                sb.append(" brand=\"").append(escapeAttr(item.brand)).append('"')
                sb.append(" unitSize=\"").append(escapeAttr(item.unitSize)).append('"')
                sb.append(" department=\"").append(escapeAttr(item.department)).append('"')
                sb.append(" departmentCode=\"").append(escapeAttr(item.departmentCode)).append('"')
                sb.append(" aisle=\"").append(escapeAttr(item.aisle)).append('"')
                sb.append(" shelfNumber=\"").append(escapeAttr(item.shelfNumber)).append('"')
                sb.append(" bayCode=\"").append(escapeAttr(item.bayCode)).append('"')
                sb.append(" positionType=\"").append(item.positionType.name).append('"')
                item.endcapLabel?.let { sb.append(" endcapLabel=\"").append(escapeAttr(it)).append('"') }
                sb.append(" gridX=\"").append(item.gridX).append('"')
                sb.append(" gridY=\"").append(item.gridY).append('"')
                sb.append(" isPerishable=\"").append(item.isPerishable).append('"')
                sb.append(" isBulky=\"").append(item.isBulky).append('"')
                sb.append(" isCustom=\"").append(item.isCustom).append('"')
                sb.append(" />\n")
            }
            sb.append("  </catalog>\n")
        }

        sb.append("</bayroute-warehouse>\n")
        return sb.toString()
    }

    fun parseFromXml(xmlText: String, targetMapId: Long = 1L): WarehouseXmlBundle {
        val factory = DocumentBuilderFactory.newInstance().apply {
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            isExpandEntityReferences = false
        }
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(InputSource(StringReader(xmlText.trim())))
        val root = doc.documentElement
        require(root != null && root.tagName == "bayroute-warehouse") {
            "XML root element must be <bayroute-warehouse>"
        }

        val mapName = root.getAttribute("name").takeIf { it.isNotBlank() }
        val storeCode = root.getAttribute("storeCode").takeIf { it.isNotBlank() }

        val floorplanEl = root.firstChildElement("floorplan")
        val parsedLayout = floorplanEl?.let { parseFloorplanElement(it) }

        val catalogEl = root.firstChildElement("catalog")
        val parsedItems = if (catalogEl != null) {
            parseCatalogElement(catalogEl, targetMapId)
        } else {
            emptyList()
        }

        require(floorplanEl != null || catalogEl != null) {
            "XML file contains neither <floorplan> nor <catalog> data"
        }

        return WarehouseXmlBundle(
            mapName = mapName,
            storeCode = storeCode,
            layout = parsedLayout,
            items = parsedItems,
            hasFloorplan = floorplanEl != null,
            hasCatalog = catalogEl != null,
        )
    }

    private fun parseFloorplanElement(el: Element): WarehouseFloorLayout {
        val w = el.attrInt("gridWidth", WarehouseFloorplan.GRID_WIDTH)
            .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val h = el.attrInt("gridHeight", WarehouseFloorplan.GRID_HEIGHT)
            .coerceIn(WarehouseFloorplan.MIN_GRID_SIZE, WarehouseFloorplan.MAX_GRID_SIZE)
        val defaultStartId = el.getAttribute("defaultStartLocationId").takeIf { it.isNotBlank() }
        val opacity = el.attrFloat("backgroundOpacity", 0.35f).coerceIn(0.08f, 0.92f)

        val startLocations = el.firstChildElement("start-locations")
            ?.childElements("start-location")
            ?.mapIndexedNotNull { idx, node ->
                val label = node.getAttribute("label").trim()
                if (label.isEmpty()) return@mapIndexedNotNull null
                FloorStartLocation(
                    id = node.getAttribute("id").ifBlank { "start_${idx + 1}" },
                    label = label,
                    x = node.attrInt("x", w / 2).coerceIn(1, (w - 2).coerceAtLeast(1)),
                    y = node.attrInt("y", h - 2).coerceIn(1, (h - 2).coerceAtLeast(1)),
                    linkedZoneId = node.getAttribute("linkedZoneId").takeIf { it.isNotBlank() },
                    linkedDepartmentId = node.getAttribute("linkedDepartmentId").takeIf { it.isNotBlank() },
                )
            }
            ?: emptyList()

        val departments = el.firstChildElement("departments")
            ?.childElements("department")
            ?.mapIndexedNotNull { idx, node ->
                val displayName = node.getAttribute("displayName").trim()
                if (displayName.isEmpty()) return@mapIndexedNotNull null
                val shortCode = node.getAttribute("shortCode").ifBlank {
                    displayName.take(4).uppercase()
                }
                FloorDepartmentDefinition(
                    id = node.getAttribute("id").ifBlank { "dept_${idx + 1}" },
                    displayName = displayName,
                    shortCode = shortCode,
                    defaultAisleHint = node.getAttribute("defaultAisleHint").trim(),
                    isPerishableDefault = node.attrBool("isPerishableDefault", false),
                )
            }
            ?: emptyList()

        val aisleTags = el.firstChildElement("aisle-tags")
            ?.childElements("tag")
            ?.mapNotNull { it.getAttribute("value").trim().takeIf { v -> v.isNotEmpty() } }
            ?: emptyList()

        val customZoneTypes = el.firstChildElement("custom-zone-types")
            ?.childElements("zone-type")
            ?.mapIndexedNotNull { idx, node ->
                val name = node.getAttribute("name").trim()
                if (name.isEmpty()) return@mapIndexedNotNull null
                val baseKind = parseEnum(node.getAttribute("baseKind"), ZoneKind.RACK)
                FloorZoneTypeDefinition(
                    id = node.getAttribute("id").ifBlank { "zt_${idx + 1}" },
                    name = name,
                    baseKind = baseKind,
                    defaultLabel = node.getAttribute("defaultLabel").ifBlank { baseKind.defaultLabel },
                    defaultSubLabel = node.getAttribute("defaultSubLabel"),
                    defaultWidth = node.attrInt("defaultWidth", 2).coerceIn(1, 30),
                    defaultHeight = node.attrInt("defaultHeight", 5).coerceIn(1, 30),
                    showEndcaps = node.attrBool("showEndcaps", baseKind == ZoneKind.RACK),
                    blocksPath = node.attrBool("blocksPath", true),
                    customColorHex = node.getAttribute("customColorHex").takeIf { it.isNotBlank() },
                )
            }
            ?: emptyList()

        val zones = el.firstChildElement("zones")
            ?.childElements("zone")
            ?.mapIndexed { idx, node ->
                val kind = parseEnum(node.getAttribute("kind"), ZoneKind.RACK)
                val xs = node.attrInt("xStart", 1).coerceIn(1, (w - 2).coerceAtLeast(1))
                val ys = node.attrInt("yStart", 1).coerceIn(1, (h - 2).coerceAtLeast(1))
                val xe = node.attrInt("xEnd", xs).coerceIn(xs, (w - 2).coerceAtLeast(1))
                val ye = node.attrInt("yEnd", ys).coerceIn(ys, (h - 2).coerceAtLeast(1))
                WarehouseZoneBlock(
                    id = node.getAttribute("id").ifBlank { "zone_${idx + 1}" },
                    label = node.getAttribute("label"),
                    subLabel = node.getAttribute("subLabel"),
                    xStart = xs,
                    yStart = ys,
                    xEnd = xe,
                    yEnd = ye,
                    kind = kind,
                    orientation = parseEnum(node.getAttribute("orientation"), ElementOrientation.AUTO),
                    showEndcaps = node.attrBool("showEndcaps", kind == ZoneKind.RACK),
                    blocksPath = node.attrBool("blocksPath", true),
                    customColorHex = node.getAttribute("customColorHex").takeIf { it.isNotBlank() },
                    customTypeName = node.getAttribute("customTypeName").takeIf { it.isNotBlank() },
                )
            }
            ?: emptyList()

        val anchors = el.firstChildElement("aisle-anchors")
            ?.childElements("anchor")
            ?.mapNotNull { node ->
                val code = node.getAttribute("code").trim()
                if (code.isEmpty()) return@mapNotNull null
                AisleLabelAnchor(
                    code = code,
                    title = node.getAttribute("title"),
                    x = node.attrFloat("x", 1f).coerceIn(1f, (w - 2).coerceAtLeast(1).toFloat()),
                    y = node.attrFloat("y", 1f).coerceIn(1f, (h - 2).coerceAtLeast(1).toFloat()),
                )
            }
            ?: emptyList()

        return WarehouseFloorLayout(
            gridWidth = w,
            gridHeight = h,
            zones = zones,
            aisleAnchors = anchors,
            customZoneTypes = customZoneTypes,
            standardAisleTags = aisleTags,
            departments = departments,
            startLocations = startLocations,
            defaultStartLocationId = defaultStartId,
            backgroundOpacity = opacity,
        )
    }

    private fun parseCatalogElement(el: Element, targetMapId: Long): List<WarehouseItemEntity> {
        val now = System.currentTimeMillis()
        return el.childElements("item").mapIndexedNotNull { idx, node ->
            val upc = node.getAttribute("upc").trim()
            val name = node.getAttribute("name").trim()
            if (upc.isEmpty() || name.isEmpty()) return@mapIndexedNotNull null
            val dept = node.getAttribute("department").ifBlank { "General" }
            val deptCode = node.getAttribute("departmentCode").ifBlank { dept.take(4).uppercase() }
            val aisle = node.getAttribute("aisle").ifBlank { "Aisle 1" }
            WarehouseItemEntity(
                mapId = targetMapId,
                upc = upc,
                sku = node.getAttribute("sku").ifBlank { upc.takeLast(7) },
                name = name,
                brand = node.getAttribute("brand").ifBlank { "Warehouse Select" },
                unitSize = node.getAttribute("unitSize").ifBlank { "Single Unit" },
                department = dept,
                departmentCode = deptCode,
                aisle = aisle,
                shelfNumber = node.getAttribute("shelfNumber").ifBlank { "Shelf 1" },
                bayCode = node.getAttribute("bayCode").ifBlank { "BAY-${idx + 1}" },
                positionType = parseEnum(node.getAttribute("positionType"), PositionType.AISLE_SHELF),
                endcapLabel = node.getAttribute("endcapLabel").takeIf { it.isNotBlank() },
                gridX = node.attrInt("gridX", 1).coerceAtLeast(1),
                gridY = node.attrInt("gridY", 1).coerceAtLeast(1),
                isPerishable = node.attrBool("isPerishable", false),
                isBulky = node.attrBool("isBulky", false),
                isCustom = node.attrBool("isCustom", false),
                updatedAt = now,
            )
        }
    }

    private fun escapeAttr(raw: String): String {
        val out = StringBuilder(raw.length + 8)
        for (ch in raw) {
            when (ch) {
                '&' -> out.append("&amp;")
                '<' -> out.append("&lt;")
                '>' -> out.append("&gt;")
                '"' -> out.append("&quot;")
                '\'' -> out.append("&apos;")
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    private fun Element.firstChildElement(tagName: String): Element? {
        val children = childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && (node as Element).tagName == tagName) {
                return node
            }
        }
        return null
    }

    private fun Element.childElements(tagName: String): List<Element> {
        val list = ArrayList<Element>()
        val children = childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && (node as Element).tagName == tagName) {
                list.add(node)
            }
        }
        return list
    }

    private fun Element.attrInt(name: String, default: Int): Int =
        getAttribute(name).trim().toIntOrNull() ?: default

    private fun Element.attrFloat(name: String, default: Float): Float =
        getAttribute(name).trim().toFloatOrNull() ?: default

    private fun Element.attrBool(name: String, default: Boolean): Boolean {
        val v = getAttribute(name).trim().lowercase()
        return when (v) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> default
        }
    }

    private inline fun <reified E : Enum<E>> parseEnum(raw: String, default: E): E {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return default
        return enumValues<E>().firstOrNull { it.name.equals(cleaned, ignoreCase = true) } ?: default
    }
}
