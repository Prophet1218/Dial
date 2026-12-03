package com.music.bitchord.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.music.bitchord.R

/**
 * A setting a Quick Theme decides, while one is picked: [content] greyed
 * ([QUICK_THEME_LOCKED_ALPHA]) and not to be changed; a tap anywhere on it
 * says "Use custom theme to edit." and changes nothing. Unlocked (Custom), it
 * is as it always was. One wrapper for every such row, in Settings and the
 * dial's menu alike.
 */
@Composable
fun QuickThemeLock(locked: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val message = stringResource(R.string.quick_theme_locked)
    // One shape locked or not, so what is in it keeps its state across the change.
    // A row is several pieces (its title, then its tabs or slider) stacked as
    // its group's column stacks them, so they go in a column here too: in a
    // plain box they were all laid over each other.
    Box(modifier) {
        Column(Modifier.graphicsLayer { alpha = if (locked) QUICK_THEME_LOCKED_ALPHA else 1f }) { content() }
        if (locked) {
            // Over the row, so its switches, tabs and sliders under it take nothing.
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() },
            )
        }
    }
}

/** How much of a locked setting shows: greyed, still there to read. */
const val QUICK_THEME_LOCKED_ALPHA = 0.4f