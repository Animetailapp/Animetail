package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadCover
import eu.kanade.presentation.download.library.components.DownloadDetailTag
import eu.kanade.presentation.download.library.components.DownloadTexts
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DownloadedItemDetailsSheet(
    item: DownloadedItem,
    anime: Boolean,
    title: String,
    cover: Any?,
    reader: DownloadItemMetadataReader,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val duration by rememberDownloadDuration(item, anime, reader)
    val videoMetadata by rememberDownloadedVideoMetadata(item.file, anime, reader)
    val pageCount by rememberDownloadedChapterPageCount(item.file, anime, reader)
    val preview = item.previewUrl?.takeIf { anime && it.isNotBlank() }
    val progress = if (anime) item.progressFraction(duration) else null
    val file = item.file
    val modified = file?.modifiedAt?.takeIf { it > 0L }?.let {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
    }
    val edition = item.scanlator?.takeIf(String::isNotBlank)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preview == null) {
                    DownloadCover(
                        cover = cover,
                        modifier = Modifier.width(56.dp).aspectRatio(0.70f).clip(MaterialTheme.shapes.small),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (preview != null) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.large)) {
                    DownloadCover(cover, Modifier.matchParentSize())
                    AsyncImage(
                        model = preview,
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val statusText = when {
                            item.finished -> stringRes("completed", "Finished")
                            item.started -> stringRes("downloads_filter_in_progress", "In progress")
                            else -> stringRes("label_downloaded", "Downloaded")
                        }
                        DownloadDetailTag(statusText)
                        if (item.bookmarked) {
                            DownloadDetailTag(stringRes("action_filter_bookmarked", "Bookmarked"))
                        }
                        file?.let { DownloadDetailTag(DownloadTexts.formatFileSize(it.bytes)) }
                        duration?.let { DownloadDetailTag(formatElapsedDurationMs(it)) }
                    }
                    edition?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        )
                    }
                }
            }

            val fileNameLabel = stringRes("downloads_file_name", "File name")
            val fileSizeLabel = stringRes("downloads_file_size", "File size")
            val filePathLabel = stringRes("downloads_file_path", "File path")
            val fileFormatLabel = stringRes("downloads_file_format", "Format")
            val fileModifiedLabel = stringRes("downloads_file_modified", "Modified")
            val releaseLabel = stringRes("downloads_item_release", "Release")
            val pageCountLabel = stringRes("downloads_page_count", "Pages")
            val pageCountVal = pageCount?.let { stringRes("downloads_page_count_value", "%d pages", it) }

            val fileRows = buildList {
                add(fileNameLabel to (file?.fileName ?: item.name))
                file?.let { add(fileSizeLabel to DownloadTexts.formatFileSize(it.bytes)) }
                file?.let { add(filePathLabel to it.filePath) }
                file?.fileName?.substringAfterLast('.', "")?.takeIf(String::isNotBlank)?.let {
                    add(fileFormatLabel to it.uppercase(Locale.US))
                }
                modified?.let { add(fileModifiedLabel to it) }
                edition?.let { add(releaseLabel to it) }
                if (!anime && pageCountVal != null) {
                    add(pageCountLabel to pageCountVal)
                }
            }
            DownloadDetailsSection(stringRes("downloads_file_section", "File"), fileRows)

            if (anime) {
                val resLabel = stringRes("downloads_video_resolution", "Resolution")
                val vCodecLabel = stringRes("downloads_video_codec", "Video codec")
                val vBitrateLabel = stringRes("downloads_video_bitrate", "Video bitrate")
                val fpsLabel = stringRes("downloads_video_frame_rate", "Frame rate")
                val aCodecLabel = stringRes("downloads_audio_codec", "Audio codec")
                val aBitrateLabel = stringRes("downloads_audio_bitrate", "Audio bitrate")
                val aSampleLabel = stringRes("downloads_audio_sample_rate", "Sample rate")
                val aChannelsLabel = stringRes("downloads_audio_channels", "Audio channels")
                val vTracksLabel = stringRes("downloads_video_tracks", "Video tracks")
                val aTracksLabel = stringRes("downloads_audio_tracks", "Audio tracks")
                val sTracksLabel = stringRes("downloads_subtitle_tracks", "Subtitle tracks")
                val durationLabel = stringRes("downloads_item_duration", "Duration")

                val videoRows = buildList {
                    videoMetadata?.let { meta ->
                        if (meta.width != null && meta.height != null) {
                            add(resLabel to "${meta.width}×${meta.height}")
                        }
                        meta.videoMime?.let { add(vCodecLabel to it) }
                        meta.videoBitrate?.let { add(vBitrateLabel to formatBitrate(it)) }
                        meta.frameRate?.let { add(fpsLabel to String.format(Locale.US, "%.2f fps", it)) }
                        meta.audioMime?.let { add(aCodecLabel to it) }
                        meta.audioBitrate?.let { add(aBitrateLabel to formatBitrate(it)) }
                        meta.audioSampleRate?.let { add(aSampleLabel to "$it Hz") }
                        meta.audioChannels?.let { add(aChannelsLabel to it.toString()) }
                        add(vTracksLabel to meta.videoTrackCount.toString())
                        add(aTracksLabel to meta.audioTrackCount.toString())
                        add(sTracksLabel to meta.subtitleTrackCount.toString())
                    }
                    duration?.let { add(durationLabel to formatElapsedDurationMs(it)) }
                }
                if (videoRows.isNotEmpty()) {
                    DownloadDetailsSection(stringRes("downloads_video_section", "Video"), videoRows)
                }
            }
        }
    }
}

private fun formatBitrate(bps: Long): String {
    if (bps <= 0L) return "0 bps"
    val kbps = bps / 1000.0
    if (kbps < 1000.0) return String.format(Locale.US, "%.0f kbps", kbps)
    return String.format(Locale.US, "%.2f Mbps", kbps / 1000.0)
}
