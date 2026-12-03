package com.music.bitchord.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.music.bitchord.ui.theme.rememberNowPlayingTintTarget
import kotlinx.coroutines.delay

/**
 * The playing song's two colours, as the whole app shows them: [primary], the
 * accent the Material You player's buttons and chips are made from (the
 * sleeve's accent, as the seek bar wears it), and [secondary], its second
 * colour off the same sleeve (the play button's). Everything else (the dark
 * and light fills, the queue, the Color ground, the Google theme's mini
 * player, tab pill and die) is worked out from these two.
 */
@Immutable
data class SongColors(val primary: Color, val secondary: Color)

/**
 * The one place the playing song's colours are kept. [shown] is what is on
 * screen this frame: when a new song's colours are known it moves to them in
 * one ease, every colour together, from wherever it is. Every piece that
 * wears the song's colours reads it, so none can be at another point of the
 * change, and none shows a colour the song never had.
 */
object SongPalette {
    var shown by mutableStateOf<SongColors?>(null)
        internal set
}

/** How long the colours take to move from one song's to the next's. */
const val SONG_PALETTE_FADE_MS = 600

/** How long a new song's colours are waited on, so a quick run of skips lands on the last. */
const val SONG_PALETTE_SETTLE_MS = 150L

/** The player's accent for the sleeve accent [tint]: as the seek bar and the Material You buttons wear it. */
fun playerAccentFor(tint: Color): Color = waveAccentsFor(tint).let { lerp(it.accent, it.light, 0.4f) }

/**
 * A song's colours once both are known: its sleeve's accent ([tint]) and its
 * sleeve's colours ([swatches]); null while either is still being read, so
 * nothing half-read (no stock colour, no last song's, no colour guessed off a
 * primary not yet known) is ever a target.
 */
fun settledSongColors(tint: Color?, swatches: List<Color>?): SongColors? {
    if (tint == null || swatches == null) return null
    val primary = playerAccentFor(tint)
    return SongColors(primary, squiggleSecondary(primary, swatches))
}

/** [from] eased [fraction] of the way to [to], each colour in Oklab (as Compose mixes colours). */
fun mixSongColors(from: SongColors, to: SongColors, fraction: Float): SongColors = SongColors(
    primary = lerp(from.primary, to.primary, fraction),
    secondary = lerp(from.secondary, to.secondary, fraction),
)

/**
 * Keeps [SongPalette] for the song whose sleeve is [artworkUrl]: waits for
 * both its colours to be read, waits [SONG_PALETTE_SETTLE_MS] more for a
 * newer song, then eases [SongPalette.shown] to them over
 * [SONG_PALETTE_FADE_MS] from where it is. A new target mid-way starts again
 * from the colours on screen. Composed once, at the app's root.
 */
@Composable
fun PublishSongPalette(artworkUrl: String?, reduceAnimation: Boolean) {
    val tint = rememberNowPlayingTintTarget(artworkUrl)
    val palette = rememberArtworkColorsOrNull(artworkUrl)
    val target = remember(tint, palette) { settledSongColors(tint, palette?.let { it.art + it.colors }) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target, reduceAnimation) {
        val to = target ?: return@LaunchedEffect
        val from = SongPalette.shown
        if (from == null || reduceAnimation) {
            SongPalette.shown = to
            return@LaunchedEffect
        }
        if (from == to) return@LaunchedEffect
        delay(SONG_PALETTE_SETTLE_MS)
        // From what is on screen now, which a change cut short left mid-way.
        val start = SongPalette.shown ?: from
        progress.snapTo(0f)
        progress.animateTo(1f, tween(SONG_PALETTE_FADE_MS, easing = FastOutSlowInEasing)) {
            SongPalette.shown = mixSongColors(start, to, value)
        }
    }
}

/**
 * The song's second colour as the Google theme's mini player, selected tab
 * and die wear it: the play button's dark tone (as the Material You player's
 * dark scheme fills it), darkened further only if white words would not read
 * on it at 4.5:1, so their words are always white.
 */
fun secondaryToneForWhite(colors: SongColors): Color {
    val primaryFill = materialYouFill(colors.primary, dark = true)
    var out = materialYouSecondFill(primaryFill, colors.secondary, dark = true).copy(alpha = 1f)
    var steps = 0
    while (inkContrast(Color.White, out) < MIN_INK_CONTRAST && steps < 60) {
        out = lerp(out, Color.Black, 0.04f)
        steps++
    }
    return out
}

/** The song's colours where the Google quick theme takes the whole app's from the player; null otherwise. */
@Composable
fun googleSongColors(): SongColors? {
    val google by com.music.bitchord.data.settings.DialSettings.googleTheme.collectAsState()
    return if (google) SongPalette.shown else null
}