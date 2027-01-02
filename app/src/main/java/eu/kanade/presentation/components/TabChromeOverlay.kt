package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val SCRIM_ALPHA = 0.38f
private val ScrimOverhang = 32.dp

/** Colors for the chrome's content: light over the page's art, the theme's once the background is opaque. */
data class TabChromeColors(val content: Color, val accent: Color)

/** Height of the tabs of the [TabChromeOverlay] around a page, for a page that moves them with [tabsDrop]. */
val LocalOverlayTabsHeight = compositionLocalOf { 0.dp }

/**
 * Draws a toolbar and tabs over [content] instead of above it, so a page can show art behind them.
 * The chrome's background follows [opacity], read at draw time; while it is see-through a dark scrim and light
 * content keep it readable. The tabs sit [tabsDrop] pixels below the toolbar, so a page can carry them under its
 * own header and let them pin under the toolbar as it scrolls away. Scrolling the pages down slides the toolbar
 * away (and the tabs too on short screens); the pages move up with it so nothing sits under a gap.
 * [background] is drawn edge to edge behind the pages and moves with them; both get the full chrome height to leave
 * room for it. The chrome's own background reaches under the side insets too; the toolbar and tabs keep their content
 * out of them themselves, and the pages are kept inside [contentPadding].
 */
@Composable
fun TabChromeOverlay(
    opacity: () -> Float,
    toolbar: @Composable (TabChromeColors) -> Unit,
    tabs: @Composable (TabChromeColors) -> Unit,
    modifier: Modifier = Modifier,
    scroll: TabChromeScrollState = remember { TabChromeScrollState() },
    contentPadding: PaddingValues = PaddingValues(),
    tabsDrop: () -> Float = { 0f },
    background: @Composable (chromeHeight: Dp) -> Unit = {},
    content: @Composable (chromeHeight: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val surface = MaterialTheme.colorScheme.surface
    val collapse = tabChromeCollapse(LocalConfiguration.current.screenHeightDp)
    val statusBarHeight = WindowInsets.statusBars.getTop(density).toFloat()
    var toolbarHeight by remember { mutableIntStateOf(0) }
    var tabsHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(collapse, toolbarHeight, tabsHeight, statusBarHeight) {
        scroll.updateBounds(
            maxOffset = collapsibleChromeHeight(
                collapse,
                toolbarHeight.toFloat(),
                tabsHeight.toFloat(),
                statusBarHeight,
            ),
            toolbarRow = (toolbarHeight - statusBarHeight).coerceAtLeast(0f),
        )
    }

    val overArt by remember { derivedStateOf { isChromeOverArt(opacity()) } }
    StatusBarIconsOverArt(overArt)
    val contentColor by animateColorAsState(
        targetValue = if (overArt) Color.White else MaterialTheme.colorScheme.onSurface,
        label = "chromeContent",
    )
    val accentColor by animateColorAsState(
        targetValue = if (overArt) Color.White else MaterialTheme.colorScheme.primary,
        label = "chromeAccent",
    )
    val colors = TabChromeColors(contentColor, accentColor)
    val chromeHeight = with(density) { (toolbarHeight + tabsHeight).toDp() }
    val tabsHeightDp = with(density) { tabsHeight.toDp() }

    Box(modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .nestedScroll(scroll)
                .followChromeOffset(scroll),
        ) {
            background(chromeHeight)
            Box(Modifier.padding(contentPadding)) {
                CompositionLocalProvider(LocalOverlayTabsHeight provides tabsHeightDp) {
                    content(chromeHeight)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // The bar's background stays put and shrinks as the toolbar leaves, always covering the status bar.
                    val barHeight = maxOf(statusBarHeight, toolbarHeight - scroll.offset)
                    val shown = opacity().coerceIn(0f, 1f)
                    val scrim = Color.Black.copy(alpha = SCRIM_ALPHA * (1f - shown))
                    val scrimHeight = barHeight + ScrimOverhang.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to scrim,
                            0.7f to scrim.copy(alpha = scrim.alpha / 2),
                            1f to Color.Transparent,
                            endY = scrimHeight,
                        ),
                        size = size.copy(height = scrimHeight),
                    )
                    drawRect(surface.copy(alpha = shown), size = size.copy(height = barHeight))
                }
                .graphicsLayer { translationY = -scroll.offset }
                .drawWithContent {
                    // What slides up must not draw over the status bar icons.
                    clipRect(top = statusBarHeight + scroll.offset) { this@drawWithContent.drawContent() }
                },
        ) {
            Box(
                Modifier
                    .onSizeChanged { toolbarHeight = it.height }
                    .graphicsLayer { alpha = toolbarRowAlpha(scroll.offset, scroll.toolbarRow) },
            ) {
                toolbar(colors)
            }
            Box(
                Modifier
                    .offset { IntOffset(0, toolbarHeight + tabsDrop().roundToInt()) }
                    .onSizeChanged { tabsHeight = it.height },
            ) {
                tabs(colors)
            }
        }
    }
}

/** Places the pages as far up as the chrome moved, taller by as much, so their bottom stays put. */
private fun Modifier.followChromeOffset(scroll: TabChromeScrollState): Modifier = layout { measurable, constraints ->
    val offset = scroll.offset.roundToInt()
    val height = constraints.maxHeight
    val placeable = measurable.measure(constraints.copy(minHeight = height + offset, maxHeight = height + offset))
    layout(placeable.width, height) { placeable.place(0, -offset) }
}
