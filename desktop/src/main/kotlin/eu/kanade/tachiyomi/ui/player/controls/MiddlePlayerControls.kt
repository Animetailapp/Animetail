package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import kotlin.math.abs

/**
 * 1:1 desktop port of Android's `MiddlePlayerControls`.
 */
@Composable
fun MiddlePlayerControls(
    hasPrevious: Boolean,
    onSkipPrevious: () -> Unit,
    isLoading: Boolean,
    controlsShown: Boolean,
    areControlsLocked: Boolean,
    showLoadingCircle: Boolean,
    paused: Boolean,
    gestureSeekAmount: Pair<Int, Int>?,
    onPlayPauseClick: () -> Unit,
    hasNext: Boolean,
    onSkipNext: () -> Unit,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            ControlsButton(
                icon = Icons.Filled.SkipPrevious,
                onClick = onSkipPrevious,
                enabled = hasPrevious,
                contentDescription = stringRes("action_previous_episode", "Previous"),
                modifier = Modifier.size(56.dp),
            )
        }

        val interaction = remember { MutableInteractionSource() }
        when {
            gestureSeekAmount != null -> {
                val sign = if (gestureSeekAmount.second >= 0) "+" else "-"
                val deltaText = formatSeekSeconds(abs(gestureSeekAmount.second))
                val targetText =
                    formatSeekSeconds((gestureSeekAmount.first + gestureSeekAmount.second).coerceAtLeast(0))
                Text(
                    text = stringRes(
                        "player_gesture_seek_indicator",
                        "%1\$s%2\$s\n(%3\$s)",
                        sign,
                        deltaText,
                        targetText,
                    ),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        shadow = Shadow(Color.Black, blurRadius = 5f),
                    ),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }

            isLoading && showLoadingCircle -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(72.dp),
                    color = Color.White,
                )
            }

            else -> {
                AnimatedVisibility(
                    visible = controlsShown && !areControlsLocked,
                    enter = enter,
                    exit = exit,
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = Color.White),
                                onClick = onPlayPauseClick,
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = stringRes(
                                if (paused) "action_play" else "action_pause",
                                if (paused) "Play" else "Pause",
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            ControlsButton(
                icon = Icons.Filled.SkipNext,
                onClick = onSkipNext,
                enabled = hasNext,
                contentDescription = stringRes("action_next_episode", "Next"),
                modifier = Modifier.size(56.dp),
            )
        }
    }
}

private fun formatSeekSeconds(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
