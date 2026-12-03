package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AppStyle
import com.music.bitchord.ui.player.tonalInk
import com.music.bitchord.ui.theme.vibrantScheme

/**
 * The accent of the page on top, where it wears its artwork's colours (an
 * album, a playlist, an artist): the Solid style's bars (the tab bar, the
 * mini player, the top pills) take it on while the page is up. Kept by
 * owner, the page on top last: a page only takes back what it put there.
 */
object PageChromeAccent {
    private val pages = mutableStateListOf<Pair<Any, Color>>()

    /** The accent of the page on top, or null on the main tabs. */
    val current: Color? get() = pages.lastOrNull()?.second

    fun set(owner: Any, accent: Color) {
        val at = pages.indexOfFirst { it.first === owner }
        if (at >= 0) pages[at] = owner to accent else pages += owner to accent
    }

    fun clear(owner: Any) {
        pages.removeAll { it.first === owner }
    }
}

/** How long the bars take to turn to a page's colour, or back. */
private const val PAGE_CHROME_MS = 320

/**
 * [content], a bar, in the colours of the page on top ([PageChromeAccent]) in
 * the Solid style: the Vibrant theme's own colours for that accent
 * ([vibrantScheme]), so the bar is as deep in it as the Vibrant theme's bars
 * are in a song's. The change is eased in and out as a page opens and
 * closes. On the main tabs, and in Glass or Frost, the theme is as it is.
 */
@Composable
fun PageChromeTheme(content: @Composable () -> Unit) {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    val target = PageChromeAccent.current.takeIf { solid }
    // The last page colour, held while the bars ease back from it.
    var held by remember { mutableStateOf(target) }
    if (target != null) held = target
    val share by animateFloatAsState(
        targetValue = if (target != null) 1f else 0f,
        animationSpec = tween(PAGE_CHROME_MS, easing = FastOutSlowInEasing),
        label = "pageChromeShare",
    )
    val accent by animateColorAsState(
        targetValue = held ?: Color.Black,
        animationSpec = tween(PAGE_CHROME_MS, easing = FastOutSlowInEasing),
        label = "pageChromeAccent",
    )
    if (share <= 0f || held == null) {
        content()
        return
    }
    val base = MaterialTheme.colorScheme
    val scheme = blendScheme(base, vibrantScheme(accent), share)
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        content()
    }
}

/** [from] turned [share] of the way to [to], in the colours a bar is drawn in. */
internal fun blendScheme(from: ColorScheme, to: ColorScheme, share: Float): ColorScheme = from.copy(
    background = lerp(from.background, to.background, share),
    onBackground = lerp(from.onBackground, to.onBackground, share),
    surface = lerp(from.surface, to.surface, share),
    onSurface = lerp(from.onSurface, to.onSurface, share),
    surfaceVariant = lerp(from.surfaceVariant, to.surfaceVariant, share),
    onSurfaceVariant = lerp(from.onSurfaceVariant, to.onSurfaceVariant, share),
    outline = lerp(from.outline, to.outline, share),
)

/**
 * The Shuffle and save circles on a page of [accent] in the Solid style: one
 * solid, darker tone of the accent (no glass, no gradient), with its glyphs
 * colour flipped onto it. Null keeps their glass.
 */
data class DetailButtonColors(val fill: Color, val ink: Color)

val LocalDetailButtonColors = staticCompositionLocalOf<DetailButtonColors?> { null }

/** See [DetailButtonColors]: the accent, its hue and saturation kept, much darker. */
fun detailButtonFill(accent: Color): Color {
    val r = accent.red
    val g = accent.green
    val b = accent.blue
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
    val l0 = (mx + mn) / 2f
    val d = mx - mn
    val s0 = if (d == 0f) 0f else (d / (1f - kotlin.math.abs(2f * l0 - 1f))).coerceIn(0f, 1f)
    val h = when {
        d == 0f -> 0f
        mx == r -> 60f * (((g - b) / d) % 6f)
        mx == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }.let { (it + 360f) % 360f }
    val s = if (s0 < 0.08f) s0 else s0.coerceIn(0.35f, 0.85f)
    val l = (l0 * DETAIL_BUTTON_DARKEN).coerceIn(0.10f, DETAIL_BUTTON_MAX_LIGHTNESS)
    return Color.hsl(h, s, l)
}

/** How much of the accent's lightness the buttons keep, and the most they may have. */
private const val DETAIL_BUTTON_DARKEN = 0.55f
private const val DETAIL_BUTTON_MAX_LIGHTNESS = 0.32f

/** [content] with the page's Shuffle and save circles in [accent]'s darker tone, in the Solid style. */
@Composable
fun ProvideDetailButtonColors(accent: Color, content: @Composable () -> Unit) {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    val colors = if (solid) {
        remember(accent) { detailButtonFill(accent).let { DetailButtonColors(it, tonalInk(it)) } }
    } else {
        null
    }
    CompositionLocalProvider(LocalDetailButtonColors provides colors, content = content)
}
