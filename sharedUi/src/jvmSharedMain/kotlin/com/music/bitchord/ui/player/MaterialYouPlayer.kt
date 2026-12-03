package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.PlayerLayout
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.components.PlayPauseGlyph
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// The Material You player: the YT Music layout with these differences. The
// layout reads [isMaterialYouPlayer] where it differs, so nothing is copied.

/** Whether the player is in its Material You layout. */
@Composable
internal fun isMaterialYouPlayer(): Boolean {
    val layout by PlayerSettings.playerLayout.collectAsStateWithLifecycle()
    return layout == PlayerLayout.MATERIAL_YOU
}

// ── The play button's two shapes ─────────────────────────────────────────

/**
 * A squircle's radius at [theta] (radians), 1 across its flat sides: the
 * superellipse |x|^n + |y|^n = 1. [n] 4 gives the soft, continuous corners of
 * Material You's rounded square.
 */
fun squircleRadius(theta: Float, n: Float = SQUIRCLE_POWER): Float {
    val c = abs(cos(theta)).pow(n)
    val s = abs(sin(theta)).pow(n)
    return 1f / (c + s).pow(1f / n)
}

/**
 * The 12-sided cookie's radius at [theta]: round lobes and round valleys,
 * [depth] of the radius deep, peaking at 1.
 */
fun cookieRadius(theta: Float, lobes: Int = COOKIE_LOBES, depth: Float = COOKIE_DEPTH): Float =
    1f - depth * (0.5f - 0.5f * cos(lobes * theta))

/**
 * The play button's outline at [theta], [morph] of the way from the squircle
 * (0, paused) to the cookie (1, playing), as a share of half its box. Each
 * fills its box (the box itself grows with the morph: see [playButtonSizeDp]).
 */
fun playShapeRadius(theta: Float, morph: Float): Float {
    val t = morph.coerceIn(0f, 1f)
    val square = squircleRadius(theta) * SQUIRCLE_SCALE
    return square + (cookieRadius(theta) - square) * t
}

/**
 * Where a spin stops when the music does: the next upright angle on the way
 * round (clockwise), a quarter turn at most, so the squircle lands square.
 */
fun uprightAfter(degrees: Float): Float = ceil(degrees / 90f) * 90f

/** How far the cookie turns while playing, in degrees per second: one turn in [SPIN_SECONDS]. */
const val SPIN_DEGREES_PER_SECOND: Float = 360f / 14f

/** The corners of the four shaped controls, as percents: top start, top end, bottom end, bottom start. */
data class ControlCorners(val topStart: Int, val topEnd: Int, val bottomEnd: Int, val bottomStart: Int) {
    fun shape(): RoundedCornerShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
}

enum class MaterialYouControl { SHUFFLE, PREVIOUS, NEXT, REPEAT }

/**
 * Each control's corners: previous and next are rounded squares; shuffle and
 * repeat are too, with their outer side (shuffle's start, repeat's end)
 * rounded all the way, so the row reads as a pair of pills round the middle.
 */
fun materialYouCorners(control: MaterialYouControl): ControlCorners = when (control) {
    MaterialYouControl.PREVIOUS, MaterialYouControl.NEXT ->
        ControlCorners(SQUARE_CORNER, SQUARE_CORNER, SQUARE_CORNER, SQUARE_CORNER)
    MaterialYouControl.SHUFFLE -> ControlCorners(50, SQUARE_CORNER, SQUARE_CORNER, 50)
    MaterialYouControl.REPEAT -> ControlCorners(SQUARE_CORNER, 50, 50, SQUARE_CORNER)
}

/**
 * The ink for a glyph or a word on [fill], "colour flipped": the fill's own
 * hue, very dark on a light fill and very light on a dark one (whichever of
 * the two stands further from the fill), pushed on toward black or white
 * until it is at least [MIN_INK_CONTRAST] from the fill.
 */
fun tonalInk(fill: Color): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, _) = hslTriple(solid)
    val dark = Color.hsl(h, (s * 0.8f).coerceIn(0f, 0.7f), 0.15f)
    val light = Color.hsl(h, (s * 0.5f).coerceIn(0f, 0.6f), 0.94f)
    val darkWins = inkContrast(dark, solid) >= inkContrast(light, solid)
    var ink = if (darkWins) dark else light
    val pole = if (darkWins) Color.Black else Color.White
    var steps = 0
    while (inkContrast(ink, solid) < MIN_INK_CONTRAST && steps < 10) {
        ink = androidx.compose.ui.graphics.lerp(ink, pole, 0.35f)
        steps++
    }
    return ink
}

