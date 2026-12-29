package eu.kanade.presentation.download

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadItemState
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueSummary
import eu.kanade.tachiyomi.ui.download.anime.DownloadFormat
import eu.kanade.tachiyomi.ui.download.anime.DownloadProgress
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Error
import mihon.icons.materialsymbols.rounded.Pause
import mihon.icons.materialsymbols.rounded.Schedule
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleIconBadge
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val AppleGreen = Color(0xFF34C759)
private val AppleOrange = Color(0xFFFF9500)

/** Numbers that change every second keep their width. */
@Composable
private fun tabularFootnote(): TextStyle = AppleTypography.footnote.tabular()

/**
 * The text of an anime download queue row: titles, circular progress ring and status.
 */
@Composable
fun AnimeDownloadItemBody(
    title: String,
    episodeName: String,
    state: AnimeDownloadItemState?,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val progress = (state as? AnimeDownloadItemState.Downloading)?.progress
    val fraction = when (state) {
        is AnimeDownloadItemState.Downloading -> progress?.fraction
        is AnimeDownloadItemState.Converting -> state.fraction
        AnimeDownloadItemState.Finished -> 1f
        else -> null
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = AppleTypography.body.tabular().copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (fraction != null && (state is AnimeDownloadItemState.Downloading || state is AnimeDownloadItemState.Converting)) {
                    Text(
                        text = stringResource(AYMR.strings.episode_download_progress, (fraction * 100).toInt()),
                        color = appleColors.accent,
                        style = AppleTypography.caption1.tabular(),
                    )
                }
            }
            Text(
                text = episodeName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = AppleTypography.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state?.let { StatusText(it) }
        }

        if (state != null) {
            AnimeDownloadProgressRing(state = state, fraction = fraction)
        }
    }
}

