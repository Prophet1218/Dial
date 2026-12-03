package com.music.bitchord.data.settings

import com.music.bitchord.ui.components.DialTileStyle

/**
 * Settings › Appearance's Quick Themes: one tap sets the look of the whole
 * app to a preset. A preset only writes the settings it names; everything
 * else (accent colours, Reduce animation, the language...) stays as it is.
 */
enum class QuickTheme { DEFAULT, APPLE, GOOGLE }

/** Every setting a Quick Theme writes. */
data class QuickThemeValues(
    val themeMode: ThemeMode,
    val appFont: AppFont,
    /** The Allo font's axes; only applied with [AppFont.ALLO]. */
    val alloFont: AlloFontSettings,
    val appStyle: AppStyle,
    val ambientBackground: Boolean,
    /** "Dynamic Theme" (once "Match playing song"), under the ambient background. */
    val ambientFollowsArtwork: Boolean,
    val playerStyle: PlayerStyle,
    val progressBar: ProgressBarStyle,
    val miniPlayerShape: MiniPlayerShape,
    val dialTileStyle: DialTileStyle,
    val playerLayout: PlayerLayout,
)

object QuickThemes {
    fun values(theme: QuickTheme): QuickThemeValues = when (theme) {
        QuickTheme.DEFAULT -> QuickThemeValues(
            themeMode = ThemeMode.SYSTEM,
            appFont = AppFont.ALLO,
            alloFont = AlloFontSettings.DEFAULT,
            appStyle = AppStyle.FROST,
            ambientBackground = true,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            progressBar = ProgressBarStyle.GLOW,
            miniPlayerShape = MiniPlayerShape.SQUARED,
            dialTileStyle = DialTileStyle.EDGE,
            playerLayout = PlayerLayout.YT_MUSIC,
        )
        QuickTheme.APPLE -> QuickThemeValues(
            themeMode = ThemeMode.SYSTEM,
            appFont = AppFont.CLASSIC,
            alloFont = AlloFontSettings.DEFAULT,
            appStyle = AppStyle.GLASS,
            ambientBackground = true,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            // "Solid" progress bar: the Plain style, a solid line.
            progressBar = ProgressBarStyle.PLAIN,
            miniPlayerShape = MiniPlayerShape.CIRCULAR,
            dialTileStyle = DialTileStyle.GLASS,
            playerLayout = PlayerLayout.YT_MUSIC,
        )
        QuickTheme.GOOGLE -> QuickThemeValues(
            themeMode = ThemeMode.VIBRANT,
            appFont = AppFont.ALLO,
            alloFont = AlloFontSettings.DEFAULT.copy(roundness = GOOGLE_ROUNDNESS),
            appStyle = AppStyle.SOLID,
            // Off: the Google look is the flat page, not the coloured blobs.
            ambientBackground = false,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            progressBar = ProgressBarStyle.SQUIGGLE,
            miniPlayerShape = MiniPlayerShape.SQUARED,
            dialTileStyle = DialTileStyle.NONE,
            playerLayout = PlayerLayout.MATERIAL_YOU,
        )
    }

    /** The settings as they are now, in a preset's terms. */
    fun current(): QuickThemeValues = QuickThemeValues(
        themeMode = AppSettings.themeMode.value,
        appFont = CustomizationSettings.appFont.value,
        alloFont = CustomizationSettings.alloFont.value,
        appStyle = AppStyle.of(AppSettings.liquidGlass.value, AppSettings.reduceDynamicBlur.value),
        ambientBackground = CustomizationSettings.ambientBackground.value,
        ambientFollowsArtwork = CustomizationSettings.ambientFollowsArtwork.value,
        playerStyle = AppSettings.playerStyle.value,
        progressBar = CustomizationSettings.progressBarStyle.value,
        miniPlayerShape = CustomizationSettings.miniPlayerShape.value,
        dialTileStyle = CustomizationSettings.dialTileStyle.value,
        playerLayout = AppSettings.playerLayout.value,
    )

    /**
     * The preset [now] is, or null when it is none of them exactly. The Allo
     * axes count only while Allo is the font: with Classic they are unused.
     */
    fun matching(now: QuickThemeValues): QuickTheme? =
        QuickTheme.entries.firstOrNull { theme -> matches(values(theme), now) }

    internal fun matches(preset: QuickThemeValues, now: QuickThemeValues): Boolean {
        val fontsMatch = preset.appFont == now.appFont &&
            (preset.appFont != AppFont.ALLO || preset.alloFont == now.alloFont)
        return fontsMatch && preset.copy(alloFont = now.alloFont, appFont = now.appFont) == now
    }

    /** Writes every setting [theme] names, and nothing else. */
    fun apply(theme: QuickTheme) {
        val v = values(theme)
        AppSettings.setThemeMode(v.themeMode)
        CustomizationSettings.setAppFont(v.appFont)
        if (v.appFont == AppFont.ALLO) CustomizationSettings.setAlloFont(v.alloFont)
        AppSettings.setAppStyle(v.appStyle)
        CustomizationSettings.setAmbientBackground(v.ambientBackground)
        CustomizationSettings.setAmbientFollowsArtwork(v.ambientFollowsArtwork)
        AppSettings.setPlayerStyle(v.playerStyle)
        // The layout first: a switch into Material You would set its own seek bar.
        AppSettings.setPlayerLayout(v.playerLayout)
        CustomizationSettings.setProgressBarStyle(v.progressBar)
        CustomizationSettings.setMiniPlayerShape(v.miniPlayerShape)
        CustomizationSettings.setDialTileStyle(v.dialTileStyle)
    }

    private const val GOOGLE_ROUNDNESS = 100
}
