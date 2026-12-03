package com.music.bitchord.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
 * Quick Themes, at the top of Appearance: Default, Apple and Google in the
 * tabs, each setting the look of the whole app in one tap (see [QuickThemes]);
 * under them Custom, the listener's own, with Save to its right. Custom is
 * picked whenever no preset is (picked, or one of a preset's settings
 * changed), and the tabs then show none; Save keeps the settings as they are
 * as the Custom theme, which picking Custom again brings back.
 */
@Composable
internal fun QuickThemesRow(title: String) {
    val active = activeQuickTheme()
    val context = LocalContext.current
    val savedText = stringResource(R.string.saved)
    Column {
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
            onSelect = { QuickThemes.select(QuickTheme.entries[it]) },
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 10.dp),
        )
        Row(
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterChip(
                selected = active == null,
                onClick = { QuickThemes.selectCustom() },
                label = { Text(stringResource(R.string.eq_preset_custom)) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.weight(1f),
            )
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
}