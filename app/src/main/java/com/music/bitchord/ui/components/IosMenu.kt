package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

/**
 * The colours of an iOS-style menu panel: a charcoal or frost slab with its
 * own label greys, rather than the theme's surface roles — the panel floats
 * over artwork as often as over a page, and the theme's containers were tuned
 * for neither.
 */
@Immutable
data class IosMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    /** The rounded fill under the row a finger is on. */
    val pressed: Color,
)

private val DarkMenu = IosMenuColors(
    dark = true,
    fill = Color(0xFF1C1C1E),
    rim = Color.White.copy(alpha = 0.10f),
    label = Color.White,
    secondaryLabel = Color.White.copy(alpha = 0.70f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

private val LightMenu = IosMenuColors(
    dark = false,
    fill = Color(0xFFF6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color.Black.copy(alpha = 0.07f),
)

/**
 * A fill for the menu panels below this point, with colour-flipped words on
 * it: the Material You player's "…" menu, in its controls' accent. Null for
 * the theme's own panels.
 */
val LocalMenuFill = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

/** The panel colours for the theme in force, or for [LocalMenuFill] where one is set. */
@Composable
fun iosMenuColors(): IosMenuColors {
    LocalMenuFill.current?.let { fill ->
        val sub = com.music.bitchord.ui.player.materialYouSubtextFor(fill.copy(alpha = 1f))
        return remember(fill, sub) { accentMenuColors(fill, sub) }
    }
    return if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DarkMenu else LightMenu
}

/** A menu panel filled with [fill]: its words, lines and pressed rows in [fill]'s colour-flipped ink. */
fun accentMenuColors(fill: Color, subtext: Color = com.music.bitchord.ui.player.accentSubtext(fill.copy(alpha = 1f))): IosMenuColors {
    val solid = fill.copy(alpha = 1f)
    val ink = com.music.bitchord.ui.player.tonalInk(solid)
    return IosMenuColors(
        dark = solid.luminance() < 0.4f,
        fill = solid,
        rim = ink.copy(alpha = 0.14f),
        label = ink,
        secondaryLabel = subtext,
        separator = ink.copy(alpha = 0.16f),
        pressed = ink.copy(alpha = 0.10f),
    )
}

private val IOS_MENU_RADIUS = 26.dp

/** The panel's silhouette: a large, rounded corner. */
val IosMenuShape = RoundedCornerShape(IOS_MENU_RADIUS)

/** Wide enough for "Remove from listening history" on one line or two. */
val IosMenuWidth = 256.dp

/**
 * What a menu's own content asks of the panel it is in: kept clear of the
 * status bar and the camera cutout (even with the bar hidden), and wide
 * enough for a page with a long title. The panel follows both smoothly.
 */
class MenuPanelRequest {
    var belowBars by mutableStateOf(false)
    var wide by mutableStateOf(false)
}

/** Set by [IosMenuPopover] around its content; null where a menu has no panel to ask. */
val LocalMenuPanelRequest = androidx.compose.runtime.staticCompositionLocalOf<MenuPanelRequest?> { null }

/** How wide the panel gets for a page that asks for [MenuPanelRequest.wide]. */
private val IosMenuWidePageWidth = 336.dp

/**
 * The menu's material, without its contents.
 *
 * With Liquid Glass on, it is Dial's liquid glass, sampling [backdrop] (the
 * app's pages, or the player's own) and following the user's Liquid Glass
 * options — transparency, tint and blur. With it off, it is the frosted slab
 * iOS draws: [hazeState] blurred under a translucent fill when there is a page
 * haze to blur, and the plain slab when there is not.
 *
 * "Reduce dynamic blur" turns both off and leaves the opaque slab: an unblurred
 * page seen through it is exactly what the frost was there to prevent.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun Modifier.iosMenuPanel(
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    colors: IosMenuColors = iosMenuColors(),
    /** False where the caller casts [iosMenuShadow] itself, apart from the panel. */
    castsShadow: Boolean = true,
    /** The scrim the panel is drawn on, for its glass; see [LocalGlassUnderlay]. */
    underlay: Color = LocalGlassUnderlay.current,
): Modifier {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported() && !reduceDynamicBlur && backdrop != null
    val accentFill = LocalMenuFill.current
    val shadowed = if (castsShadow && (!glass || accentFill != null)) iosMenuShadow() else this
    return when {
        // The Material You player's "…" menu: solid, in its accent.
        accentFill != null -> shadowed
            .clip(IosMenuShape)
            .background(accentFill.copy(alpha = 1f))
            .border(0.5.dp, colors.rim, IosMenuShape)
        glass -> shadowed.clip(IosMenuShape).glassMenu(IosMenuShape, backdrop = backdrop!!, underlay = underlay)
        // The Frost style's material, as the mini player and the sheets wear
        // it: the page blurred 24 dp under the theme's surface, see-through.
        // A thin material with a second fill over it was far darker.
        !reduceDynamicBlur && hazeState != null -> shadowed
            .clip(IosMenuShape)
            .optimizedHazeEffect(
                state = hazeState,
                style = dev.chrisbanes.haze.HazeStyle(
                    backgroundColor = colors.fill,
                    tints = listOf(dev.chrisbanes.haze.HazeTint(frostFill())),
                    blurRadius = 24.dp,
                    noiseFactor = 0f,
                    fallbackTint = dev.chrisbanes.haze.HazeTint(colors.fill.copy(alpha = 0.92f)),
                ),
            )
            .border(GLASS_EDGE_WIDTH, surfaceEdgeColor(), IosMenuShape)
        // Solid: the theme's own surface, as the Home and Library "…" menus
        // ([popupSurface]) are filled. That surface carries the accent colour
        // when it is on; the charcoal slab never did, so the player's "…"
        // menu stayed grey in the Solid style.
        reduceDynamicBlur -> shadowed
            .clip(IosMenuShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(GLASS_EDGE_WIDTH, surfaceEdgeColor(), IosMenuShape)
        else -> shadowed
            .clip(IosMenuShape)
            .background(colors.fill)
            .border(0.5.dp, colors.rim, IosMenuShape)
    }
}

/** The shadow the menu panel casts. */
fun Modifier.iosMenuShadow(): Modifier = shadow(
    elevation = 24.dp,
    shape = IosMenuShape,
    ambientColor = Color.Black.copy(alpha = 0.30f),
    spotColor = Color.Black.copy(alpha = 0.30f),
    clip = false,
)

/** The break between groups: a hairline inset from the panel's edges, with air either side. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(17.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.separator),
        )
    }
}

/** The tiles across the top of a menu: the actions reached for most, side by side. */
@Composable
fun IosMenuQuickActions(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** One tile of [IosMenuQuickActions]: the glyph over a short label. */
@Composable
fun RowScope.IosMenuQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    /** Draws the glyph in place of [icon], given its tint and size — the like heart. */
    iconContent: (@Composable (tint: Color, size: Dp) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val color = if (enabled) colors.label else colors.secondaryLabel
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (iconContent != null) {
            iconContent(tint ?: color, 23.dp)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: color,
                modifier = Modifier.size(23.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * One line of an iOS-style menu: the glyph leading in a fixed column, so the
 * labels line up whether a row has one or not, then the label with an
 * optional dimmer line under it, and an optional value at the far end.
 *
 * Pressing paints a rounded fill under the row rather than a ripple, the way
 * the panel's own platform does it.
 */
@Composable
fun IosMenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    labelColor: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    /** Draws the glyph in place of [icon], given its tint and size — the like heart. */
    iconContent: (@Composable (tint: Color, size: Dp) -> Unit)? = null,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    val foreground = labelColor ?: colors.label
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (iconContent != null) {
                iconContent((iconTint ?: foreground).copy(alpha = alpha), 21.dp)
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: foreground).copy(alpha = alpha),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = (valueColor ?: colors.secondaryLabel).copy(alpha = alpha),
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
        trailing?.invoke()
    }
}

/**
 * A menu hung off a button rather than lifted out of a list — the ⋮ on a row,
 * the ⋯ on a release page and the player's ⋯ all open their menu this way. The
 * panel lines its trailing edge up with [anchor]'s and grows out of the button
 * itself: for one in the lower half of the screen, as the player's ⋯ is, it
 * settles at the bottom; for one higher up, a row's ⋮ near the top of a list,
 * it hangs down from the button's top. With no anchor it takes the bottom end
 * and grows from its bottom corner.
 *
 * Drawn in place, over whatever it is composed on top of, on [iosMenuPanel]'s
 * material: Liquid Glass bending [backdrop] while that is on, the page's
 * [hazeState] frosted while it is off. Both of the app's accessibility switches
 * hold: "Reduce animation" (or the system's animator scale at zero) makes the
 * growth a short fade, and "Reduce dynamic blur" an opaque slab.
 *
 * [item] is non-null while the menu is wanted. The last one is kept so the
 * panel can play its way out after the caller has already let go of it, the
 * same arrangement [HeldContextMenu] uses.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    content: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf<Pair<T, Rect?>?>(null) }
    val requested = item?.let { it to anchor }
    if (requested != null && requested.first != last?.first) {
        SideEffect { last = requested }
    }
    val shown = requested ?: last ?: return
    val (menuItem, menuAnchor) = shown
    val open = item != null

    val reduceMotion = menuReduceMotion()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Glass draws no shadow of its own; the frosted and solid slabs do, cast
    // here off the growing window rather than the full panel.
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported() && !reduceDynamicBlur && backdrop != null
    val density = LocalDensity.current
    val cornerRadius = with(density) { IOS_MENU_RADIUS.toPx() }
    val shadowPx = if (glass) 0f else with(density) { 24.dp.toPx() }

    val progress = remember { Animatable(0f) }
    // The panel turns into the button it hangs off — see [MenuMorph].
    LaunchedEffect(open) {
        progress.runMenuMorph(open, menuAnchor, reduceMotion)
        if (!open) last = null
    }
    val geometry = remember { MenuMorphGeometry() }

    // Composed after whatever it is drawn over, so back closes the menu first
    // — inside the player's sheet too, rather than taking the player down.
    // The swipe folds the panel back toward its button as it goes, and letting
    // go finishes the fold; abandoning it opens the panel out again.
    androidx.activity.compose.PredictiveBackHandler(enabled = open) { events ->
        var committed = false
        try {
            events.collect { event ->
                val value = 1f - MENU_BACK_FOLD * event.progress.coerceIn(0f, 1f)
                progress.snapTo(value)
                if (menuAnchor != null) MenuMorph.publish(menuAnchor, value)
            }
            committed = true
            onDismiss()
        } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
            if (!committed) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    progress.animateTo(1f, menuMorphOpenSpec(reduceMotion)) {
                        if (menuAnchor != null) MenuMorph.publish(menuAnchor, value)
                    }
                }
            }
            throw cancelled
        }
    }

    // Darker behind the menu in the dark theme, paler in the light one.
    val scrim = menuScrimColor()
    val insets = WindowInsets.safeDrawing
    val fullStatusBar = WindowInsets.statusBarsIgnoringVisibility
    val cameraCutout = WindowInsets.displayCutout
    val request = remember { MenuPanelRequest() }
    val belowBars by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (open && request.belowBars) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "menuBelowBars",
    )
    val wideness by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (open && request.wide) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "menuWide",
    )
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            // Nothing under the menu moves while it is up: a drag that the
            // rows didn't take would otherwise reach the sheet the player is
            // in and pull the whole player down. Taps still go through.
            .containSheetGestures(),
        content = {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = open,
                        onClick = onDismiss,
                    ),
            )
            Box(
                Modifier
                    // Taps between rows land on the panel, not the scrim under it.
                    .pointerInput(Unit) {}
                    .iosMenuPanel(backdrop = backdrop, hazeState = hazeState, castsShadow = false, underlay = scrim)
                    .menuMorphRim(geometry, { progress.value }, cornerRadius, reduceMotion),
                propagateMinConstraints = true,
            ) {
                Column(
                    Modifier
                        .menuMorphContent({ progress.value }, reduceMotion)
                        .padding(vertical = 8.dp),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalMenuPanelRequest provides request) {
                        // The Material You player's menu: its pages in the accent too.
                        val accentFill = LocalMenuFill.current
                        if (accentFill != null) AccentMenuTheme(accentFill) { content(menuItem) } else content(menuItem)
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 14.dp.roundToPx()
        val anchorBounds = menuAnchor?.translate(-overlayOffset)
        // Kept below the status bar and the camera, unless the button it hangs
        // off is already up there: with the status bar hidden the player's
        // buttons go up into its room, and the menu opens where they are.
        val insetTop = insets.getTop(this).let { inset ->
            anchorBounds?.top?.roundToInt()?.let { minOf(inset, it) } ?: inset
        }
        val top = insetTop + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()
        // For a page that asks to clear the bars: below the status bar's full
        // height and the camera, whether or not the bar is showing.
        val barsTop = maxOf(
            insets.getTop(this),
            fullStatusBar.getTop(this),
            cameraCutout.getTop(this),
        ) + 8.dp.roundToPx()
        val clearTop = lerp(top, maxOf(top, barsTop), belowBars)

        val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        val panelWidth = lerp(IosMenuWidth.roundToPx(), maxOf(IosMenuWidth, IosMenuWidePageWidth).roundToPx(), wideness)
            .coerceAtMost(width - margin * 2)
        val panel = measurables[1].measure(
            Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = (bottom - clearTop).coerceAtLeast(0)),
        )
        val right = anchorBounds?.right?.roundToInt() ?: (width - margin)
        val panelX = (right - panel.width)
            .coerceIn(margin, (width - margin - panel.width).coerceAtLeast(margin))
        val panelY0 = hungMenuTop(
            anchorTop = anchorBounds?.top?.roundToInt(),
            anchorBottom = anchorBounds?.bottom?.roundToInt(),
            panelHeight = panel.height,
            insetTop = insetTop,
            top = top,
            bottom = bottom,
            screenHeight = height,
        )
        val panelY = lerp(panelY0, maxOf(panelY0, clearTop), belowBars)
        // With no button to grow from, a button-sized nub at its bottom end.
        val nub = 44.dp.toPx()
        geometry.source = anchorBounds?.translate(-panelX.toFloat(), -panelY.toFloat())
            ?: Rect(panel.width - nub, panel.height - nub, panel.width.toFloat(), panel.height.toFloat())
        val cardSize = Size(panel.width.toFloat(), panel.height.toFloat())

        layout(width, height) {
            scrimPlaceable.place(0, 0)
            panel.placeWithLayer(panelX, panelY) {
                applyMenuMorph(geometry.source, cardSize, progress.value, cornerRadius, reduceMotion, shadowPx)
            }
        }
    }
}

/** How much of its opening a menu gives up over a whole back swipe, before letting go finishes the fold. */
/** How far a menu folds back toward its button by the end of a predictive back swipe. */
internal const val MENU_BACK_FOLD = 0.75f
