package eu.kanade.presentation.track.anime

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.track.manga.TrackInfoEntryCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AnimeTrackUiEntry(
    val trackerId: Long,
    val trackerName: String,
    val logoColor: Color,
    val track: TrackItem?,
    val statusLabel: String? = null,
    val scoreDisplay: String? = null,
    val supportsScoring: Boolean = true,
    val supportsWatchingDates: Boolean = true,
    val supportsPrivateTracking: Boolean = false,
)

@Composable
fun AnimeTrackInfoDialogHome(
    trackItems: List<AnimeTrackUiEntry>,
    dateFormat: DateTimeFormatter,
    isSeason: Boolean = false,
    onStatusClick: (AnimeTrackUiEntry) -> Unit,
    onEpisodeClick: (AnimeTrackUiEntry) -> Unit,
    onScoreClick: (AnimeTrackUiEntry) -> Unit,
    onStartDateEdit: (AnimeTrackUiEntry) -> Unit,
    onEndDateEdit: (AnimeTrackUiEntry) -> Unit,
    onNewSearch: (AnimeTrackUiEntry) -> Unit,
    onOpenInBrowser: (AnimeTrackUiEntry) -> Unit,
    onRemoved: (AnimeTrackUiEntry) -> Unit,
    onCopyLink: (AnimeTrackUiEntry) -> Unit,
    onTogglePrivate: (AnimeTrackUiEntry) -> Unit,
) {
    val zoneId = ZoneId.systemDefault()
    Column(
        modifier = Modifier
            .animateContentSize()
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        trackItems.forEach { item ->
            val track = item.track
            val episodesText = if (track != null) {
                val seen = track.progress.toInt()
                if (track.totalCount > 0) "$seen / ${track.totalCount}" else "$seen"
            } else {
                ""
            }
            val startDateText = track?.startDate?.takeIf { item.supportsWatchingDates && it > 0L }?.let { millis ->
                dateFormat.format(Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate())
            }
            val finishDateText = track?.finishDate?.takeIf { item.supportsWatchingDates && it > 0L }?.let { millis ->
                dateFormat.format(Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate())
            }
            TrackInfoEntryCard(
                trackerName = item.trackerName,
                logoColor = item.logoColor,
                title = track?.title,
                status = item.statusLabel,
                progressLabel = if (isSeason) {
                    stringRes("pref_library_season", "Season")
                } else {
                    stringRes("episodes", "Episodes")
                },
                progressValue = episodesText,
                score = item.scoreDisplay.takeIf { item.supportsScoring && (track?.score ?: 0.0) != 0.0 },
                startDate = startDateText,
                endDate = finishDateText,
                isPrivate = false,
                supportsPrivate = item.supportsPrivateTracking,
                onStatusClick = { onStatusClick(item) },
                onProgressClick = { onEpisodeClick(item) },
                onScoreClick = if (item.supportsScoring) {
                    { onScoreClick(item) }
                } else {
                    null
                },
                onStartDateClick = if (item.supportsWatchingDates) {
                    { onStartDateEdit(item) }
                } else {
                    null
                },
                onEndDateClick = if (item.supportsWatchingDates) {
                    { onEndDateEdit(item) }
                } else {
                    null
                },
                onNewSearch = { onNewSearch(item) },
                onOpenInBrowser = { onOpenInBrowser(item) },
                onRemoved = { onRemoved(item) },
                onCopyLink = { onCopyLink(item) },
                onTogglePrivate = { onTogglePrivate(item) },
            )
        }
    }
}
