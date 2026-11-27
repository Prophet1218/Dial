package com.music.bitchord

import androidx.compose.ui.geometry.Rect
import com.music.bitchord.ui.player.DOCK_FADE_GONE
import com.music.bitchord.ui.player.DOCK_FADE_WHOLE
import com.music.bitchord.ui.player.dockFadeAt
import com.music.bitchord.ui.player.dockRect
import com.music.bitchord.ui.player.DOCK_TEXT_CROSS_FROM
import com.music.bitchord.ui.player.DOCK_TEXT_CROSS_UNTIL
import com.music.bitchord.ui.player.dockTextCrossAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cover's flight between the mini player and the player, and the player's fade under it. */
class DockFlightTest {
    private val mini = Rect(40f, 2200f, 150f, 2310f)
    private val open = Rect(72f, 1500f, 228f, 1656f)

    @Test fun coverStartsOnTheMiniCoverAndEndsInItsPlace() {
        assertEquals(mini, dockRect(mini, open, 0f))
        assertEquals(open, dockRect(mini, open, 1f))
    }

    @Test fun coverIsStillTheMiniCoverSizeNearThePill() {
        // The last of the way home is slow: the cover is its landed size for it.
        val near = dockRect(mini, open, 0.1f)
        assertTrue(near.width - mini.width < (open.width - mini.width) * 0.05f)
        // Its place moves with the trip all the same.
        assertEquals(mini.top + (open.top - mini.top) * 0.1f, near.top, 0.01f)
    }

    @Test fun coverOnlyGrowsOnTheWayUp() {
        var last = mini.width
        for (i in 1..100) {
            val width = dockRect(mini, open, i / 100f).width
            assertTrue(width >= last)
            last = width
        }
    }

    @Test fun playerIsGoneBeforeTheCoverLandsAndWholeForTheTopOfTheTrip() {
        assertEquals(0f, dockFadeAt(0f), 0f)
        assertEquals(0f, dockFadeAt(DOCK_FADE_GONE), 0f)
        assertEquals(1f, dockFadeAt(DOCK_FADE_WHOLE), 0f)
        assertEquals(1f, dockFadeAt(1f), 0f)
    }

    @Test fun playerFadesWithoutAStep() {
        var last = 0f
        for (i in 0..200) {
            val alpha = dockFadeAt(i / 200f)
            assertTrue(alpha >= last)
            assertTrue(alpha - last < 0.03f)
            last = alpha
        }
    }

    @Test fun wordsCrossInTheMiddleOfTheTripNotAtEitherEnd() {
        // Near the pill only the pill's own words show; near the top only the player's.
        assertEquals(0f, dockTextCrossAt(0f), 0f)
        assertEquals(0f, dockTextCrossAt(DOCK_TEXT_CROSS_FROM), 0f)
        assertEquals(1f, dockTextCrossAt(DOCK_TEXT_CROSS_UNTIL), 0f)
        assertEquals(1f, dockTextCrossAt(1f), 0f)
        assertTrue(dockTextCrossAt((DOCK_TEXT_CROSS_FROM + DOCK_TEXT_CROSS_UNTIL) / 2f) in 0.4f..0.6f)
    }
}
