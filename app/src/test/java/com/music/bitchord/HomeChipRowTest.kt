package com.music.bitchord

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The row of category chips held over Home: where it starts as the mark goes
 * from beside the chips up into the top bar.
 */
class HomeChipRowTest {

    // In px, as on a phone at 3 px to the dp: the page margin 16 dp, the mark 45 dp wide, 14 dp after it.
    private val margin = 48f
    private val besideMark = 225f

    @Test
    fun `beside the mark the first chip is where it always was`() {
        val start = chipRowStart(besideMark, margin, rise = 0f)

        // The row starts its lead-in before the first chip.
        assertEquals(besideMark, start + margin, 0.001f)
    }

    @Test
    fun `with the mark in the top bar the row starts at the screen's edge`() {
        val start = chipRowStart(besideMark, margin, rise = 1f)

        // Nothing cuts the chips before the edge of the screen ...
        assertEquals(0f, start, 0.001f)
        // ... and the first chip rests at the page's margin.
        assertEquals(margin, start + margin, 0.001f)
    }

    @Test
    fun `the row moves over with the mark's rise`() {
        val half = chipRowStart(besideMark, margin, rise = 0.5f)

        assertEquals((besideMark + margin) / 2f, half + margin, 0.001f)
    }

    @Test
    fun `a rise past its ends is held to them`() {
        assertEquals(chipRowStart(besideMark, margin, 0f), chipRowStart(besideMark, margin, -0.4f), 0f)
        assertEquals(chipRowStart(besideMark, margin, 1f), chipRowStart(besideMark, margin, 1.7f), 0f)
    }

    @Test
    fun `the row never starts before the screen`() {
        assertEquals(0f, chipRowStart(besideMarkPx = 20f, leadInPx = margin, rise = 0f), 0f)
    }
}
