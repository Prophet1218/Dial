package com.music.bitchord.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AppStyle
import com.music.bitchord.data.settings.CustomizationSettings
import com.music.bitchord.data.settings.QuickTheme
import com.music.bitchord.data.settings.QuickThemeValues
import com.music.bitchord.data.settings.QuickThemes

/** Every setting a Quick Theme writes, as it is now, read so a change of any recomposes. */
@Composable
internal fun currentQuickThemeValues(): QuickThemeValues {
    val themeMode by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by CustomizationSettings.appFont.collectAsStateWithLifecycle()
    val alloFont by CustomizationSettings.alloFont.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val ambient by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
    val ambientFollows by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val playerStyle by AppSettings.playerStyle.collectAsStateWithLifecycle()
    val progressBar by CustomizationSettings.progressBarStyle.collectAsStateWithLifecycle()
    val miniShape by CustomizationSettings.miniPlayerShape.collectAsStateWithLifecycle()
    val dialTile by CustomizationSettings.dialTileStyle.collectAsStateWithLifecycle()
    val playerLayout by AppSettings.playerLayout.collectAsStateWithLifecycle()
    return QuickThemeValues(
        themeMode = themeMode,
        appFont = appFont,
        alloFont = alloFont,
        appStyle = AppStyle.of(liquidGlass, reduceDynamicBlur),
        ambientBackground = ambient,
        ambientFollowsArtwork = ambientFollows,
        playerStyle = playerStyle,
        progressBar = progressBar,
        miniPlayerShape = miniShape,
        dialTileStyle = dialTile,
        playerLayout = playerLayout,
    )
}

/** The Quick Theme the app is in now, or null for Custom (see [QuickThemes.active]). */
@Composable
fun activeQuickTheme(): QuickTheme? {
    val stored by CustomizationSettings.quickThemeSelected.collectAsStateWithLifecycle()
    return QuickThemes.active(stored, currentQuickThemeValues())
}
