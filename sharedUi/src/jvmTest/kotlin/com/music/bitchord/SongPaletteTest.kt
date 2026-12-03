package com.music.bitchord

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.music.bitchord.ui.player.SongColors
import com.music.bitchord.ui.player.inkContrast
import com.music.bitchord.ui.player.mixSongColors
import com.music.bitchord.ui.player.secondaryToneForWhite
import com.music.bitchord.ui.player.settledSongColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The one palette: one target per song, and one even move from the old colours to the new. */
class SongPaletteTest {
    private val tint = Color(0xFF2E5BFF)
    private val swatches = listOf(Color(0xFFE8A04A), Color(0xFF2E5BFF), Color(0xFF101010))

    @Test
    fun onlyASongWithBothColoursReadIsATarget() {
        // Loading, the tint read but not the sleeve, the sleeve read but not the tint: no target.
        val emissions = listOf(null to null, tint to null, null to swatches, tint to swatches)
        val targets = emissions.map { (t, s) -> settledSongColors(t, s) }
        assertNull(targets[0])
        assertNull(targets[1])
        assertNull(targets[2])
        // Exactly one target, from the full read.
        assertEquals(1, targets.filterNotNull().distinct().size)
    }

    @Test
    fun theMoveStaysOnTheLineFromOldToNew() {
        val old = SongColors(Color(0xFFB98A3E), Color(0xFF8FB7E8))
        val new = settledSongColors(tint, swatches)!!
        assertEquals(old, mixSongColors(old, new, 0f))
        assertEquals(new, mixSongColors(old, new, 1f))
        // Each colour moves one way only through Oklab, no detour through other hues.
        listOf<(SongColors) -> Color>({ it.primary }, { it.secondary }).forEach { pick ->
            val a = pick(old).convert(ColorSpaces.Oklab)
            val b = pick(new).convert(ColorSpaces.Oklab)
            var lastT = -1f
            for (i in 0..20) {
                val c = pick(mixSongColors(old, new, i / 20f)).convert(ColorSpaces.Oklab)
                // Where along a to b this colour is, by its largest component change.
                val axis = listOf(b.red - a.red, b.green - a.green, b.blue - a.blue).withIndex().maxBy { kotlin.math.abs(it.value) }
                val t = when (axis.index) {
                    0 -> (c.red - a.red) / axis.value
                    1 -> (c.green - a.green) / axis.value
                    else -> (c.blue - a.blue) / axis.value
                }
                assertTrue("moves forward", t >= lastT - 1e-3f)
                lastT = t
            }
        }
    }

    @Test
    fun theGoogleToneAlwaysCarriesWhiteWords() {
        listOf(Color(0xFFFFF59D), Color(0xFF8CE6A0), Color(0xFF2E5BFF), Color(0xFFE8C46A), Color(0xFF9E9E9E)).forEach { second ->
            val tone = secondaryToneForWhite(SongColors(Color(0xFFE8C46A), second))
            assertTrue("white on $tone", inkContrast(Color.White, tone) >= 4.5f)
        }
    }
}