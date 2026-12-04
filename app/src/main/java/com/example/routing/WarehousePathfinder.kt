package com.example.routing

import com.example.data.local.CartReturnWithItem
import com.example.data.local.WarehouseItemEntity
import com.example.data.model.GridPoint
import com.example.data.model.StartZone
import java.util.PriorityQueue
import kotlin.math.abs

data class RouteStop(
    val stopNumber: Int,
    val point: GridPoint,
    val locationTitle: String,
    val items: List<CartReturnWithItem>,
    val stepsFromPrevious: Int,
    val segmentPath: List<GridPoint>,
)

data class CartRoutePlan(
    val startZone: StartZone,
    val stops: List<RouteStop>,
    val fullPath: List<GridPoint>,
    val totalSteps: Int,
    val estimatedMinutes: Int,
)

data class SingleItemRoute(
    val startZone: StartZone,
    val target: GridPoint,
    val path: List<GridPoint>,
    val totalSteps: Int,
    val item: WarehouseItemEntity,
)

object WarehousePathfinder {

    private data class Node(
        val point: GridPoint,
        val g: Int,
        val f: Int,
        val dirX: Int,
        val dirY: Int,
    ) : Comparable<Node> {
        override fun compareTo(other: Node): Int = f.compareTo(other.f)
    }

    private val directions = listOf(
        GridPoint(0, -1),
        GridPoint(1, 0),
        GridPoint(0, 1),
        GridPoint(-1, 0),
    )

    fun findShortestPath(rawStart: GridPoint, rawGoal: GridPoint): List<GridPoint> {
        return findShortestPath(WarehouseFloorplan.defaultLayout, rawStart, rawGoal)
    }

    /**
     * A* shortest walkable path between two grid cells on any warehouse floorplan layout.
     * Adds a tiny turn cost so paths travel cleanly down aisles instead of zig-zagging.
     */
    fun findShortestPath(
        layout: WarehouseFloorLayout,
        rawStart: GridPoint,
        rawGoal: GridPoint,
    ): List<GridPoint> {
        val start = WarehouseFloorplan.nearestWalkable(layout, rawStart)
        val goal = WarehouseFloorplan.nearestWalkable(layout, rawGoal)
        if (start == goal) return listOf(start)

        val open = PriorityQueue<Node>()
        val gScore = HashMap<GridPoint, Int>()
        val cameFrom = HashMap<GridPoint, GridPoint>()
        val closed = HashSet<GridPoint>()

        gScore[start] = 0
        open.add(Node(start, 0, heuristic(start, goal), 0, 0))

        while (open.isNotEmpty()) {
            val current = open.poll() ?: break
            if (current.point == goal) {
                return reconstructPath(cameFrom, goal)
            }
            if (!closed.add(current.point)) continue

            for (dir in directions) {
                val next = GridPoint(current.point.x + dir.x, current.point.y + dir.y)
                if (!WarehouseFloorplan.isWalkable(layout, next.x, next.y) || next in closed) continue

                val turnPenalty =
                    if ((current.dirX != 0 || current.dirY != 0) &&
                        (current.dirX != dir.x || current.dirY != dir.y)
                    ) {
                        1
                    } else {
                        0
                    }
                val tentativeG = current.g + 10 + turnPenalty
                val prevG = gScore[next] ?: Int.MAX_VALUE
                if (tentativeG < prevG) {
                    cameFrom[next] = current.point
                    gScore[next] = tentativeG
                    open.add(Node(next, tentativeG, tentativeG + heuristic(next, goal), dir.x, dir.y))
                }
            }
        }
        return listOf(start, goal)
    }

    private fun heuristic(a: GridPoint, b: GridPoint): Int {
        return (abs(a.x - b.x) + abs(a.y - b.y)) * 10
    }

    private fun reconstructPath(
        cameFrom: Map<GridPoint, GridPoint>,
        goal: GridPoint,
    ): List<GridPoint> {
        val path = ArrayList<GridPoint>()
        var cursor: GridPoint? = goal
        while (cursor != null) {
            path.add(cursor)
            cursor = cameFrom[cursor]
        }
        path.reverse()
        return path
    }

    fun buildSingleItemRoute(
        startZone: StartZone,
        item: WarehouseItemEntity,
    ): SingleItemRoute {
        return buildSingleItemRoute(WarehouseFloorplan.defaultLayout, startZone, item)
    }

    fun buildSingleItemRoute(
        layout: WarehouseFloorLayout,
        startZone: StartZone,
        item: WarehouseItemEntity,
    ): SingleItemRoute {
        val start = WarehouseFloorplan.resolveStartPoint(layout, startZone)
        val target = WarehouseFloorplan.nearestWalkable(layout, GridPoint(item.gridX, item.gridY))
        val path = findShortestPath(layout, start, target)
        return SingleItemRoute(
            startZone = startZone,
            target = target,
            path = path,
            totalSteps = (path.size - 1).coerceAtLeast(0),
            item = item,
        )
    }

    fun buildOptimalCartRoute(
        startZone: StartZone,
        cartItems: List<CartReturnWithItem>,
        coldPriorityFirst: Boolean = true,
    ): CartRoutePlan {
        return buildOptimalCartRoute(
            layout = WarehouseFloorplan.defaultLayout,
            startZone = startZone,
            cartItems = cartItems,
            coldPriorityFirst = coldPriorityFirst,
        )
    }

