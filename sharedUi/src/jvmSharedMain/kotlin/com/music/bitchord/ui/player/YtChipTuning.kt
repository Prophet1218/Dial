package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import kotlin.math.roundToInt

/**
 * A developer's tool: the YT Music layout's chips and round buttons, tuned
 * while the player is in view. Shown from Settings, Developer options. The
 * values are not kept: once they look right, they are written into the
 * code. [ytSurface] reads them.
 */
object YtChipTuning {
    val shown = MutableStateFlow(false)

    /** One value the panel tunes, from 0 to [max], at [default] until moved. */
    class Value(val label: String, val default: Float, val max: Float = 1f) {
        val flow = MutableStateFlow(default)
        val value: Float get() = flow.value
    }

    /** Frost: the tint over the blur, under light text (dark chips). */
    val frostDark = Value("Frost tint, dark", 0.65f)

    /** Frost: the tint over the blur, under dark text (light chips). */
    val frostLight = Value("Frost tint, light", 0.60f)

    /** Frost: how far the backdrop is blurred, in dp. */
    val frostBlur = Value("Frost blur (dp)", 24f, max = 60f)

    /** Glass: a dark layer under the glass. */
    val glassShade = Value("Glass shade", 0f)

    /** Solid, or reduced blur: the fill. */
    val solidFill = Value("Solid fill", 0.14f)

    /** The thin line round a frosted chip. */
    val edge = Value("Edge line", 0.12f, max = 0.5f)

    val all = listOf(frostDark, frostLight, frostBlur, glassShade, solidFill, edge)

    fun reset() = all.forEach { it.flow.value = it.default }

    /** The values as text, to send back for the code. */
    fun summary(): String = all.joinToString("\n") { "${it.label}: ${format(it)}" }

    internal fun format(value: Value): String =
        if (value.max > 1f) value.value.roundToInt().toString() else String.format(Locale.ROOT, "%.2f", value.value)
}

/** The tuning panel, over the top of the player, while [YtChipTuning.shown]. */
@Composable
internal fun YtChipTuner() {
    val shown by YtChipTuning.shown.collectAsStateWithLifecycle()
    if (!shown) return
    val clipboard = LocalClipboardManager.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Not focusable: the player under it still takes taps, so the chips can
    // be tried while they are tuned.
    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, 0),
        properties = PopupProperties(focusable = false),
    ) {
        Column(
            Modifier
                .padding(top = top + 56.dp, start = 12.dp, end = 12.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            YtChipTuning.all.forEach { tuned ->
                val value by tuned.flow.collectAsStateWithLifecycle()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tuned.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.width(118.dp),
                    )
                    ThinSlider(
                        value = (value / tuned.max).coerceIn(0f, 1f),
                        onValueChange = { tuned.flow.value = it * tuned.max },
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        YtChipTuning.format(tuned),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(30.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TunerButton("Reset") { YtChipTuning.reset() }
                TunerButton("Copy values") { clipboard.setText(AnnotatedString(YtChipTuning.summary())) }
                TunerButton("Close") { YtChipTuning.shown.value = false }
            }
        }
    }
}

@Composable
private fun TunerButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
    )
}