/** The least contrast between a control's fill and its glyph or word: WCAG's 4.5:1 for text. */
const val MIN_INK_CONTRAST: Float = 4.5f

/** WCAG's contrast ratio between [a] and [b]. */
fun inkContrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

private fun hslTriple(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
    val l = (mx + mn) / 2f
    val d = mx - mn
    if (d == 0f) return Triple(0f, 0f, l)
    val s = (d / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when (mx) {
        r -> 60f * (((g - b) / d) % 6f)
        g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return Triple((h + 360f) % 360f, s, l)
}

/**
 * The queue's card in Material You: the song's [accent] hue, well saturated,
 * at a medium-dark tone ([QUEUE_CARD_LIGHTNESS]): clearly coloured, not a
 * grey, and still dark enough for light words (see [tonalInk]).
 */
fun materialYouQueueCard(accent: Color): Color {
    val (h, s, _) = hslTriple(accent.copy(alpha = 1f))
    val saturation = if (s < 0.08f) s else (s * 0.85f).coerceIn(QUEUE_CARD_MIN_SATURATION, 0.8f)
    var card = Color.hsl(h, saturation, QUEUE_CARD_LIGHTNESS)
    // A very bright accent could lift it too far for white words: kept at 4.5:1.
    var steps = 0
    while (inkContrast(card, Color.White) < MIN_INK_CONTRAST && steps < 12) {
        card = androidx.compose.ui.graphics.lerp(card, Color.Black, 0.12f)
        steps++
    }
    return card
}

/** The queue card's tone, and the least saturation a coloured song gives it. */
const val QUEUE_CARD_LIGHTNESS: Float = 0.24f
private const val QUEUE_CARD_MIN_SATURATION = 0.4f

/**
 * The second line of words on [fill] (a menu's subtitles): the fill's own hue,
 * a dark shade of it on a bright fill and a light one on a dark fill (as
 * [tonalInk] picks), not grey, and still [MIN_INK_CONTRAST] from the fill.
 */
fun accentSubtext(fill: Color): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, _) = hslTriple(solid)
    val darkWords = tonalInk(solid).luminance() < solid.luminance()
    val sat = if (s < 0.08f) s else s.coerceIn(0.45f, 0.85f)
    return readableOn(Color.hsl(h, sat, if (darkWords) 0.32f else 0.80f), solid, MIN_INK_CONTRAST)
}

/**
 * [color] moved in lightness (its hue kept) away from [fill] until the two are
 * [min] apart: darker on a light fill, lighter on a dark one.
 */
fun readableOn(color: Color, fill: Color, min: Float): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, l0) = hslTriple(color.copy(alpha = 1f))
    val darker = solid.luminance() > 0.18f
    var l = l0
    var out = color.copy(alpha = 1f)
    var steps = 0
    while (inkContrast(out, solid) < min && steps < 40) {
        l = (if (darker) l - 0.025f else l + 0.025f).coerceIn(0f, 1f)
        out = Color.hsl(h, s, l)
        steps++
        if (l <= 0f || l >= 1f) break
    }
    return out
}

/** The least contrast for a checkmark, a switch or a button's fill against a menu's fill: 3:1. */
const val MIN_MARK_CONTRAST: Float = 3f

/**
 * The second accent on the Material You "…" menu of [fill]: the player's own
 * (its cover's second colour, as the play button has it), moved in lightness
 * until it stands at least [MIN_MARK_CONTRAST] from the menu's fill, for the
 * checkmarks and the button at the foot of a page.
 */
@Composable
fun materialYouSecondaryFor(fill: Color): Color {
    val palette = rememberArtworkColors(PlayerColorArt.url)
    return remember(fill, palette) {
        readableOn(squiggleSecondary(fill, palette.art + palette.colors), fill, MIN_MARK_CONTRAST)
    }
}

/** The accent tab where the queue pulls up: the controls' accent itself, solid. */
fun materialYouTabFill(accent: Color): Color = accent.copy(alpha = 1f)

