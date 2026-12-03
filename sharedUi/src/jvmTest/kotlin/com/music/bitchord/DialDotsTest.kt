package com.music.bitchord

import com.music.bitchord.ui.screens.mixesTriangle
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Mixes Dial's place in the dots: a triangle pointing left, inside its box. */
class DialDotsTest {
    @Test
    fun theTrianglePointsLeftInsideItsBox() {
        val corners = mixesTriangle(12f, 12f)
        assertTrue(corners.all { it.x in 0f..12f && it.y in 0f..12f })
        // Its point is at the left, in the middle; its flat side at the right.
        val point = corners.minBy { it.x }
        assertTrue(point.x < 3f && kotlin.math.abs(point.y - 6f) < 0.01f)
        assertTrue(corners.count { it.x > 9f } == 2)
    }
}