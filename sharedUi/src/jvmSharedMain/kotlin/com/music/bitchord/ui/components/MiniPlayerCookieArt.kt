package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/*
 * The circular mini player's cover, as Material's expressive players have it:
 * cut to a soft scalloped "cookie" that turns slowly clockwise while the song
 * plays; paused, the scallops smooth away to a plain circle and the turning
 * eases to a stop, and both come back as it plays again.
 */

/** The cover's scallops, and how deep they are while playing (a share of its radius). */
const val COOKIE_ART_LOBES = 9
const val COOKIE_ART_DEPTH = 0.07f

/** One turn of the cover while playing, in seconds. */
const val COOKIE_ART_TURN_S = 22f

/** How long the scallops take to smooth away or come back, and the turning to stop or start. */
const val COOKIE_ART_EASE_MS = 400

/**
 * The cover's edge at angle [theta] (radians), as a share of its largest
 * radius, with scallops [depth] deep (0 for a circle): the bumps touch the
 * cover's box, the dips go [depth] in.
 */
fun cookieArtRadius(theta: Float, depth: Float): Float =
    1f - depth * (1f - cos(COOKIE_ART_LOBES * theta)) / 2f

/** The cover's shape, scallops [depth] deep (a circle at 0), the scallops turned [angle] degrees clockwise. */
class CookieArtShape(private val depth: Float, private val angle: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path()
        val steps = 180
        val turn = Math.toRadians(angle.toDouble()).toFloat()
        for (i in 0..steps) {
            val theta = (2.0 * Math.PI * i / steps).toFloat()
            // The shape turns; the picture under it does not.
            val rad = r * cookieArtRadius(theta - turn, depth)
            val x = cx + rad * cos(theta)
            val y = cy + rad * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is CookieArtShape && other.depth == depth && other.angle == angle
    override fun hashCode(): Int = 31 * depth.hashCode() + angle.hashCode()
}

/** Where the cover is: how deep its scallops are and how far it has turned. */
@Stable
class CookieArtState {
    var depth by mutableFloatStateOf(0f)
    var angle by mutableFloatStateOf(0f)
}

/**
 * The cover's state for a song that is [playing]. While playing, it turns
 * (one turn in [COOKIE_ART_TURN_S]) with its scallops out; paused, the
 * scallops ease away and the turning eases to rest, its angle kept for the
 * next play. With [animate] off (Reduce animation) it does not turn: the
 * scallops are simply there while playing and gone while paused.
 */
@Composable
fun rememberCookieArt(playing: Boolean, animate: Boolean): CookieArtState {
    // One cover state for the mini player, so the pill's stand-in on the
    // opening player and the flying cover wear the very same turn.
    val state = MiniCookieArt.state
    val depth = remember { Animatable(if (playing) COOKIE_ART_DEPTH else 0f) }
    val speed = remember { Animatable(0f) }
    LaunchedEffect(playing, animate) {
        val target = if (playing) COOKIE_ART_DEPTH else 0f
        if (!animate) {
            depth.snapTo(target)
            speed.snapTo(0f)
            state.depth = target
            return@LaunchedEffect
        }
        val spec = tween<Float>(COOKIE_ART_EASE_MS, easing = FastOutSlowInEasing)
        coroutineScope {
            launch { depth.animateTo(target, spec) { state.depth = value } }
            launch { speed.animateTo(if (playing) 360f / COOKIE_ART_TURN_S else 0f, spec) }
            // Turning: only while there is speed in it, so a paused cover costs nothing.
            var last = withFrameNanos { it }
            while (playing || speed.value > 0f || speed.isRunning) {
                val now = withFrameNanos { it }
                state.angle = (state.angle + speed.value * (now - last) / 1_000_000_000f) % 360f
                last = now
            }
        }
    }
    return state
}

/** The mini player's one cover state: driven by the mini player, read by whatever stands in for its cover. */
object MiniCookieArt {
    val state = CookieArtState()
}

/** The cover cut to its cookie, the cookie turned and the picture upright; read in the draw phase only. */
fun Modifier.cookieArt(state: CookieArtState): Modifier = graphicsLayer {
    shape = CookieArtShape(state.depth, state.angle)
    clip = true
}
