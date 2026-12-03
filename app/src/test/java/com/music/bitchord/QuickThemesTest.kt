package com.music.bitchord

import com.music.bitchord.data.settings.AlloFontSettings
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.AppStyle
import com.music.bitchord.data.settings.MiniPlayerShape
import com.music.bitchord.data.settings.PlayerLayout
import com.music.bitchord.data.settings.PlayerStyle
import com.music.bitchord.data.settings.ProgressBarStyle
import com.music.bitchord.data.settings.QuickTheme
import com.music.bitchord.data.settings.QuickThemes
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.ui.components.DialTileStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Appearance's Quick Themes: what each sets, and which one is on. */
class QuickThemesTest {

    @Test
    fun defaultTheme() {
        val v = QuickThemes.values(QuickTheme.DEFAULT)
        assertEquals(ThemeMode.SYSTEM, v.themeMode)
        assertEquals(AppFont.ALLO, v.appFont)
        assertEquals(AlloFontSettings.DEFAULT, v.alloFont)
        assertEquals(AppStyle.FROST, v.appStyle)
        assertTrue(v.ambientBackground)
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(PlayerStyle.FOLLOW_APP, v.playerStyle)
        assertEquals(ProgressBarStyle.GLOW, v.progressBar)
        assertEquals(MiniPlayerShape.SQUARED, v.miniPlayerShape)
        assertEquals(DialTileStyle.EDGE, v.dialTileStyle)
        assertEquals(PlayerLayout.YT_MUSIC, v.playerLayout)
    }

    @Test
    fun appleTheme() {
        val v = QuickThemes.values(QuickTheme.APPLE)
        assertEquals(ThemeMode.SYSTEM, v.themeMode)
        assertEquals(AppFont.CLASSIC, v.appFont)
        assertEquals(AppStyle.GLASS, v.appStyle)
        assertTrue(v.ambientBackground)
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(PlayerStyle.FOLLOW_APP, v.playerStyle)
        assertEquals(ProgressBarStyle.PLAIN, v.progressBar)
        assertEquals(MiniPlayerShape.CIRCULAR, v.miniPlayerShape)
        assertEquals(DialTileStyle.GLASS, v.dialTileStyle)
        assertEquals(PlayerLayout.YT_MUSIC, v.playerLayout)
    }

    @Test
    fun googleTheme() {
        val v = QuickThemes.values(QuickTheme.GOOGLE)
        assertEquals(ThemeMode.VIBRANT, v.themeMode)
        assertEquals(AppFont.ALLO, v.appFont)
        assertEquals(100, v.alloFont.roundness)
        assertEquals(AlloFontSettings.DEFAULT.weight, v.alloFont.weight)
        assertEquals(AppStyle.SOLID, v.appStyle)
        assertFalse(v.ambientBackground)
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(ProgressBarStyle.SQUIGGLE, v.progressBar)
        assertEquals(MiniPlayerShape.CIRCULAR, v.miniPlayerShape)
        assertEquals(DialTileStyle.NONE, v.dialTileStyle)
        assertEquals(PlayerLayout.MATERIAL_YOU, v.playerLayout)
    }

    @Test
    fun eachPresetIsRecognisedAndAChangeEndsIt() {
        QuickTheme.entries.forEach { theme ->
            assertEquals(theme, QuickThemes.matching(QuickThemes.values(theme)))
        }
        val changed = QuickThemes.values(QuickTheme.DEFAULT).copy(progressBar = ProgressBarStyle.WAVE)
        assertNull(QuickThemes.matching(changed))
        val rounder = QuickThemes.values(QuickTheme.DEFAULT).copy(alloFont = AlloFontSettings(roundness = 80))
        assertNull(QuickThemes.matching(rounder))
    }

    @Test
    fun classicIgnoresTheUnusedAlloAxes() {
        // With Classic the Allo settings are not in use, so they do not stop Apple matching.
        val apple = QuickThemes.values(QuickTheme.APPLE).copy(alloFont = AlloFontSettings(weight = 120, roundness = 10))
        assertEquals(QuickTheme.APPLE, QuickThemes.matching(apple))
    }

    @Test
    fun aPickedPresetHoldsUntilOneOfItsSettingsChanges() {
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active("GOOGLE", google))
        // Changed: Custom.
        assertNull(QuickThemes.active("GOOGLE", google.copy(progressBar = ProgressBarStyle.WAVE)))
        // Custom picked, even on a preset's very settings.
        assertNull(QuickThemes.active(QuickThemes.CUSTOM, google))
        // Never picked: the settings name it, as before.
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active(null, google))
        assertNull(QuickThemes.active(null, google.copy(progressBar = ProgressBarStyle.WAVE)))
    }

    @Test
    fun aSavedCustomThemeComesBackWhole() {
        val custom = com.music.bitchord.data.settings.CustomThemeValues(
            values = QuickThemes.values(QuickTheme.APPLE).copy(
                progressBar = ProgressBarStyle.WAVE,
                alloFont = AlloFontSettings(weight = 120, roundness = 80, opticalSize = 30),
            ),
            materialYouScheme = com.music.bitchord.data.settings.MaterialYouScheme.LIGHT,
            luckyDieStyle = com.music.bitchord.data.settings.LuckyDieStyle.entries.last(),
            miniPlayerColor = com.music.bitchord.data.settings.MiniPlayerColor.DEFAULT,
        )
        assertEquals(custom, QuickThemes.decodeCustom(QuickThemes.encodeCustom(custom)))
    }

    @Test
    fun googleSetsTheCircleButLeavesTheShapeFree() {
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        val squared = google.copy(miniPlayerShape = MiniPlayerShape.SQUARED)
        // Changed after: still Google.
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active("GOOGLE", squared))
        assertEquals(QuickTheme.GOOGLE, QuickThemes.matching(squared))
        assertFalse(QuickThemes.heldMiniShape(QuickTheme.GOOGLE))
        // Default and Apple hold theirs.
        assertTrue(QuickThemes.heldMiniShape(QuickTheme.APPLE))
        val apple = QuickThemes.values(QuickTheme.APPLE)
        assertNull(QuickThemes.active("APPLE", apple.copy(miniPlayerShape = MiniPlayerShape.SQUARED)))
    }}
