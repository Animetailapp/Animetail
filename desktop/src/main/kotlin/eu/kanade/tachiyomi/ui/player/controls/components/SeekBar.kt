package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.MergedChapter

/**
 * 1:1 desktop port of Android's `SeekBarWithTimers` seekbar track with chapter & A-B loop markers.
 */
@Composable
fun SeekBarWithMarkers(
    positionSeconds: Double,
    durationSeconds: Double,
    chapters: List<MergedChapter>,
    abLoopA: Double?,
    abLoopB: Double?,
    onSeekChange: (Double) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Slider(
            value = if (durationSeconds > 0.0) (positionSeconds / durationSeconds).toFloat().coerceIn(0f, 1f) else 0f,
            onValueChange = { fraction -> onSeekChange(fraction * durationSeconds) },
            onValueChangeFinished = onSeekFinished,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            enabled = durationSeconds > 0.0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (durationSeconds > 0.0 && (chapters.isNotEmpty() || abLoopA != null || abLoopB != null)) {
            val skipHighlight = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            val loopHighlight = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .padding(horizontal = 10.dp),
            ) {
                val w = size.width
                val trackY = size.height / 2f
                if (abLoopA != null && abLoopB != null && abLoopB > abLoopA) {
                    val af = (abLoopA / durationSeconds).toFloat().coerceIn(0f, 1f)
                    val bf = (abLoopB / durationSeconds).toFloat().coerceIn(af, 1f)
                    drawRect(
                        color = loopHighlight,
                        topLeft = Offset(af * w, trackY - 4.dp.toPx()),
                        size = Size((bf - af) * w, 8.dp.toPx()),
                    )
                }
                if (abLoopA != null) {
                    val af = (abLoopA / durationSeconds).toFloat().coerceIn(0f, 1f)
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = Offset(af * w, trackY - 6.dp.toPx()),
                        end = Offset(af * w, trackY + 6.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                    )
                }
                if (abLoopB != null) {
                    val bf = (abLoopB / durationSeconds).toFloat().coerceIn(0f, 1f)
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = Offset(bf * w, trackY - 6.dp.toPx()),
                        end = Offset(bf * w, trackY + 6.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                    )
                }
                chapters.forEach { ch ->
                    val startFrac = (ch.startSeconds / durationSeconds).toFloat().coerceIn(0f, 1f)
                    val endFrac = (ch.endSeconds / durationSeconds).toFloat().coerceIn(startFrac, 1f)
                    if (ch.isSkipSegment && endFrac > startFrac) {
                        drawRect(
                            color = skipHighlight,
                            topLeft = Offset(startFrac * w, trackY - 3.dp.toPx()),
                            size = Size((endFrac - startFrac) * w, 6.dp.toPx()),
                        )
                    }
                    if (startFrac > 0.005f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.8f),
                            start = Offset(startFrac * w, trackY - 5.dp.toPx()),
                            end = Offset(startFrac * w, trackY + 5.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }
            }
        }
    }
}