    /**
     * Optimizes multi-stop 6-wheel cart return path using real walkable A* distances
     * on the active WarehouseFloorLayout.
     */
    fun buildOptimalCartRoute(
        layout: WarehouseFloorLayout,
        startZone: StartZone,
        cartItems: List<CartReturnWithItem>,
        coldPriorityFirst: Boolean = true,
    ): CartRoutePlan {
        val pending = cartItems.filter { !it.cartEntry.isReturned }
        if (pending.isEmpty()) {
            return CartRoutePlan(
                startZone = startZone,
                stops = emptyList(),
                fullPath = emptyList(),
                totalSteps = 0,
                estimatedMinutes = 0,
            )
        }

        val startPoint = WarehouseFloorplan.resolveStartPoint(layout, startZone)

        // Group items at identical walkable coordinates so cashier doesn't make duplicate stops
        val groupedByPoint = pending.groupBy {
            WarehouseFloorplan.nearestWalkable(layout, GridPoint(it.item.gridX, it.item.gridY))
        }

        val rawClusters = groupedByPoint.entries.map { (point, entries) ->
            StopCluster(
                point = point,
                items = entries.sortedByDescending { it.item.isPerishable },
                hasPerishable = entries.any { it.item.isPerishable },
            )
        }

        val orderedClusters = if (coldPriorityFirst) {
            val coldClusters = rawClusters.filter { it.hasPerishable }
            val ambientClusters = rawClusters.filter { !it.hasPerishable }
            val orderedCold = optimizeClusterOrder(layout, startPoint, coldClusters)
            val bridgeStart = orderedCold.lastOrNull()?.point ?: startPoint
            val orderedAmbient = optimizeClusterOrder(layout, bridgeStart, ambientClusters)
            orderedCold + orderedAmbient
        } else {
            optimizeClusterOrder(layout, startPoint, rawClusters)
        }

        val stops = ArrayList<RouteStop>(orderedClusters.size)
        val combinedPath = ArrayList<GridPoint>()
        var currentPos = startPoint
        var totalSteps = 0

        orderedClusters.forEachIndexed { index, cluster ->
            val segment = findShortestPath(layout, currentPos, cluster.point)
            val steps = (segment.size - 1).coerceAtLeast(0)
            totalSteps += steps
            if (combinedPath.isEmpty()) {
                combinedPath.addAll(segment)
            } else if (segment.size > 1) {
                combinedPath.addAll(segment.drop(1))
            }

            val firstItem = cluster.items.first().item
            val title = firstItem.endcapLabel?.takeIf { it.isNotBlank() }
                ?: "${firstItem.aisle} • ${firstItem.shelfNumber}"

            stops.add(
                RouteStop(
                    stopNumber = index + 1,
                    point = cluster.point,
                    locationTitle = title,
                    items = cluster.items,
                    stepsFromPrevious = steps,
                    segmentPath = segment,
                ),
            )
            currentPos = cluster.point
        }

        val walkSeconds = totalSteps * 3
        val unloadSeconds = stops.size * 25
        val estMinutes = ((walkSeconds + unloadSeconds) / 60.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(1)

        return CartRoutePlan(
            startZone = startZone,
            stops = stops,
            fullPath = combinedPath,
            totalSteps = totalSteps,
            estimatedMinutes = estMinutes,
        )
    }

    private data class StopCluster(
        val point: GridPoint,
        val items: List<CartReturnWithItem>,
        val hasPerishable: Boolean,
    )

    private fun optimizeClusterOrder(
        layout: WarehouseFloorLayout,
        origin: GridPoint,
        clusters: List<StopCluster>,
    ): List<StopCluster> {
        if (clusters.size <= 1) return clusters

        val distanceCache = HashMap<Pair<GridPoint, GridPoint>, Int>()
        fun dist(a: GridPoint, b: GridPoint): Int {
            if (a == b) return 0
            return distanceCache.getOrPut(a to b) {
                (findShortestPath(layout, a, b).size - 1).coerceAtLeast(0)
            }
        }

        val remaining = clusters.toMutableList()
        val tour = ArrayList<StopCluster>(clusters.size)
        var cursor = origin
        while (remaining.isNotEmpty()) {
            val next = remaining.minBy { dist(cursor, it.point) }
            tour.add(next)
            remaining.remove(next)
            cursor = next.point
        }

        if (tour.size >= 3) {
            var improved = true
            var passes = 0
            while (improved && passes < 12) {
                improved = false
                passes++
                for (i in 0 until tour.size - 1) {
                    for (j in i + 1 until tour.size) {
                        val prevPoint = if (i == 0) origin else tour[i - 1].point
                        val nextPoint = if (j + 1 < tour.size) tour[j + 1].point else null

                        val currentCost = dist(prevPoint, tour[i].point) +
                            (nextPoint?.let { dist(tour[j].point, it) } ?: 0)
                        val swappedCost = dist(prevPoint, tour[j].point) +
                            (nextPoint?.let { dist(tour[i].point, it) } ?: 0)

                        if (swappedCost < currentCost) {
                            tour.subList(i, j + 1).reverse()
                            improved = true
                        }
                    }
                }
            }
        }

        return tour
    }
}
