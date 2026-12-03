package com.music.bitchord

import com.music.bitchord.data.settings.PlayerLayout
import com.music.bitchord.ui.player.MaterialYouControl
import com.music.bitchord.ui.player.SPIN_DEGREES_PER_SECOND
import com.music.bitchord.ui.player.cookieRadius
import com.music.bitchord.ui.player.materialYouCorners
import com.music.bitchord.ui.player.playShapeRadius
import com.music.bitchord.ui.player.squircleRadius
import com.music.bitchord.ui.player.uprightAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

/** The Material You player's shapes, spin and layout flag. */
class MaterialYouPlayerTest {
    private val quarter = (PI / 4).toFloat()

    @Test
    fun theSquircleIsFlatSidedWithSoftCorners() {
        assertEquals(1f, squircleRadius(0f), 0.0001f)
        assertEquals(1f, squircleRadius((PI / 2).toFloat()), 0.0001f)
        // Its corner reaches further than a circle's but not a square's.
        val corner = squircleRadius(quarter)
        assertTrue(corner > 1f)
        assertTrue(corner < sqrt(2f))
    }

    @Test
    fun theCookieHasTwelveLobes() {
        // A lobe every 30 degrees, a valley half-way between.
        val lobe = (2 * PI / 12).toFloat()
        assertEquals(1f, cookieRadius(0f), 0.0001f)
        assertEquals(1f, cookieRadius(lobe), 0.0001f)
        assertTrue(cookieRadius(lobe / 2f) < 0.9f)
    }

    @Test
    fun theMorphRunsFromSquircleToCookie() {
        val at = 0.3f
        assertEquals(squircleRadius(at) * 0.86f, playShapeRadius(at, 0f), 0.0001f)
        assertEquals(cookieRadius(at), playShapeRadius(at, 1f), 0.0001f)
        // Halfway is between the two.
        val mid = playShapeRadius(at, 0.5f)
        val a = playShapeRadius(at, 0f)
        val b = playShapeRadius(at, 1f)
        assertTrue(mid in minOf(a, b)..maxOf(a, b))
    }

    @Test
    fun aStoppedSpinComesToRestUprightGoingOnClockwise() {
        assertEquals(90f, uprightAfter(10f), 0f)
        assertEquals(90f, uprightAfter(90f), 0f)
        assertEquals(360f, uprightAfter(300f), 0f)
        assertEquals(0f, uprightAfter(0f), 0f)
        // A turn in about fourteen seconds.
        assertEquals(14f, 360f / SPIN_DEGREES_PER_SECOND, 0.01f)
    }

    @Test
    fun seekButtonsAreRoundedSquaresAndTheTogglesPillAtTheirOuterSide() {
        val previous = materialYouCorners(MaterialYouControl.PREVIOUS)
        assertEquals(setOf(28), setOf(previous.topStart, previous.topEnd, previous.bottomEnd, previous.bottomStart))
        assertEquals(previous, materialYouCorners(MaterialYouControl.NEXT))
        val shuffle = materialYouCorners(MaterialYouControl.SHUFFLE)
        assertEquals(50, shuffle.topStart)
        assertEquals(50, shuffle.bottomStart)
        assertEquals(28, shuffle.topEnd)
        val repeat = materialYouCorners(MaterialYouControl.REPEAT)
        assertEquals(50, repeat.topEnd)
        assertEquals(50, repeat.bottomEnd)
        assertEquals(28, repeat.topStart)
    }

    @Test
    fun materialYouIsLaidOutAsTheYtMusicLayout() {
        assertTrue(PlayerLayout.MATERIAL_YOU.ytBased)
        assertTrue(PlayerLayout.YT_MUSIC.ytBased)
        assertFalse(PlayerLayout.APPLE_MUSIC.ytBased)
    }
}
