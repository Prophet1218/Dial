package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The Squiggle style's two colours: [played], the song's secondary accent,
 * for the wave over the part that has played; [scrubber], its primary accent,
 * for the upright bar at the playhead.
 */
data class SquiggleColors(val played: Color, val scrubber: Color)

/**
 * The squiggle's colours for the playing song. The primary is the accent the
 * glow and wave styles already use ([rememberWaveAccents]). The secondary is
 * the artwork's most colourful swatch whose hue stands at least
 * [SECONDARY_MIN_HUE_GAP] degrees away from the primary's; a sleeve with no
 * such colour gets the primary turned [SECONDARY_HUE_SHIFT] degrees round the
 * colour wheel instead (warm toward pink, as Material You pairs them).
 */
@Composable
fun rememberSquiggleColors(artworkUrl: String?): SquiggleColors {
    val accents = rememberWaveAccents(artworkUrl)
    val palette = rememberArtworkColors(artworkUrl)
    val target = remember(accents.accent, palette) {
        squiggleSecondary(accents.accent, palette.art + palette.colors)
    }
    val secondary by animateColorAsState(target, tween(900, easing = FastOutSlowInEasing), label = "squiggleSecondary")
    // Material You's dark scheme: the wave and the playhead in the controls'
    // own dark fills, not the bright accents (see [materialYouDarkSquiggle]).
    if (isMaterialYouPlayer() && materialYouDark()) {
        val controls = LocalYtAccent.current.takeIf { it.isSpecified } ?: accents.accent
        val songSecondary = MaterialYouSongColors.secondary ?: secondary
        return remember(controls, songSecondary) { materialYouDarkSquiggle(controls, songSecondary) }
    }
    // Material You's light scheme: the palette's two colours as they are this frame.
    if (isMaterialYouPlayer()) {
        val p = MaterialYouSongColors.primary
        val s = MaterialYouSongColors.secondary
        if (p != null && s != null) return SquiggleColors(played = s, scrubber = p)
    }
    // Inverted at Stephen's ask: the wave in the second accent, the playhead in the first.
    return SquiggleColors(played = secondary, scrubber = accents.accent)
}

/**
 * The squiggle in Material You's dark scheme, from the controls' accent
 * ([controls]) and the song's [secondary]: the wave in the play button's dark
 * fill, the playhead in the other buttons', each lightened only as far as it
 * needs to stand [MIN_FILL_STEP] from the dark ground behind them.
 */
fun materialYouDarkSquiggle(controls: Color, secondary: Color): SquiggleColors {
    val primary = materialYouFill(controls, dark = true)
    val second = materialYouSecondFill(primary, secondary, dark = true)
    val ground = materialYouGround(primary)
    return SquiggleColors(played = standOff(second, ground), scrubber = standOff(primary, ground))
}

/** [color] moved lighter, its hue kept, until it is [MIN_FILL_STEP] from [ground]. */
private fun standOff(color: Color, ground: Color): Color {
    if (inkContrast(color, ground) >= MIN_FILL_STEP) return color
    val (h, s, l0) = hslOf(color).let { Triple(it[0], it[1], it[2]) }
    var l = l0
    var out = color
    while (inkContrast(out, ground) < MIN_FILL_STEP && l < 1f) {
        l = (l + 0.01f).coerceAtMost(1f)
        out = Color.hsl(h, s, l)
    }
    return out
}

/** See [rememberSquiggleColors]. Pure, for the tests. */
fun squiggleSecondary(primary: Color, swatches: List<Color>): Color {
    val p = hslOf(primary)
    val picked = swatches
        .map { hslOf(it) }
        .filter { it[1] >= SECONDARY_MIN_SATURATION && hueGap(it[0], p[0]) >= SECONDARY_MIN_HUE_GAP }
        .maxByOrNull { it[1] }
    val h = picked?.get(0) ?: ((p[0] + SECONDARY_HUE_SHIFT) % 360f)
    val s = (picked?.get(1) ?: p[1]).coerceIn(0.45f, 0.9f)
    // Light enough to stand out at the playhead over a dark player.
    return Color.hsl(h, s, 0.72f)
}

/**
 * The squiggle's height at [x] (px along the played part): a sine of
 * [wavelength] px, [amplitude] px high, moved along by [phase] (in turns).
 */
fun squiggleY(x: Float, wavelength: Float, amplitude: Float, phase: Float): Float =
    amplitude * sin(2f * PI.toFloat() * (x / wavelength - phase))

/** How high the wave stands: full while the music plays, flat while it is paused. */
fun squiggleAmplitudeTarget(playing: Boolean): Float = if (playing) 1f else 0f

/** The squiggle's motion: [phase] moves while the music plays; [amplitude] eases to flat when it stops. */
@Stable
internal class SquiggleMotion {
    var phase by mutableFloatStateOf(0f)
    val amplitude = Animatable(0f)
}

