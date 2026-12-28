package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.player.components.LeftSideOvalShape
import eu.kanade.presentation.player.components.RightSideOvalShape
import eu.kanade.tachiyomi.ui.player.controls.components.BrightnessOverlay
import eu.kanade.tachiyomi.ui.player.controls.components.DoubleTapSeekTriangles
import eu.kanade.tachiyomi.ui.player.controls.components.PlayerUpdatePill
import eu.kanade.tachiyomi.ui.player.controls.components.ThumbnailPreview
import eu.kanade.tachiyomi.ui.player.controls.components.VerticalBrightnessSlider
import eu.kanade.tachiyomi.ui.player.controls.components.VerticalVolumeSlider

/**
 * 1:1 desktop port of Android's `PlayerControls` container.
 *
 * When [useDockedBars] is `true`, top/bottom controls and side panels are laid out strictly
 * outside [videoContent] so heavyweight AWT `SwingPanel` video surfaces (`libmpv`) have zero
 * z-order overlap on Windows.
 */
@Composable
fun PlayerControls(
    controlsShown: Boolean,
    topLeft: @Composable () -> Unit,
    topRight: @Composable () -> Unit,
    middle: @Composable () -> Unit,
    seekBar: @Composable () -> Unit,
    bottomLeft: @Composable () -> Unit,
    bottomRight: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    useDockedBars: Boolean = false,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    videoContent: @Composable BoxScope.() -> Unit = {},
    sidePanelContent: @Composable () -> Unit = {},
    skipBarContent: @Composable () -> Unit = {},
    osdText: String = "",
    doubleTapSeek: Pair<Boolean, Int>? = null,
    overlayBrightness: Float = 0f,
    verticalVolume: Int? = null,
    verticalBrightness: Int? = null,
    maxVolume: Int = 150,
    onVerticalVolumeChange: (Int) -> Unit = {},
    onVerticalBrightnessChange: (Int) -> Unit = {},
    thumbnailPreviewPosition: Double? = null,
    thumbnailPreviewModel: Any? = null,
) {
    if (useDockedBars) {
        Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
            AnimatedVisibility(visible = controlsShown, enter = enter, exit = exit) {
                Surface(
                    color = Color(0xFF141418),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            topLeft()
                        }
                        topRight()
                    }
                }
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Black)) {
                    videoContent()
                    if (overlayBrightness < 0f) {
                        BrightnessOverlay(brightness = overlayBrightness)
                    }
                    if (doubleTapSeek != null) {
                        val (isForward, seconds) = doubleTapSeek
                        Box(
                            modifier = Modifier
                                .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                                .clip(if (isForward) RightSideOvalShape else LeftSideOvalShape)
                                .background(Color.Black.copy(alpha = 0.4f))
                                .padding(horizontal = 24.dp, vertical = 18.dp),
                        ) {
                            DoubleTapSeekTriangles(isForward = isForward, seconds = seconds)
                        }
                    }
                    if (verticalVolume != null) {
                        VerticalVolumeSlider(
                            volume = verticalVolume,
                            maxVolume = maxVolume,
                            onVolumeChange = onVerticalVolumeChange,
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
                        )
                    }
                    if (verticalBrightness != null) {
                        VerticalBrightnessSlider(
                            brightness = verticalBrightness,
                            onBrightnessChange = onVerticalBrightnessChange,
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
                        )
                    }
                    if (osdText.isNotBlank()) {
                        PlayerUpdatePill(
                            text = osdText,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                        )
                    }
                    if (thumbnailPreviewPosition != null) {
                        ThumbnailPreview(
                            positionSeconds = thumbnailPreviewPosition,
                            thumbnailModel = thumbnailPreviewModel,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                        )
                    }
                    Box(modifier = Modifier.align(Alignment.Center)) {
                        middle()
                    }
                }
                sidePanelContent()
            }

            skipBarContent()

            AnimatedVisibility(visible = controlsShown, enter = enter, exit = exit) {
                Surface(
                    color = Color(0xFF141418),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        seekBar()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            bottomLeft()
                            bottomRight()
                        }
                    }
                }
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        videoContent()

        AnimatedVisibility(
            visible = controlsShown,
            enter = enter,
            exit = exit,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                topLeft()
                topRight()
            }
        }

        Box(modifier = Modifier.align(Alignment.Center)) {
            middle()
        }

        AnimatedVisibility(
            visible = controlsShown,
            enter = enter,
            exit = exit,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                seekBar()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bottomLeft()
                    bottomRight()
                }
            }
        }
    }
}
