package com.music.bitchord.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.bitchord.R
import com.music.bitchord.data.settings.QuickTheme
import com.music.bitchord.data.settings.QuickThemes

/**
 * Quick Themes, at the top of Appearance: Default, Apple and Google, each
 * setting the look of the whole app in one tap (see [QuickThemes]), and
 * Custom, the listener's own. Custom is marked whenever no preset is (picked,
 * or one of a preset's settings changed); Save beside it keeps the settings
 * as they are as the Custom theme, which picking Custom again brings back.
 */
@Composable
internal fun QuickThemesRow(title: String) {
    val active = activeQuickTheme()
    val context = LocalContext.current
    val savedText = stringResource(R.string.saved)
    SettingsRow(
        icon = Icons.Rounded.Palette,
        title = title,
        subtitle = stringResource(R.string.quick_themes_subtitle),
    )
    Row(
        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.player_theme_default),
                    stringResource(R.string.quick_theme_apple),
                    stringResource(R.string.quick_theme_google),
                    stringResource(R.string.eq_preset_custom),
                ),
                // The presets in their order, then Custom.
                selectedIndex = active?.let { QuickTheme.entries.indexOf(it) } ?: QuickTheme.entries.size,
                onSelect = { index ->
                    if (index < QuickTheme.entries.size) {
                        QuickThemes.select(QuickTheme.entries[index])
                    } else {
                        QuickThemes.selectCustom()
                    }
                },
            )
        }
        // Saves while Custom is the theme; with a preset there is nothing of the listener's to keep.
        FilledTonalButton(
            onClick = {
                QuickThemes.saveCustom()
                Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show()
            },
            enabled = active == null,
            shape = RoundedCornerShape(50),
        ) {
            Text(stringResource(R.string.save))
        }
    }
}