/**
 * The ink of the words on the queue's tab at [open] (0 closed, 1 open): the
 * colour-flipped ink of the accent [tab] while closed, blended smoothly into
 * the light ink of the dark [card] as the sheet is pulled up.
 */
fun materialYouQueueInk(tab: Color, card: Color, open: Float): Color =
    androidx.compose.ui.graphics.lerp(tonalInk(tab), tonalInk(card), open.coerceIn(0f, 1f))

/**
 * The fill of the player's "…" menu in the Material You layout: the controls'
 * accent (as the YT Music layout derives it from the song's accent), solid.
 * Null in any other layout, which keeps its own menu.
 */
@Composable
fun materialYouMenuFill(): Color? {
    if (!isMaterialYouPlayer()) return null
    val accents = rememberWaveAccents(null)
    return androidx.compose.ui.graphics.lerp(accents.accent, accents.light, 0.4f).copy(alpha = 1f)
}

/** The ink on [fill]: see [tonalInk]. */
internal fun onColor(fill: Color): Color = tonalInk(fill)

// ── The transport ────────────────────────────────────────────────────────

/**
 * Shuffle, previous, play or pause, next and repeat, in Material You's
 * shapes: the play button in the song's [secondary] accent, the other four in
 * its [primary]. See [YtTransport] for what each does; this only dresses it.
 */
@Composable
internal fun MaterialYouTransport(
    compact: () -> Float,
    primary: Color,
    secondary: Color,
    shownPlaying: Boolean,
    slowLoading: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    controlsLocked: Boolean,
    reduceAnimation: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        // Close together in the middle: see [controlRowSpans].
        horizontalArrangement = Arrangement.spacedBy(CONTROL_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapedControl(
            control = MaterialYouControl.SHUFFLE,
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(if (shuffleEnabled) Res.string.shuffle_on else Res.string.shuffle_off),
            fill = primary,
            on = shuffleEnabled,
            enabled = !controlsLocked,
            haptic = if (shuffleEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
            size = SIDE_SIZE,
            bouncy = !reduceAnimation,
            onClick = onToggleShuffle,
            modifier = Modifier.graphicsLayer { alpha = 1f - compact() },
        )
        ShapedControl(
            control = MaterialYouControl.PREVIOUS,
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(Res.string.widget_previous),
            fill = primary,
            on = true,
            enabled = !controlsLocked,
            haptic = Haptic.SkipPrevious,
            size = SEEK_SIZE,
            bouncy = !reduceAnimation,
            onClick = onPrevious,
        )
        MorphingPlayButton(
            primary = secondary,
            compact = compact,
            shownPlaying = shownPlaying,
            slowLoading = slowLoading,
            isPlaying = isPlaying,
            isLoading = isLoading,
            reduceAnimation = reduceAnimation,
            onPlayPause = onPlayPause,
        )
        ShapedControl(
            control = MaterialYouControl.NEXT,
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(Res.string.widget_next),
            fill = primary,
            on = hasNext,
            enabled = !controlsLocked && hasNext,
            haptic = Haptic.SkipNext,
            size = SEEK_SIZE,
            bouncy = !reduceAnimation,
            onClick = onNext,
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.graphicsLayer { alpha = 1f - compact() }) {
            ShapedControl(
                control = MaterialYouControl.REPEAT,
                icon = BitChordIcons.Repeat,
                contentDescription = stringResource(
                    when (repeatMode) {
                        RepeatModes.ONE -> Res.string.repeat_one
                        RepeatModes.ALL -> Res.string.repeat_all
                        else -> Res.string.repeat_off
                    },
                ),
                fill = primary,
                on = repeatMode != RepeatModes.OFF,
                enabled = !controlsLocked,
                haptic = when (repeatMode) {
                    RepeatModes.OFF -> Haptic.ToggleOn
                    RepeatModes.ONE -> Haptic.ToggleOff
                    else -> Haptic.Select
                },
                size = SIDE_SIZE,
                bouncy = !reduceAnimation,
                onClick = onCycleRepeat,
                badge = if (repeatMode == RepeatModes.ONE) "1" else null,
            )
        }
    }
}

/**
 * One of the four shaped controls: filled with [fill] while [on], a pale
 * tone of it while off (shuffle and repeat off, next with nothing next).
 */
@Composable
private fun ShapedControl(
    control: MaterialYouControl,
    icon: ImageVector,
    contentDescription: String,
    fill: Color,
    on: Boolean,
    enabled: Boolean,
    haptic: Haptic,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    /** Squeezed under the finger and sprung back with a wobble; off with Reduce animation. */
    bouncy: Boolean = true,
) {
    val haptics = rememberHaptics()
    val shape = remember(control) { materialYouCorners(control).shape() }
    val press = remember { MutableInteractionSource() }
    val squeeze by rememberBouncyPress(press, bouncy)
    val solid = fill.copy(alpha = 1f)
    val background by animateColorAsState(
        if (on) solid else solid.copy(alpha = OFF_FILL_ALPHA),
        tween(200),
        label = "myControlFill",
    )
    val content by animateColorAsState(
        if (on) onColor(solid) else PlayerInk.copy(alpha = OFF_GLYPH_ALPHA),
        tween(200),
        label = "myControlGlyph",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = squeeze
                scaleY = squeeze
            }
            .size(size)
            .clip(shape)
            .background(background)
            .clickable(
                interactionSource = press,
                indication = null,
                enabled = enabled,
            ) {
                haptics.play(haptic)
                onClick()
            }
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(size * 0.5f))
        if (badge != null) {
            androidx.compose.material3.Text(
                text = badge,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = content,
                modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                    translationX = -(size.toPx() * 0.16f)
                    translationY = size.toPx() * 0.1f
                },
            )
        }
    }
}

