package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.player.squiggleSecondary
import com.music.bitchord.ui.player.tonalInk
import com.music.bitchord.ui.theme.LocalNowPlayingTint

/**
 * The Google quick theme's tab bar, as Material 3 lays a navigation bar out:
 * full width and flat along the foot of the screen in the surface colour
 * (no glass, no floating pill), 80 dp tall over the gesture area, every tab
 * an icon over its label, the picked one in a 64 × 32 dp pill of the
 * secondary container colour (a tone of the app's second accent) with its
 * label bold, the rest in the quieter on-surface colour, a ripple under the
 * finger. Search is one of its tabs, as the other tabs are.
 */
@Composable
fun M3NavigationBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalNowPlayingTint.current ?: scheme.primary
    val dark = tonalInk(scheme.surface).let { it.red + it.green + it.blue > 1.5f }
    // The song's second colour in the very tone the mini player and the die
    // wear, with white on it; m3SecondaryContainer only before a song's colours are known.
    val song = com.music.bitchord.ui.player.SongPalette.shown
    val container = remember(song, accent, dark) {
        song?.let { com.music.bitchord.ui.player.secondaryToneForWhite(it) }
            ?: m3SecondaryContainer(squiggleSecondary(accent, emptyList()), dark)
    }
    val onContainer = remember(container) { tonalInk(container) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(M3_BAR_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            M3NavItem(
                tab = tab,
                selected = index == selectedIndex,
                indicator = container,
                onIndicator = onContainer,
                onClick = { onTabSelected(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun M3NavItem(
    tab: BottomTab,
    selected: Boolean,
    indicator: Color,
    onIndicator: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val shown by animateFloatAsState(if (selected) 1f else 0f, tween(M3_INDICATOR_MS), label = "m3Indicator")
    val iconTint by animateColorAsState(if (selected) onIndicator else quiet, tween(M3_INDICATOR_MS), label = "m3Icon")
    val labelTint by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else quiet,
        tween(M3_INDICATOR_MS),
        label = "m3Label",
    )
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = press, indication = null, role = Role.Tab) {
                if (!selected) haptics.play(Haptic.Select)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = M3_INDICATOR_WIDTH, height = M3_INDICATOR_HEIGHT)
                .clip(RoundedCornerShape(50))
                // The state layer under the finger, inside the pill.
                .indication(press, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            // The pill grows out from the middle as a tab is picked.
            Box(
                Modifier
                    .size(width = M3_INDICATOR_WIDTH, height = M3_INDICATOR_HEIGHT)
                    .graphicsLayer {
                        scaleX = 0.5f + 0.5f * shown
                        alpha = shown
                    }
                    .clip(RoundedCornerShape(50))
                    .background(indicator),
            )
            Icon(tab.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Material 3's secondary container for the app's [secondary] accent: a deep
 * tone of it on a [dark] bar, a pale one on a light bar, its saturation held
 * so it is plainly that colour.
 */
fun m3SecondaryContainer(secondary: Color, dark: Boolean): Color {
    val r = secondary.red
    val g = secondary.green
    val b = secondary.blue
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
    val l = (mx + mn) / 2f
    val d = mx - mn
    val s = if (d == 0f) 0f else (d / (1f - kotlin.math.abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when {
        d == 0f -> 0f
        mx == r -> 60f * (((g - b) / d) % 6f)
        mx == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }.let { (it + 360f) % 360f }
    return Color.hsl(h, s.coerceIn(0f, 0.7f), if (dark) 0.30f else 0.86f)
}

/** Material 3's navigation bar figures. */
val M3_BAR_HEIGHT = 80.dp
private val M3_INDICATOR_WIDTH = 64.dp
private val M3_INDICATOR_HEIGHT = 32.dp
private const val M3_INDICATOR_MS = 200
