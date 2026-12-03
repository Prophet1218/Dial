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
            // A default the theme sets, not one it holds: see [heldMiniShape].
            miniPlayerShape = MiniPlayerShape.CIRCULAR,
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
        QuickTheme.entries.firstOrNull { theme -> matchesTheme(theme, now) }

    /**
     * Whether [theme] holds its Mini Player Shape: Default and Apple do;
     * Google only sets its circle when picked, and the shape can be changed
     * after without leaving it (nor is it greyed with it).
     */
    fun heldMiniShape(theme: QuickTheme): Boolean = theme != QuickTheme.GOOGLE

    /** Whether the settings [now] are [theme]'s, its free defaults ([heldMiniShape]) aside. */
    fun matchesTheme(theme: QuickTheme, now: QuickThemeValues): Boolean {
        val preset = values(theme)
        val seen = if (heldMiniShape(theme)) now else now.copy(miniPlayerShape = preset.miniPlayerShape)
        return matches(preset, seen)
    }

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

    /** The stored pick that means Custom. */
    const val CUSTOM = "CUSTOM"

    /**
     * The preset the app is in, or null for Custom: the preset last picked
     * ([stored]) while its settings still all hold in [now]; Custom once
     * picked, or once one of them is changed. Never picked (an older install),
     * the preset the settings match, if any.
     */
    fun active(stored: String?, now: QuickThemeValues): QuickTheme? = when (stored) {
        null -> matching(now)
        CUSTOM -> null
        else -> QuickTheme.entries.firstOrNull { it.name == stored }?.takeIf { matchesTheme(it, now) }
    }

    /** Picks [theme]: applies it and remembers the pick. The saved Custom theme is left as it is. */
    fun select(theme: QuickTheme) {
        apply(theme)
        CustomizationSettings.setQuickThemeSelected(theme.name)
    }

    /** Picks Custom: back to the saved Custom theme where there is one; else the settings stay, now free to change. */
    fun selectCustom() {
        CustomizationSettings.setQuickThemeSelected(CUSTOM)
        CustomizationSettings.customTheme.value?.let { decodeCustom(it) }?.let { applyCustom(it) }
    }

    /** Saves the settings as they are as the Custom theme. */
    fun saveCustom() {
        CustomizationSettings.setCustomTheme(encodeCustom(currentCustom()))
    }

    /** The settings as they are now, everything a Custom theme keeps. */
    fun currentCustom(): CustomThemeValues = CustomThemeValues(
        values = current(),
        materialYouScheme = AppSettings.materialYouScheme.value,
        luckyDieStyle = DialSettings.luckyDieStyle.value,
        miniPlayerColor = CustomizationSettings.miniPlayerColor.value,
    )

    fun applyCustom(custom: CustomThemeValues) {
        val v = custom.values
        AppSettings.setThemeMode(v.themeMode)
        CustomizationSettings.setAppFont(v.appFont)
        CustomizationSettings.setAlloFont(v.alloFont)
        AppSettings.setAppStyle(v.appStyle)
        CustomizationSettings.setAmbientBackground(v.ambientBackground)
        CustomizationSettings.setAmbientFollowsArtwork(v.ambientFollowsArtwork)
        AppSettings.setPlayerStyle(v.playerStyle)
        AppSettings.setPlayerLayout(v.playerLayout)
        CustomizationSettings.setProgressBarStyle(v.progressBar)
        CustomizationSettings.setMiniPlayerShape(v.miniPlayerShape)
        CustomizationSettings.setDialTileStyle(v.dialTileStyle)
        AppSettings.setMaterialYouScheme(custom.materialYouScheme)
        DialSettings.setLuckyDieStyle(custom.luckyDieStyle)
        CustomizationSettings.setMiniPlayerColor(custom.miniPlayerColor)
    }

    /** One line of key=value pairs: names for the choices, numbers for the font's axes. */
    fun encodeCustom(c: CustomThemeValues): String = listOf(
        "theme" to c.values.themeMode.name,
        "font" to c.values.appFont.name,
        "weight" to c.values.alloFont.weight.toString(),
        "roundness" to c.values.alloFont.roundness.toString(),
        "optical" to c.values.alloFont.opticalSize.toString(),
        "style" to c.values.appStyle.name,
        "ambient" to c.values.ambientBackground.toString(),
        "dynamic" to c.values.ambientFollowsArtwork.toString(),
        "player" to c.values.playerStyle.name,
        "bar" to c.values.progressBar.name,
        "mini" to c.values.miniPlayerShape.name,
        "tile" to c.values.dialTileStyle.name,
        "layout" to c.values.playerLayout.name,
        "my" to c.materialYouScheme.name,
        "die" to c.luckyDieStyle.name,
        "miniColor" to c.miniPlayerColor.name,
    ).joinToString(";") { (k, v) -> "$k=$v" }

    /** Reads [encodeCustom]'s line back; anything missing or unknown is taken from the settings as they are. */
    fun decodeCustom(line: String): CustomThemeValues? {
        val map = line.split(";").mapNotNull { part ->
            part.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
        }.toMap()
        if (map.isEmpty()) return null
        val now = runCatching { currentCustom() }.getOrNull() ?: return null
        val v = now.values
        fun <E : Enum<E>> pick(key: String, entries: List<E>, fallback: E): E =
            entries.firstOrNull { it.name == map[key] } ?: fallback
        return CustomThemeValues(
            values = QuickThemeValues(
                themeMode = pick("theme", ThemeMode.entries, v.themeMode),
                appFont = pick("font", AppFont.entries, v.appFont),
                alloFont = AlloFontSettings(
                    weight = map["weight"]?.toIntOrNull() ?: v.alloFont.weight,
                    roundness = map["roundness"]?.toIntOrNull() ?: v.alloFont.roundness,
                    opticalSize = map["optical"]?.toIntOrNull() ?: v.alloFont.opticalSize,
                ),
                appStyle = pick("style", AppStyle.entries, v.appStyle),
                ambientBackground = map["ambient"]?.toBooleanStrictOrNull() ?: v.ambientBackground,
                ambientFollowsArtwork = map["dynamic"]?.toBooleanStrictOrNull() ?: v.ambientFollowsArtwork,
                playerStyle = pick("player", PlayerStyle.entries, v.playerStyle),
                progressBar = pick("bar", ProgressBarStyle.entries, v.progressBar),
                miniPlayerShape = pick("mini", MiniPlayerShape.entries, v.miniPlayerShape),
                dialTileStyle = pick("tile", DialTileStyle.entries, v.dialTileStyle),
                playerLayout = pick("layout", PlayerLayout.entries, v.playerLayout),
            ),
            materialYouScheme = pick("my", MaterialYouScheme.entries, now.materialYouScheme),
            luckyDieStyle = pick("die", LuckyDieStyle.entries, now.luckyDieStyle),
            miniPlayerColor = pick("miniColor", MiniPlayerColor.entries, now.miniPlayerColor),
        )
    }
}

/** A saved Custom theme: every setting a preset writes, and the few more the listener tunes with them. */
data class CustomThemeValues(
    val values: QuickThemeValues,
    val materialYouScheme: MaterialYouScheme,
    val luckyDieStyle: LuckyDieStyle,
    val miniPlayerColor: MiniPlayerColor,
)
