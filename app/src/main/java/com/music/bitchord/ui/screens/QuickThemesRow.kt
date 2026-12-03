package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AppStyle
import com.music.bitchord.data.settings.CustomizationSettings
import com.music.bitchord.data.settings.QuickTheme
import com.music.bitchord.data.settings.QuickThemeValues
import com.music.bitchord.data.settings.QuickThemes

/**
 * Quick Themes, at the top of Appearance: Default, Apple and Google, each
 * setting the look of the whole app in one tap (see [QuickThemes]). The
 * preset the settings are exactly at is marked; after any change of one of
 * its settings, none is.
 */
@Composable
internal fun QuickThemesRow(title: String) {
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
    val active = QuickThemes.matching(
        QuickThemeValues(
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
        ),
    )
    SettingsRow(
        icon = Icons.Rounded.Palette,
        title = title,
        subtitle = stringResource(R.string.quick_themes_subtitle),
    )
    SegmentedControl(
        options = listOf(
            stringResource(R.string.player_theme_default),
            stringResource(R.string.quick_theme_apple),
            stringResource(R.string.quick_theme_google),
        ),
        selectedIndex = active?.let { QuickTheme.entries.indexOf(it) } ?: -1,
        onSelect = { QuickThemes.apply(QuickTheme.entries[it]) },
        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
    )
}