@Composable
private fun AnimeDownloadProgressRing(
    state: AnimeDownloadItemState,
    fraction: Float?,
) {
    val appleColors = LocalAppleColors.current
    val stalled = (state as? AnimeDownloadItemState.Downloading)?.progress?.stalled == true
    val ringColor = when {
        state is AnimeDownloadItemState.Failed -> appleColors.destructive
        state == AnimeDownloadItemState.Finished -> AppleGreen
        state == AnimeDownloadItemState.Unfinished -> AppleOrange
        stalled -> MaterialTheme.colorScheme.outline
        else -> appleColors.accent
    }

    when {
        fraction != null -> {
            CircularDownloadRing(
                fraction = fraction,
                color = ringColor,
                isFinished = state == AnimeDownloadItemState.Finished,
            )
        }

        state is AnimeDownloadItemState.Downloading || state == AnimeDownloadItemState.Starting -> {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppleActivitySpinner(
                    modifier = Modifier.size(22.dp),
                    color = ringColor,
                )
            }
        }

        state is AnimeDownloadItemState.Failed -> {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Error,
                    contentDescription = null,
                    tint = appleColors.destructive,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        state == AnimeDownloadItemState.Paused || state == AnimeDownloadItemState.PausedAlone -> {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Pause,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        else -> {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun CircularDownloadRing(
    fraction: Float,
    color: Color,
    isFinished: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val clamped = fraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (reduceMotion) clamped else clamped,
        label = "circularDownloadProgress",
    )
    val effectiveFraction = if (reduceMotion) clamped else animatedFraction
    val trackColor = appleColors.separator.copy(alpha = 0.45f)

    Box(
        modifier = modifier.size(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val strokeWidth = 3.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            if (effectiveFraction > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * effectiveFraction,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        if (isFinished) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Check,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun StatusText(state: AnimeDownloadItemState) {
    val appleColors = LocalAppleColors.current
    val (text, color) = when (state) {
        AnimeDownloadItemState.Queued -> stringResource(TLMR.strings.download_state_queued) to null

        AnimeDownloadItemState.Paused,
        AnimeDownloadItemState.PausedAlone,
        -> stringResource(AYMR.strings.download_paused) to null

        AnimeDownloadItemState.Starting -> stringResource(TLMR.strings.download_state_starting) to null

        is AnimeDownloadItemState.Downloading -> state.progress?.let { progressText(it) to null }
            ?: (stringResource(TLMR.strings.download_state_preparing) to null)

        is AnimeDownloadItemState.Converting -> stringResource(TLMR.strings.download_state_converting) to null

        AnimeDownloadItemState.Unfinished ->
            stringResource(TLMR.strings.download_state_unfinished) to AppleOrange

        is AnimeDownloadItemState.Failed -> return FailureText(state.failure)

        AnimeDownloadItemState.Finished ->
            stringResource(TLMR.strings.download_state_finished) to AppleGreen
    }
    Text(
        text = text,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = tabularFootnote(),
    )
}

/** Why the download failed, and the videos that failed. */
@Composable
private fun FailureText(failure: AnimeDownload.Failure) {
    val appleColors = LocalAppleColors.current
    Text(
        text = failure.reason,
        color = appleColors.destructive,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        style = AppleTypography.footnote,
    )
    if (failure.failedVideos.isNotEmpty()) {
        Text(
            text = stringResource(TLMR.strings.download_failed_videos, failure.failedVideos.joinToString()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = AppleTypography.footnote,
        )
    }
}

/** "123 MB of ~456 MB · 2.10 MB/s · 3m 05s left", leaving out what isn't known. */
@Composable
private fun progressText(progress: DownloadProgress): String {
    val downloaded = DownloadFormat.bytes(progress.downloadedBytes)
    val size = when {
        progress.totalBytes == null -> downloaded.takeIf { progress.downloadedBytes > 0 }

        progress.totalBytesEstimated -> stringResource(
            TLMR.strings.download_progress_size_estimated,
            downloaded,
            DownloadFormat.bytes(progress.totalBytes),
        )

        else -> stringResource(
            TLMR.strings.download_progress_size,
            downloaded,
            DownloadFormat.bytes(progress.totalBytes),
        )
    }
    val rest = if (progress.stalled) {
        listOf(stringResource(TLMR.strings.download_state_stalled))
    } else {
        listOfNotNull(
            progress.bytesPerSecond?.let(DownloadFormat::speed),
            progress.timeLeft?.let { stringResource(TLMR.strings.download_time_left, DownloadFormat.timeLeft(it)) },
        )
    }
    return (listOfNotNull(size) + rest).joinToString(SEPARATOR)
        .ifEmpty { stringResource(AYMR.strings.downloading) }
}

/** The header of the anime download queue: how many are downloading, how fast, and until when. */
@Composable
fun AnimeDownloadQueueSummaryCard(
    summary: AnimeDownloadQueueSummary,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val (icon, badgeColor, headline) = when {
        summary.active > 0 -> Triple(
            MaterialSymbols.Rounded.Download,
            appleColors.accent,
            stringResource(TLMR.strings.download_summary_active, summary.active, summary.total),
        )

        summary.paused -> Triple(
            MaterialSymbols.Rounded.Pause,
            AppleOrange,
            stringResource(TLMR.strings.download_summary_paused, summary.total),
        )

        else -> Triple(
            MaterialSymbols.Rounded.Schedule,
            Color(0xFF8E8E93),
            stringResource(TLMR.strings.download_summary_queued, summary.total),
        )
    }
    val details = listOfNotNull(
        summary.bytesPerSecond?.takeIf { summary.active > 0 }?.let(DownloadFormat::speed),
        summary.timeLeft?.let { stringResource(TLMR.strings.download_summary_time_left, DownloadFormat.timeLeft(it)) },
    )
    AppleGroupedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = AppleShapes.Medium,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryIcon(icon = icon, badgeColor = badgeColor)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = headline,
                    style = AppleTypography.headline.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(SEPARATOR),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = tabularFootnote(),
                    )
                }
                if (summary.unfinished > 0) {
                    Text(
                        text = stringResource(TLMR.strings.download_summary_unfinished, summary.unfinished),
                        color = AppleOrange,
                        style = AppleTypography.footnote.tabular(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryIcon(icon: ImageVector, badgeColor: Color) {
    AppleIconBadge(
        icon = icon,
        containerColor = badgeColor,
        size = 32.dp,
    )
}

private const val SEPARATOR = " · "

// Previews of each row state and the header, for screenshots

private val previewStates: List<Pair<String, AnimeDownloadItemState>> = listOf(
    "Episode 4 - Queued" to AnimeDownloadItemState.Queued,
    "Episode 6 - Finding a server" to AnimeDownloadItemState.Starting,
    "Episode 7 - Direct download, size known" to AnimeDownloadItemState.Downloading(
        DownloadProgress(
            fraction = 0.42f,
            downloadedBytes = 210_000_000,
            totalBytes = 500_000_000,
            totalBytesEstimated = false,
            bytesPerSecond = 2_400_000.0,
            timeLeft = 2.minutes + 5.seconds,
            stalled = false,
        ),
    ),
    "Episode 8 - HLS, duration based" to AnimeDownloadItemState.Downloading(
        DownloadProgress(
            fraction = 0.63f,
            downloadedBytes = 180_000_000,
            totalBytes = 285_700_000,
            totalBytesEstimated = true,
            bytesPerSecond = 1_350_000.0,
            timeLeft = 12.minutes,
            stalled = false,
        ),
    ),
    "Episode 9 - HLS, no duration" to AnimeDownloadItemState.Downloading(
        DownloadProgress(
            fraction = null,
            downloadedBytes = 54_300_000,
            totalBytes = null,
            totalBytesEstimated = false,
            bytesPerSecond = 980_000.0,
            timeLeft = null,
            stalled = false,
        ),
    ),
    "Episode 10 - Stalled" to AnimeDownloadItemState.Downloading(
        DownloadProgress(
            fraction = 0.18f,
            downloadedBytes = 61_000_000,
            totalBytes = 338_000_000,
            totalBytesEstimated = true,
            bytesPerSecond = 0.0,
            timeLeft = null,
            stalled = true,
        ),
    ),
    "Episode 15 - Converting" to AnimeDownloadItemState.Converting(0.42f),
    "Episode 11 - Paused" to AnimeDownloadItemState.Paused,
    "Episode 12 - Stopped" to AnimeDownloadItemState.Unfinished,
    "Episode 14 - Failed" to AnimeDownloadItemState.Failed(
        AnimeDownload.Failure("Server returned 403 Forbidden", listOf("Server A - 1080p", "Server B - 720p")),
    ),
    "Episode 13 - Finished" to AnimeDownloadItemState.Finished,
)

@PreviewLightDark
@Composable
private fun AnimeDownloadItemBodyPreview() {
    TachiyomiPreviewTheme {
        Surface {
            Column {
                AnimeDownloadQueueSummaryCard(
                    AnimeDownloadQueueSummary(
                        total = 14,
                        active = 2,
                        unfinished = 1,
                        bytesPerSecond = 3_750_000.0,
                        timeLeft = 12.minutes,
                        paused = false,
                    ),
                )
                previewStates.forEach { (episode, state) ->
                    AnimeDownloadItemBody(
                        title = "Frieren: Beyond Journey's End",
                        episodeName = episode,
                        state = state,
                        modifier = Modifier.padding(
                            horizontal = MaterialTheme.padding.medium,
                            vertical = MaterialTheme.padding.small,
                        ),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AnimeDownloadQueueSummaryPreview() {
    TachiyomiPreviewTheme {
        Surface {
            Column {
                AnimeDownloadQueueSummaryCard(
                    AnimeDownloadQueueSummary(14, 0, 0, null, null, paused = true),
                )
                AnimeDownloadQueueSummaryCard(
                    AnimeDownloadQueueSummary(3, 0, 0, null, null, paused = false),
                )
            }
        }
    }
}
