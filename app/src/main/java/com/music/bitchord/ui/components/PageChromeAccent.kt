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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AppStyle
import com.music.bitchord.ui.player.tonalInk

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

/** How long the bars take to turn to a page's colour, or back: slow enough to be seen as one change. */
const val PAGE_CHROME_MS = 750

/**
 * [content], a bar, in the colours of the page on top ([PageChromeAccent]) in
 * the Solid style: the page's accent as its Shuffle and save buttons wear it
 * ([detailButtonFill], darkened so white reads on it), with white words and
 * glyphs that never flip. The bar's colour and its words move together, in
 * one ease (Oklab, as Compose eases colours), from whatever they are showing
 * to the page's, and back to the theme's when the page closes.
 */
@Composable
fun PageChromeTheme(content: @Composable () -> Unit) {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    val target = PageChromeAccent.current.takeIf { solid }
    val base = MaterialTheme.colorScheme
    // Where the bars rest on a main tab: the theme's surface, or in the Google
    // theme its flat controls' own fill (see [googleSurfaceTone]).
    val rest = if (googleTheme()) googleSurfaceTone(base.background) else base.surface
    val spec = tween<Color>(PAGE_CHROME_MS, easing = FastOutSlowInEasing)
    val fill by animateColorAsState(target ?: rest, spec, label = "pageChromeFill")
    val ink by animateColorAsState(if (target != null) Color.White else base.onSurface, spec, label = "pageChromeInk")
    // At rest on a main tab: the theme as it is, nothing laid over it.
    if (target == null && fill == rest && ink == base.onSurface) {
        content()
        return
    }
    val scheme = base.copy(
        surface = fill,
        onSurface = ink,
        onBackground = ink,
        surfaceVariant = lerp(fill, ink, 0.14f),
        onSurfaceVariant = lerp(fill, ink, 0.78f),
        outline = lerp(fill, ink, 0.24f),
    )
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalPageChromeFill provides fill, content = content)
    }
}
/**
 * The bar's fill while it is in a page's colours (or easing out of them), for
 * the Google theme's flat controls, which otherwise wear their own fill.
 */
val LocalPageChromeFill = staticCompositionLocalOf<Color?> { null }

/** [base] with a bar of [fill]: the fill itself, white words, its quieter words and lines from those. */
fun accentBarScheme(base: ColorScheme, fill: Color): ColorScheme {
    val solid = fill.copy(alpha = 1f)
    val ink = Color.White
    return base.copy(
        surface = solid,
        onSurface = ink,
        onBackground = ink,
        surfaceVariant = lerp(solid, ink, 0.14f),
        onSurfaceVariant = lerp(solid, ink, 0.78f),
        outline = lerp(solid, ink, 0.24f),
    )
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
 * The page's buttons in the Solid style: Shuffle and save in one solid
 * [fill] (the page's accent, as Play wore it) with their glyphs colour
 * flipped ([ink]); Play white ([playFill]) with its word and glyph in the
 * accent made to read on white ([playInk]). Null keeps their glass.
 */
data class DetailButtonColors(val fill: Color, val ink: Color, val playFill: Color, val playInk: Color)

val LocalDetailButtonColors = staticCompositionLocalOf<DetailButtonColors?> { null }

/**
 * The page's accent laid as Play laid it: [accent] at [DETAIL_ACCENT_ALPHA]
 * over the page's [wash], one solid colour.
 */
fun detailButtonFill(accent: Color, wash: Color): Color =
    whiteReads(accent.copy(alpha = DETAIL_ACCENT_ALPHA).compositeOver(wash.copy(alpha = 1f)))

/**
 * [color] darkened, its hue and as much of its colour kept as can be, until
 * white words on it read at 4.5:1: the page's buttons and bars keep white
 * words whatever the page's colour.
 */
fun whiteReads(color: Color): Color {
    var out = color.copy(alpha = 1f)
    var steps = 0
    while (com.music.bitchord.ui.player.inkContrast(Color.White, out) < com.music.bitchord.ui.player.MIN_INK_CONTRAST && steps < 60) {
        out = lerp(out, Color.Black, 0.04f)
        steps++
    }
    return out
}

/** How much of the accent Play laid over the page (its fill). */
const val DETAIL_ACCENT_ALPHA = 0.70f

/** The page's buttons for [accent] over [wash]: see [DetailButtonColors]. */
fun detailButtonColors(accent: Color, wash: Color): DetailButtonColors {
    val fill = detailButtonFill(accent, wash)
    return DetailButtonColors(
        fill = fill,
        ink = Color.White,
        playFill = Color.White,
        playInk = com.music.bitchord.ui.player.readableOn(accent, Color.White, com.music.bitchord.ui.player.MIN_INK_CONTRAST),
    )
}

/** [content] with the page's buttons in [accent] over [wash] (see [DetailButtonColors]), in the Solid style. */
@Composable
fun ProvideDetailButtonColors(accent: Color, wash: Color, content: @Composable () -> Unit) {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    val colors = if (solid) remember(accent, wash) { detailButtonColors(accent, wash) } else null
    CompositionLocalProvider(LocalDetailButtonColors provides colors, content = content)
}