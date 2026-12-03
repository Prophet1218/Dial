package com.music.bitchord

import com.music.bitchord.data.settings.PlayerLayout
import com.music.bitchord.data.settings.ProgressBarStyle
import com.music.bitchord.data.settings.switchesSquiggleOn
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Switching the player to Material You puts the seek bar in its Squiggle, once. */
class MaterialYouLayoutTest {

    @Test
    fun onlyAMoveIntoMaterialYouTurnsTheSquiggleOn() {
        assertTrue(switchesSquiggleOn(from = PlayerLayout.YT_MUSIC, to = PlayerLayout.MATERIAL_YOU))
        assertTrue(switchesSquiggleOn(from = PlayerLayout.APPLE_MUSIC, to = PlayerLayout.MATERIAL_YOU))
        // Already in it: the listener's own pick since stands.
        assertFalse(switchesSquiggleOn(from = PlayerLayout.MATERIAL_YOU, to = PlayerLayout.MATERIAL_YOU))
        // Leaving it does not change the bar back.
        assertFalse(switchesSquiggleOn(from = PlayerLayout.MATERIAL_YOU, to = PlayerLayout.YT_MUSIC))
        assertFalse(switchesSquiggleOn(from = PlayerLayout.APPLE_MUSIC, to = PlayerLayout.YT_MUSIC))
    }

    @Test
    fun squiggleIsOneOfTheStyles() {
        assertTrue(ProgressBarStyle.SQUIGGLE in ProgressBarStyle.entries)
    }
}
