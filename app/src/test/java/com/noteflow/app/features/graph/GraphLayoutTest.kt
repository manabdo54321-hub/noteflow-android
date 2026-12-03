package com.noteflow.app.features.graph

import com.noteflow.app.features.graph.domain.GraphLayout
import com.noteflow.app.features.graph.domain.GraphLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphLayoutTest {

    private val links = listOf(
        GraphLink("a", "b"),
        GraphLink("b", "c"),
        GraphLink("c", "d"),
        GraphLink("a", "d"),
        GraphLink("d", "e")
    )

    @Test
    fun radiusGrowsWithLinkCount() {
        assertTrue(GraphLayout.nodeRadius(5) > GraphLayout.nodeRadius(1))
        assertTrue(GraphLayout.nodeRadius(1) > GraphLayout.nodeRadius(0))
    }

    @Test
    fun radiusIsCapped() {
        assertEquals(GraphLayout.MAX_RADIUS, GraphLayout.nodeRadius(500), 0.001f)
    }

    @Test
    fun negativeLinkCountIsTreatedAsZero() {
        assertEquals(GraphLayout.nodeRadius(0), GraphLayout.nodeRadius(-4), 0.001f)
    }

    @Test
    fun labelsAreHiddenWhenZoomedOut() {
        assertEquals(0f, GraphLayout.labelAlpha(0.5f), 0.001f)
        assertFalse(GraphLayout.labelsVisible(0.5f))
    }

    @Test
    fun labelsAreFullWhenZoomedIn() {
        assertEquals(1f, GraphLayout.labelAlpha(3f), 0.001f)
        assertTrue(GraphLayout.labelsVisible(3f))
    }

    @Test
    fun labelAlphaIsMonotonic() {
        val mid = GraphLayout.labelAlpha((GraphLayout.LABEL_FADE_START + GraphLayout.LABEL_FULL_SCALE) / 2f)
        assertTrue(mid > 0f && mid < 1f)
    }

    @Test
    fun simulationFreezesWhenAlphaIsLow() {
        assertTrue(GraphLayout.shouldFreeze(0.01f))
        assertFalse(GraphLayout.shouldFreeze(0.5f))
    }

    @Test
    fun scaleIsClamped() {
        assertEquals(GraphLayout.MIN_SCALE, GraphLayout.clampScale(0.001f), 0.001f)
        assertEquals(GraphLayout.MAX_SCALE, GraphLayout.clampScale(99f), 0.001f)
        assertEquals(1.5f, GraphLayout.clampScale(1.5f), 0.001f)
    }

    @Test
    fun edgeKeyIsDirectionIndependent() {
        assertEquals(GraphLayout.edgeKey("a", "b"), GraphLayout.edgeKey("b", "a"))
    }

    @Test
    fun shortestPathFindsTheShortWay() {
        // a→d مباشرة أقصر من a→b→c→d
        assertEquals(listOf("a", "d"), GraphLayout.shortestPath(links, "a", "d"))
    }

    @Test
    fun shortestPathWorksAcrossHops() {
        assertEquals(listOf("a", "d", "e"), GraphLayout.shortestPath(links, "a", "e"))
    }

    @Test
    fun shortestPathIsSingleNodeWhenSame() {
        assertEquals(listOf("a"), GraphLayout.shortestPath(links, "a", "a"))
    }

    @Test
    fun shortestPathIsEmptyWhenDisconnected() {
        val withIsland = links + GraphLink("x", "y")
        assertTrue(GraphLayout.shortestPath(withIsland, "a", "x").isEmpty())
    }

    @Test
    fun shortestPathIsEmptyForUnknownNode() {
        assertTrue(GraphLayout.shortestPath(links, "a", "zzz").isEmpty())
    }

    @Test
    fun pathEdgeKeysCoverTheWholePath() {
        val keys = GraphLayout.pathEdgeKeys(listOf("a", "d", "e"))
        assertEquals(2, keys.size)
        assertTrue(keys.contains(GraphLayout.edgeKey("a", "d")))
        assertTrue(keys.contains(GraphLayout.edgeKey("d", "e")))
    }

    @Test
    fun singleNodePathHasNoEdges() {
        assertTrue(GraphLayout.pathEdgeKeys(listOf("a")).isEmpty())
    }
}
