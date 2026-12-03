package com.music.bitchord

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.music.bitchord.ui.components.PageChromeAccent
import com.music.bitchord.ui.components.detailButtonFill
import com.music.bitchord.ui.player.inkContrast
import com.music.bitchord.ui.player.tonalInk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Solid style on a page in its own colours: the bars follow the page on top; its buttons a darker solid tone. */
class PageChromeAccentTest {

    @Test
    fun theBarsFollowThePageOnTopAndComeBack() {
        val album = Any()
        val artist = Any()
        val olive = Color(0xFFB5B060)
        val blue = Color(0xFF2E5BFF)
        PageChromeAccent.set(album, olive)
        assertEquals(olive, PageChromeAccent.current)
        PageChromeAccent.set(artist, blue)
        assertEquals(blue, PageChromeAccent.current)
        // The page under it, as the one on top goes.
        PageChromeAccent.clear(artist)
        assertEquals(olive, PageChromeAccent.current)
        PageChromeAccent.clear(album)
        assertNull(PageChromeAccent.current)
    }

    @Test
    fun theButtonsAreADarkerSolidToneWithWordsThatRead() {
        listOf(
            Color(0xFFB5B060), Color(0xFFE8C46A), Color(0xFF7FA8FF), Color(0xFFFF7FAA),
            Color(0xFF2E5BFF), Color(0xFF3E2723), Color(0xFF8CE6A0),
        ).forEach { accent ->
            val fill = detailButtonFill(accent)
            assertTrue("darker than $accent", fill.luminance() <= accent.luminance())
            assertTrue("glyph on $accent", inkContrast(tonalInk(fill), fill) >= 4.5f)
        }
    }
}