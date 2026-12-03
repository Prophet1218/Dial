package com.music.bitchord.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.CustomizationSettings
import com.music.bitchord.data.settings.MiniPlayerColor
import com.music.bitchord.data.settings.QuickTheme
import com.music.bitchord.ui.player.accentSubtext
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.player.squiggleSecondary
import com.music.bitchord.ui.player.tonalInk
import com.music.bitchord.ui.screens.activeQuickTheme

/**
 * The app's second accent: the Secondary Color picked in Settings while
 * Dynamic Theme is off, else the second colour of the cover at
 * [artworkUrl] next to [primary], as the player's play button has it.
 */
@Composable
fun rememberAppSecondaryAccent(primary: Color, artworkUrl: String?): Color {
    val follows by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val picked by CustomizationSettings.appColorSecondary.collectAsStateWithLifecycle()
    val palette = rememberArtworkColors(artworkUrl)
    val chosen = picked
    if (!follows && chosen != null) return Color(chosen)
    return remember(primary, palette) { squiggleSecondary(primary, palette.art + palette.colors) }
}

/**
 * The mini player's fill with the Google quick theme and its Color on Accent:
 * the app's second accent ([rememberAppSecondaryAccent]); null otherwise,
 * for the usual surface.
 */
@Composable
fun miniPlayerAccentFill(primary: Color, artworkUrl: String?): Color? {
    val choice by CustomizationSettings.miniPlayerColor.collectAsStateWithLifecycle()
    val google = activeQuickTheme() == QuickTheme.GOOGLE
    if (!google || choice != MiniPlayerColor.ACCENT) return null
    return rememberAppSecondaryAccent(primary, artworkUrl).copy(alpha = 1f)
}

/**
 * [content] on [fill]: its words and glyphs colour flipped ([tonalInk]), its
 * second lines a shade of the fill ([accentSubtext]), both at 4.5:1. A null
 * fill leaves the theme as it is.
 */
@Composable
fun MiniPlayerAccentTheme(fill: Color?, content: @Composable () -> Unit) {
    if (fill == null) {
        content()
        return
    }
    val base = MaterialTheme.colorScheme
    val scheme = remember(fill, base) {
        val ink = tonalInk(fill)
        base.copy(
            surface = fill,
            onBackground = ink,
            onSurface = ink,
            onSurfaceVariant = accentSubtext(fill),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        content()
    }
}