/**
 * Play and pause: a squircle while paused, a 12-sided cookie while playing,
 * turning slowly clockwise. The shape morphs between the two; the glyph in
 * it stays upright. The spin runs only while the music plays and the player
 * is open, and is read in the draw phase.
 */
@Composable
private fun MorphingPlayButton(
    primary: Color,
    compact: () -> Float,
    shownPlaying: Boolean,
    slowLoading: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    reduceAnimation: Boolean,
    onPlayPause: () -> Unit,
) {
    val haptics = rememberHaptics()
    val morph = remember { Animatable(if (shownPlaying) 1f else 0f) }
    val spin = remember { Animatable(0f) }
    val dock = LocalPlayerDock.current
    val playingNow by rememberUpdatedState(shownPlaying)
    LaunchedEffect(shownPlaying, reduceAnimation) {
        val target = if (shownPlaying) 1f else 0f
        if (reduceAnimation) {
            morph.snapTo(target)
            spin.snapTo(0f)
            return@LaunchedEffect
        }
        if (!shownPlaying) {
            // Back to upright on the way round, with the morph.
            val stop = uprightAfter(spin.value)
            coroutineScope {
                launch { morph.animateTo(0f, tween(MORPH_MS, easing = FastOutSlowInEasing)) }
                spin.animateTo(stop, tween(MORPH_MS, easing = FastOutSlowInEasing))
            }
            spin.snapTo(spin.value % 360f)
            return@LaunchedEffect
        }
        coroutineScope {
            launch { morph.animateTo(1f, tween(MORPH_MS, easing = FastOutSlowInEasing)) }
            // Only while the player is open: a closed player costs no frames.
            snapshotFlow { (dock?.openFraction() ?: 1f) > 0.01f }.collectLatest { open ->
                if (!open || !playingNow) return@collectLatest
                var last = System.nanoTime()
                while (true) {
                    val dt = withFrameNanos {
                        val now = System.nanoTime()
                        val elapsed = (now - last).coerceIn(0L, 100_000_000L) / 1_000_000_000f
                        last = now
                        elapsed
                    }
                    spin.snapTo((spin.value + dt * SPIN_DEGREES_PER_SECOND) % 360f)
                }
            }
        }
    }
    val fill = primary.copy(alpha = 1f)
    val glyph = onColor(fill)
    val path = remember { Path() }
    Box(
        modifier = Modifier
            // As wide as the shape is now: the squircle smaller, the cookie
            // larger, so the buttons either side move out as it opens and back
            // in as it closes, with the morph. Read in layout, not composition.
            .height(PLAY_PLAYING_SIZE)
            .layout { measurable, constraints ->
                val side = playButtonSizeDp(morph.value).dp.roundToPx()
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(side, PLAY_PLAYING_SIZE.roundToPx()))
                layout(side, placeable.height) { placeable.place(0, 0) }
            }
            .drawBehind {
                val shown = 1f - compact()
                if (shown <= 0f) return@drawBehind
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                path.reset()
                for (i in 0..OUTLINE_POINTS) {
                    val theta = (i.toFloat() / OUTLINE_POINTS) * 2f * PI.toFloat()
                    val radius = r * playShapeRadius(theta, morph.value)
                    val x = cx + radius * cos(theta)
                    val y = cy + radius * sin(theta)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                rotate(spin.value) { drawPath(path, fill.copy(alpha = shown)) }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isLoading,
            ) {
                haptics.play(if (shownPlaying) Haptic.Pause else Haptic.Resume)
                onPlayPause()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (slowLoading) {
            CircularProgressIndicator(color = glyph, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        } else {
            PlayPauseGlyph(
                isPlaying = shownPlaying,
                tint = glyph,
                contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                modifier = Modifier.size(40.dp).graphicsLayer { alpha = 1f - compact() },
            )
            // Stood down, the glyph alone in the player's ink.
            PlayPauseGlyph(
                isPlaying = shownPlaying,
                tint = PlayerInk,
                contentDescription = null,
                modifier = Modifier.size(46.dp).graphicsLayer { alpha = compact() },
            )
        }
    }
}

private const val SQUIRCLE_POWER = 4f
/** The paused squircle fills its own box, edge to edge, so its gaps match the other buttons'. */
private const val SQUIRCLE_SCALE = 1f
private const val COOKIE_LOBES = 12
private const val COOKIE_DEPTH = 0.13f
private const val MORPH_MS = 350
private const val OUTLINE_POINTS = 144
private const val SQUARE_CORNER = 28
private const val OFF_FILL_ALPHA = 0.28f
private const val OFF_GLYPH_ALPHA = 0.85f
private val CONTROL_GAP = CONTROL_GAP_DP.dp
private val PLAY_PLAYING_SIZE = PLAY_PLAYING_DP.dp
private val SEEK_SIZE = SEEK_DP.dp
private val SIDE_SIZE = SIDE_DP.dp

/** The row's sizes, in dp: the gap, the side and seek buttons, the play button paused and playing. */
const val CONTROL_GAP_DP: Float = 4f
const val SIDE_DP: Float = 48f
const val SEEK_DP: Float = 56f
const val PLAY_PAUSED_DP: Float = 70f
const val PLAY_PLAYING_DP: Float = 86f

/** How wide the play button is at [morph] (0 paused, 1 playing), in dp. */
fun playButtonSizeDp(morph: Float): Float = PLAY_PAUSED_DP + (PLAY_PLAYING_DP - PLAY_PAUSED_DP) * morph.coerceIn(0f, 1f)

/**
 * Where each of the five buttons stands at [morph], in dp, centred on 0:
 * shuffle, previous, play, next, repeat. The play button grows with the
 * morph and the others move out by half its growth each side.
 */
fun controlRowSpans(morph: Float): List<ClosedFloatingPointRange<Float>> {
    val widths = listOf(SIDE_DP, SEEK_DP, playButtonSizeDp(morph), SEEK_DP, SIDE_DP)
    val total = widths.sum() + CONTROL_GAP_DP * (widths.size - 1)
    var x = -total / 2f
    return widths.map { w -> (x..(x + w)).also { x += w + CONTROL_GAP_DP } }
}

/** A press that squeezes to [BOUNCE_PRESSED] and springs back past rest with a wobble. */
@Composable
private fun rememberBouncyPress(press: MutableInteractionSource, enabled: Boolean): androidx.compose.runtime.State<Float> {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(press, enabled) {
        if (!enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        var down: kotlinx.coroutines.Job? = null
        press.interactions.collect { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.PressInteraction.Press ->
                    down = launch { scale.animateTo(BOUNCE_PRESSED, tween(90)) }
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                    val inward = down
                    launch {
                        // A quick tap still shows the whole squeeze before the spring.
                        inward?.join()
                        scale.animateTo(
                            1f,
                            androidx.compose.animation.core.spring(dampingRatio = BOUNCE_DAMPING, stiffness = BOUNCE_STIFFNESS),
                        )
                    }
                }
            }
        }
    }
    return scale.asState()
}

private const val BOUNCE_PRESSED = 0.82f
private const val BOUNCE_DAMPING = 0.3f
private const val BOUNCE_STIFFNESS = 380f
