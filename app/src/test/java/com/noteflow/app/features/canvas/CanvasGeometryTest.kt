package com.noteflow.app.features.canvas

import com.noteflow.app.features.canvas.domain.CanvasGeometry
import com.noteflow.app.features.canvas.domain.CanvasNode
import com.noteflow.app.features.canvas.domain.CanvasPoint
import com.noteflow.app.features.canvas.domain.CanvasRect
import com.noteflow.app.features.canvas.domain.CanvasViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasGeometryTest {

    @Test
    fun zoomIsClampedBetweenMinAndMax() {
        val zoomedOut = CanvasViewport(scale = 1f).zoomedBy(0.1f)
        assertEquals(CanvasViewport.MIN_SCALE, zoomedOut.scale, 0.0001f)
        val zoomedIn = CanvasViewport(scale = 1f).zoomedBy(10f)
        assertEquals(CanvasViewport.MAX_SCALE, zoomedIn.scale, 0.0001f)
    }

    @Test
    fun zoomKeepsTheFocusPointUnderTheFinger() {
        val viewport = CanvasViewport(scale = 1f, offsetX = 40f, offsetY = -20f)
        val focus = CanvasPoint(300f, 200f)
        val before = viewport.toWorld(focus)
        val after = viewport.zoomedBy(2f, focus)
        val worldAfter = after.toWorld(focus)
        assertEquals(before.x, worldAfter.x, 0.01f)
        assertEquals(before.y, worldAfter.y, 0.01f)
        assertEquals(2f, after.scale, 0.0001f)
    }

    @Test
    fun panShiftsTheOffset() {
        val panned = CanvasViewport().pannedBy(30f, -15f)
        assertEquals(30f, panned.offsetX, 0.0001f)
        assertEquals(-15f, panned.offsetY, 0.0001f)
    }

    @Test
    fun screenAndWorldRoundTrip() {
        val viewport = CanvasViewport(scale = 1.5f, offsetX = 12f, offsetY = 8f)
        val world = CanvasPoint(120f, 64f)
        val back = viewport.toWorld(viewport.toScreen(world))
        assertEquals(world.x, back.x, 0.01f)
        assertEquals(world.y, back.y, 0.01f)
    }

    @Test
    fun hitTestPicksTheTopMostCard() {
        val lower = CanvasNode(1L, CanvasRect(0f, 0f, 200f, 100f), zIndex = 0)
        val upper = CanvasNode(2L, CanvasRect(50f, 20f, 200f, 100f), zIndex = 3)
        val hit = CanvasGeometry.hitTest(listOf(upper, lower), CanvasPoint(80f, 60f))
        assertEquals(2L, hit?.id)
    }

    @Test
    fun hitTestReturnsNullOutsideEveryCard() {
        val node = CanvasNode(1L, CanvasRect(0f, 0f, 100f, 100f))
        assertNull(CanvasGeometry.hitTest(listOf(node), CanvasPoint(150f, 150f)))
    }

    @Test
    fun anchorsUseLeftAndRightWhenCardsAreSideBySide() {
        val from = CanvasRect(0f, 0f, 100f, 100f)
        val to = CanvasRect(300f, 0f, 100f, 100f)
        val (a, b) = CanvasGeometry.anchors(from, to)
        assertEquals(100f, a.x, 0.001f)
        assertEquals(300f, b.x, 0.001f)
        assertEquals(a.y, b.y, 0.001f)
    }

    @Test
    fun anchorsUseTopAndBottomWhenCardsAreStacked() {
        val from = CanvasRect(0f, 0f, 100f, 100f)
        val to = CanvasRect(0f, 300f, 100f, 100f)
        val (a, b) = CanvasGeometry.anchors(from, to)
        assertEquals(100f, a.y, 0.001f)
        assertEquals(300f, b.y, 0.001f)
        assertEquals(a.x, b.x, 0.001f)
    }

    @Test
    fun snapRoundsToTheGrid() {
        assertEquals(24f, CanvasGeometry.snap(30f), 0.001f)
        assertEquals(48f, CanvasGeometry.snap(47f), 0.001f)
        assertEquals(0f, CanvasGeometry.snap(5f), 0.001f)
    }

    @Test
    fun movingACardSnapsItsPosition() {
        val rect = CanvasRect(10f, 10f, 100f, 100f)
        val moved = CanvasGeometry.movedBy(rect, 20f, 30f)
        assertEquals(24f, moved.x, 0.001f)
        assertEquals(48f, moved.y, 0.001f)
        assertEquals(100f, moved.width, 0.001f)
    }

    @Test
    fun resizeKeepsAMinimumSize() {
        val rect = CanvasRect(0f, 0f, 200f, 200f)
        val resized = CanvasGeometry.resized(rect, 10f, 10f)
        assertTrue(resized.width >= CanvasGeometry.MIN_SIZE)
        assertTrue(resized.height >= CanvasGeometry.MIN_SIZE)
    }
}