@Composable
internal fun rememberSquiggleMotion(playing: Boolean, animate: Boolean): SquiggleMotion {
    val motion = remember { SquiggleMotion() }
    LaunchedEffect(playing, animate) {
        val target = squiggleAmplitudeTarget(playing)
        if (!animate) {
            // Reduced motion: straight when paused, a still wave while playing.
            motion.amplitude.snapTo(target)
            return@LaunchedEffect
        }
        if (!playing) {
            motion.amplitude.animateTo(target, tween(AMPLITUDE_MS, easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }
        var last = System.nanoTime()
        while (true) {
            val dt = withFrameNanos {
                val now = System.nanoTime()
                val elapsed = (now - last).coerceIn(0L, MAX_FRAME_NANOS) / 1_000_000_000f
                last = now
                elapsed
            }
            motion.phase = (motion.phase + dt * PHASE_TURNS_PER_SECOND) % 1f
            if (motion.amplitude.value < 1f) {
                motion.amplitude.snapTo(min(1f, motion.amplitude.value + dt * 1000f / AMPLITUDE_MS))
            }
        }
    }
    return motion
}

/**
 * The Squiggle style's bar, after Material You's wavy progress: the played
 * part a wave in [colors].played with round ends, a small gap, the rest a
 * straight dim line ([inactiveColor]), and at the playhead an upright rounded
 * bar in [colors].scrubber. Paused, the wave settles into a straight line.
 * Everything that moves is read in the draw phase.
 */
@Composable
internal fun SquiggleTrack(
    value: () -> Float,
    dragging: Boolean,
    fillFactor: () -> Float,
    mixPulse: MixPulse?,
    transitionWindow: ClosedFloatingPointRange<Float>?,
    colors: SquiggleColors,
    playing: Boolean,
    animate: Boolean,
    inactiveColor: Color,
    markerColor: Color,
) {
    val motion = rememberSquiggleMotion(playing = playing, animate = animate)
    val grip by animateFloatAsState(
        targetValue = if (dragging) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "squiggleGrip",
    )
    val path = remember { Path() }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(SQUIGGLE_CANVAS_HEIGHT),
    ) {
        val stroke = SQUIGGLE_STROKE.toPx()
        val mid = size.height / 2f
        val inset = SQUIGGLE_INSET.toPx()
        val width = size.width - inset * 2f
        val gap = SQUIGGLE_GAP.toPx()
        val factor = fillFactor()
        val cover = if (dragging) 0f else mixPulse?.cover ?: 0f
        val base = value().coerceIn(0f, 1f)
        val played = width * (base + (1f - base) * cover) * factor
        val alpha = if (dragging) 1f else mixPulse?.alpha(1f) ?: 1f
        val head = inset + played

        // The rest of the song: a straight line from just past the playhead.
        val restFrom = head + gap
        val restTo = inset + width
        if (restTo > restFrom) {
            drawLine(inactiveColor, Offset(restFrom, mid), Offset(restTo, mid), stroke, StrokeCap.Round)
        }
        transitionWindow?.let { window ->
            val from = max(restFrom, inset + width * window.start.coerceIn(0f, 1f))
            val to = inset + width * window.endInclusive.coerceIn(0f, 1f)
            if (to > from) drawLine(markerColor, Offset(from, mid), Offset(to, mid), stroke, StrokeCap.Round)
        }

        // The played part: the wave, ending a gap short of the playhead.
        val waveEnd = head - gap
        if (waveEnd > inset) {
            val amplitude = SQUIGGLE_AMPLITUDE.toPx() * motion.amplitude.value * factor
            val wavelength = SQUIGGLE_WAVELENGTH.toPx()
            path.reset()
            // From the baseline: the wave is eased in from nothing over its
            // first half wavelength, so its round start stays put. Started at
            // the wave's full height, the start cap jumped up and down with
            // the phase while the line dropped back to the baseline from it.
            path.moveTo(inset, mid)
            var x = 0f
            val step = SQUIGGLE_STEP.toPx()
            val length = waveEnd - inset
            while (x < length) {
                x = min(length, x + step)
                // Eased in over the first half wavelength, so the line leaves its start flat.
                val ease = min(1f, x / (wavelength / 2f))
                path.lineTo(inset + x, mid + squiggleY(x, wavelength, amplitude * ease, motion.phase))
            }
            drawPath(
                path,
                colors.played.copy(alpha = colors.played.alpha * alpha),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }

        // The playhead: an upright rounded bar.
        if (factor > 0f) {
            val barWidth = SCRUBBER_WIDTH.toPx() * grip
            val barHeight = SCRUBBER_HEIGHT.toPx() * grip * factor
            drawRoundRect(
                color = colors.scrubber.copy(alpha = factor),
                topLeft = Offset(head - barWidth / 2f, mid - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

/** How far the drawn line is inset from the bar's ends: the playhead bar never sticks out. */
internal val SQUIGGLE_INSET: Dp = 4.dp

private val SQUIGGLE_CANVAS_HEIGHT = 30.dp
private val SQUIGGLE_STROKE = 4.dp
private val SQUIGGLE_AMPLITUDE = 3.5.dp
private val SQUIGGLE_WAVELENGTH = 30.dp
private val SQUIGGLE_STEP = 1.5.dp
private val SQUIGGLE_GAP = 6.dp
private val SCRUBBER_WIDTH = 4.dp
private val SCRUBBER_HEIGHT = 18.dp
private const val AMPLITUDE_MS = 300
private const val PHASE_TURNS_PER_SECOND = 0.5f
private const val MAX_FRAME_NANOS = 100_000_000L

private const val SECONDARY_MIN_HUE_GAP = 35f
private const val SECONDARY_MIN_SATURATION = 0.25f
private const val SECONDARY_HUE_SHIFT = 320f

private fun hueGap(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

/** [h (0-360), s, l] of [color]. */
private fun hslOf(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val l = (mx + mn) / 2f
    val d = mx - mn
    if (d == 0f) return floatArrayOf(0f, 0f, l)
    val s = (d / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when (mx) {
        r -> 60f * (((g - b) / d) % 6f)
        g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return floatArrayOf((h + 360f) % 360f, s, l)
}
