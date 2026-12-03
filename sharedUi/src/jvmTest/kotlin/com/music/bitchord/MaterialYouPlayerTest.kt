package com.music.bitchord

import androidx.compose.ui.graphics.Color
import com.music.bitchord.data.settings.PlayerLayout
import com.music.bitchord.ui.player.MIN_INK_CONTRAST
import com.music.bitchord.ui.player.inkContrast
import com.music.bitchord.ui.player.tonalInk
import com.music.bitchord.ui.player.controlRowSpans
import com.music.bitchord.ui.player.playButtonSizeDp
import com.music.bitchord.ui.player.materialYouQueueCard
import com.music.bitchord.ui.player.accentSubtext
import com.music.bitchord.ui.player.readableOn
import com.music.bitchord.ui.player.MIN_MARK_CONTRAST
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import com.music.bitchord.ui.player.materialYouQueueInk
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
        assertEquals(squircleRadius(at), playShapeRadius(at, 0f), 0.0001f)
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

    @Test
    fun inkIsColourFlippedAndAlwaysReadable() {
        val fills = listOf(
            Color(0xFFC5CAF3), Color(0xFFFFD8B0), Color(0xFFFFF59D), Color(0xFFB2F5EA), // bright
            Color(0xFF8A9BE8), Color(0xFFE07A5F), Color(0xFF4CAF50), Color(0xFF9E9E9E), // mid
            Color(0xFF1A237E), Color(0xFF3E2723), Color(0xFF263238), Color(0xFF101010), // dark
        )
        fills.forEach { fill ->
            val ink = tonalInk(fill)
            assertTrue("ink on $fill: ${inkContrast(ink, fill)}", inkContrast(ink, fill) >= MIN_INK_CONTRAST)
        }
        // A bright lavender, as the Pause button: a dark ink of its own hue, not white.
        val lavender = Color(0xFFC5CAF3)
        val ink = tonalInk(lavender)
        assertTrue(ink.red + ink.green + ink.blue < 1f)
        assertTrue(ink.blue > ink.red)
        // A dark fill gets a light ink.
        val onDark = tonalInk(Color(0xFF1A237E))
        assertTrue(onDark.red + onDark.green + onDark.blue > 2f)
    }

    @Test
    fun theQueueTabsWordsTurnFromFlippedToLightAsItOpens() {
        val tab = Color(0xFFE8C46A)
        val card = Color(0xFF16130D)
        assertEquals(tonalInk(tab), materialYouQueueInk(tab, card, 0f))
        assertEquals(tonalInk(card), materialYouQueueInk(tab, card, 1f))
        // Halfway, halfway between the two inks.
        val half = materialYouQueueInk(tab, card, 0.5f)
        val dark = tonalInk(tab)
        val light = tonalInk(card)
        // (blended in a perceptual colour space, so between the two, not their plain average)
        assertTrue(half.red > minOf(dark.red, light.red) && half.red < maxOf(dark.red, light.red))
        // Closed on the bright tab the words are dark; open on the card, light.
        assertTrue(inkContrast(materialYouQueueInk(tab, card, 0f), tab) >= MIN_INK_CONTRAST)
        assertTrue(inkContrast(materialYouQueueInk(tab, card, 1f), card) >= MIN_INK_CONTRAST)
    }

    @Test
    fun theButtonsMoveOutAsThePlayButtonGrowsAndNeverOverlap() {
        assertTrue(playButtonSizeDp(1f) > playButtonSizeDp(0f))
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { morph ->
            val spans = controlRowSpans(morph)
            spans.zipWithNext().forEach { (a, b) -> assertTrue("overlap at $morph", a.endInclusive <= b.start) }
            // Every button is at least 48 dp to tap.
            spans.forEach { assertTrue(it.endInclusive - it.start >= 48f) }
        }
        // Playing, previous and next stand further out than paused.
        assertTrue(controlRowSpans(1f)[1].start < controlRowSpans(0f)[1].start)
        assertTrue(controlRowSpans(1f)[3].endInclusive > controlRowSpans(0f)[3].endInclusive)
    }

    @Test
    fun theGapsBetweenTheDrawnButtonsAreAllEqualPausedAndPlaying() {
        // The paused squircle fills its own box (its flat sides touch the box's
        // edges), so a gap between boxes is the gap between the drawn shapes.
        assertEquals(1f, squircleRadius(0f), 0.0001f)
        listOf(0f, 1f).forEach { morph ->
            val gaps = controlRowSpans(morph).zipWithNext { a, b -> b.start - a.endInclusive }
            gaps.forEach { assertEquals(gaps.first(), it, 0.001f) }
        }
    }

    @Test
    fun theQueueCardIsLighterThanBeforeAndKeepsLightWordsReadable() {
        listOf(Color(0xFFE8C46A), Color(0xFF7FA8FF), Color(0xFFFF7FAA), Color(0xFFFFF59D), Color(0xFF2E5BFF)).forEach { accent ->
            val before = lerp(Color(0xFF0B0B0D), accent, 0.20f)
            val card = materialYouQueueCard(accent)
            assertTrue("lighter for $accent", card.luminance() > before.luminance())
            assertTrue("words read on $accent", inkContrast(tonalInk(card), card) >= MIN_INK_CONTRAST)
            assertTrue("white reads on $accent", inkContrast(Color.White, card) >= MIN_INK_CONTRAST)
        }
    }

    private fun saturation(c: Color): Float {
        val mx = maxOf(c.red, c.green, c.blue)
        val mn = minOf(c.red, c.green, c.blue)
        val l = (mx + mn) / 2f
        return if (mx == mn) 0f else (mx - mn) / (1f - kotlin.math.abs(2f * l - 1f))
    }

    private val accents = listOf(
        Color(0xFFE8C46A), Color(0xFFC5CAF3), Color(0xFF7FA8FF), Color(0xFFFF7FAA),
        Color(0xFF2E5BFF), Color(0xFF3E2723), Color(0xFF8CE6A0),
    )

    @Test
    fun theQueueCardIsClearlyColouredNotGrey() {
        accents.filter { saturation(it) > 0.2f }.forEach { accent ->
            val before = lerp(Color(0xFF26242B), accent, 0.30f)
            val card = materialYouQueueCard(accent)
            assertTrue("more colour for $accent", saturation(card) > saturation(before))
            assertTrue("white reads on $accent", inkContrast(Color.White, card) >= MIN_INK_CONTRAST)
        }
    }

    @Test
    fun subtextIsAShadeOfTheAccentThatReads() {
        accents.forEach { fill ->
            val sub = accentSubtext(fill)
            assertTrue("subtext on $fill: ${inkContrast(sub, fill)}", inkContrast(sub, fill) >= MIN_INK_CONTRAST)
            // A shade of the accent, not a grey.
            if (saturation(fill) > 0.2f) assertTrue("coloured on $fill", saturation(sub) > 0.3f)
        }
    }

    @Test
    fun marksAreMovedUntilTheyStandOutFromTheMenu() {
        val fill = Color(0xFFE8C46A)
        val pale = Color(0xFFF2C6DA)
        val mark = readableOn(pale, fill, MIN_MARK_CONTRAST)
        assertTrue(inkContrast(mark, fill) >= MIN_MARK_CONTRAST)
        // Already far enough apart: left as it is.
        val dark = Color(0xFF2A1640)
        assertEquals(dark, readableOn(dark, fill, MIN_MARK_CONTRAST))
    }
}
