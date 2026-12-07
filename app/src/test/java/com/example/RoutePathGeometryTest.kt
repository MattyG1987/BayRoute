package com.example

import com.example.data.model.GridPoint
import com.example.routing.FloatPoint
import com.example.routing.RoutePathGeometry
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePathGeometryTest {

    @Test
    fun singleNonBacktrackingLeg_remainsCenteredOnGrid() {
        val leg = listOf(
            GridPoint(2, 2),
            GridPoint(2, 3),
            GridPoint(2, 4),
            GridPoint(3, 4),
            GridPoint(4, 4),
        )
        val geometry = RoutePathGeometry.buildGeometry(listOf(leg))
        assertEquals(1, geometry.lanes.size)
        assertTrue(geometry.crossings.isEmpty())

        val pts = geometry.lanes.first().points
        // Every point should sit cleanly on cell centers (fractional .5f)
        pts.forEach { pt ->
            assertEquals(0.5f, pt.x - pt.x.toInt(), 0.01f)
            assertEquals(0.5f, pt.y - pt.y.toInt(), 0.01f)
        }
    }

    @Test
    fun twoBacktrackingLegs_separateSideBySideInsideHallway() {
        val outbound = listOf(
            GridPoint(5, 2),
            GridPoint(5, 3),
            GridPoint(5, 4),
            GridPoint(5, 5),
        )
        val backtrackReturn = listOf(
            GridPoint(5, 5),
            GridPoint(5, 4),
            GridPoint(5, 3),
            GridPoint(5, 2),
            GridPoint(6, 2),
        )
        val geometry = RoutePathGeometry.buildGeometry(listOf(outbound, backtrackReturn))
        assertEquals(2, geometry.lanes.size)

        val outboundSample = RoutePathGeometry.samplePointAndTangent(geometry.lanes[0].points, 1.5f)
        val returnSample = RoutePathGeometry.samplePointAndTangent(geometry.lanes[1].points, 1.5f)
        assertNotNull(outboundSample)
        assertNotNull(returnSample)

        // Both lanes run vertically around x = 5.5f, separated horizontally side-by-side
        val horizontalSeparation = abs(outboundSample!!.point.x - returnSample!!.point.x)
        assertTrue("Expected parallel separation >= 0.20 cells, was $horizontalSeparation", horizontalSeparation >= 0.20f)
        // Both stay safely inside the 1-cell hallway [5.0, 6.0]
        assertTrue(outboundSample.point.x in 5.1f..5.9f)
        assertTrue(returnSample.point.x in 5.1f..5.9f)

        // Traveling opposite directions: outbound goes South (+PI/2), return goes North (-PI/2)
        assertTrue(outboundSample.angleRadians > 1.0f)
        assertTrue(returnSample.angleRadians < -1.0f)
    }

    @Test
    fun threePassesOverSharedCorridor_produceThreeDistinctOrderedLanes() {
        val pass1 = listOf(GridPoint(4, 2), GridPoint(4, 3), GridPoint(4, 4))
        val pass2 = listOf(GridPoint(4, 4), GridPoint(4, 3), GridPoint(4, 2))
        val pass3 = listOf(GridPoint(4, 2), GridPoint(4, 3), GridPoint(4, 4))

        val geometry = RoutePathGeometry.buildGeometry(listOf(pass1, pass2, pass3))
        assertEquals(3, geometry.lanes.size)

        val xPositions = geometry.lanes.map { lane ->
            RoutePathGeometry.samplePointAndTangent(lane.points, 1.0f)!!.point.x
        }
        val sortedUnique = xPositions.distinctBy { (it * 100f).toInt() }
        assertEquals(3, sortedUnique.size)
        // All 3 lanes must stay inside hallway [4.0, 5.0]
        xPositions.forEach { x ->
            assertTrue("Expected lane inside cell [4.1, 4.9], got $x", x in 4.1f..4.9f)
        }
    }

    @Test
    fun intersectingLegs_emitCleanBridgeCrossing() {
        val horizontalLeg = listOf(
            GridPoint(2, 5),
            GridPoint(3, 5),
            GridPoint(4, 5),
            GridPoint(5, 5),
            GridPoint(6, 5),
        )
        val verticalLeg = listOf(
            GridPoint(4, 2),
            GridPoint(4, 3),
            GridPoint(4, 4),
            GridPoint(4, 5),
            GridPoint(4, 6),
            GridPoint(4, 7),
        )
        val geometry = RoutePathGeometry.buildGeometry(listOf(horizontalLeg, verticalLeg))
        assertEquals(1, geometry.crossings.size)
        val crossing = geometry.crossings.first()
        assertEquals(4.5f, crossing.point.x, 0.1f)
        assertEquals(5.5f, crossing.point.y, 0.1f)
    }

    @Test
    fun samplePointAndTangent_advancesMonotonicallyInTravelDirection() {
        val points = listOf(
            FloatPoint(1.5f, 1.5f),
            FloatPoint(5.5f, 1.5f),
            FloatPoint(5.5f, 4.5f),
        )
        val s1 = RoutePathGeometry.samplePointAndTangent(points, 1.0f)!!
        val s2 = RoutePathGeometry.samplePointAndTangent(points, 2.5f)!!
        val s3 = RoutePathGeometry.samplePointAndTangent(points, 5.5f)!!

        assertTrue(s2.point.x > s1.point.x)
        assertEquals(0f, s1.angleRadians, 0.02f) // moving East
        assertTrue(s3.point.y > s2.point.y)
        assertEquals(Math.PI.toFloat() / 2f, s3.angleRadians, 0.02f) // moving South
        assertTrue(hypot(s3.point.x - s1.point.x, s3.point.y - s1.point.y) > 3f)
    }

    @Test
    fun parseColorAndDeriveLanePalette_honorsCustomHexAndVariesBacktracks() {
        val cobalt = RoutePathGeometry.parseColorInt("#0284C7")
        assertEquals(0xFF0284C7.toInt(), cobalt)
        val leg0Color = RoutePathGeometry.deriveLanePaletteArgb(cobalt, legIndex = 0, totalLegs = 3)
        val leg1Color = RoutePathGeometry.deriveLanePaletteArgb(cobalt, legIndex = 1, totalLegs = 3)
        assertEquals(cobalt, leg0Color)
        assertNotEquals(leg0Color, leg1Color)
    }
}
