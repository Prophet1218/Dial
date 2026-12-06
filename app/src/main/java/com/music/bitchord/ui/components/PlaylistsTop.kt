package com.music.bitchord.ui.components

import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.CustomizationSettings
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.ui.icons.BitChordIcons

/**
 * The Playlists page's top right, where the ⋯ goes on the other pages: the
 * grid's columns, one tap switching between three across and two (the glyph
 * shows the layout a tap gives), and, with Spotify signed in, Spotify's own
 * page of the account's playlists.
 */

/** Whether Spotify is signed in: its web player cookie is there. */
@Composable
fun spotifySignedIn(): Boolean = AppSettings.spotifySpdcToken.collectAsStateWithLifecycle().value.isNotBlank()

/** The buttons themselves: Spotify (signed in only) left of the columns toggle. */
@Composable
fun PlaylistsTopActions(onSpotify: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val haptics = com.music.bitchord.ui.haptics.rememberHaptics()
    if (spotifySignedIn()) {
        IconButton(onClick = onSpotify) {
            Icon(
                painter = org.jetbrains.compose.resources.painterResource(Res.drawable.spotify_logo),
                contentDescription = stringResource(R.string.spotify),
                tint = ink,
                modifier = Modifier.size(22.dp),
            )
        }
    }
    val columns by CustomizationSettings.playlistsGridColumns.collectAsStateWithLifecycle()
    val next = nextGridColumns(columns)
    IconButton(onClick = {
        haptics.play(com.music.bitchord.ui.haptics.Haptic.Select)
        CustomizationSettings.setPlaylistsGridColumns(next)
    }) {
        // The layout a tap gives: four big squares for two across, nine for three.
        androidx.compose.animation.Crossfade(targetState = next, label = "gridColumns") { target ->
            Icon(
                if (target == 2) BitChordIcons.GridView else androidx.compose.material.icons.Icons.Rounded.Apps,
                contentDescription = stringResource(if (target == 2) R.string.grid_show_two_columns else R.string.grid_show_three_columns),
                tint = ink,
            )
        }
    }
}

/** The columns a tap on the toggle gives from [columns]: three and two in turn. Pure. */
fun nextGridColumns(columns: Int): Int = if (columns == 3) 2 else 3
