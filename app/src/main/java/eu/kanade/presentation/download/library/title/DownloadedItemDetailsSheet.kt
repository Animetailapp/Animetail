package eu.kanade.presentation.download.library.title

import android.text.format.DateUtils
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.download.library.components.DownloadCover
import eu.kanade.presentation.download.library.components.DownloadDetailTag
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.domain.mediaCodecName
import eu.kanade.tachiyomi.ui.download.library.domain.videoProgress
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.util.system.localizedItemName
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DownloadedItemDetailsSheet(
    item: DownloadedItem,
    anime: Boolean,
    title: DownloadedTitle,
    reader: DownloadItemMetadataReader,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val texts = remember(anime) { downloadedItemTexts(anime) }
    val duration by rememberDownloadDuration(item, anime, reader)
    val videoMetadata by rememberDownloadedVideoMetadata(item.file, anime, reader)
    val pageCount by rememberDownloadedChapterPageCount(item.file, anime, reader)
    val preview = item.previewUrl?.takeIf { anime && it.isNotBlank() }
    val progress = if (anime) item.videoProgress(duration) else null
    val file = item.file
    val modified = file?.modifiedAt?.takeIf { it > 0 }?.let {
        DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
    }
    val edition = item.scanlator?.takeIf(String::isNotBlank)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 600.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preview == null) {
                    DownloadCover(
                        title.cover,
                        Modifier.width(56.dp).aspectRatio(0.70f).clip(MaterialTheme.shapes.small),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        context.localizedItemName(item.name, anime),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(title.title, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (preview != null) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.large)) {
                    DownloadCover(title.cover, Modifier.matchParentSize())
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
                        DownloadDetailTag(stringResource(texts.statusOf(item)))
                        if (item.bookmarked) DownloadDetailTag(stringResource(MR.strings.action_filter_bookmarked))
                        file?.let { DownloadDetailTag(downloadSizeText(it.bytes)) }
                        duration?.let { DownloadDetailTag(DateUtils.formatElapsedTime(it / 1000)) }
                    }
                    edition?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    if (item.started && !item.finished) {
                        val resume = stringResource(texts.resumeLabel, texts.resumePosition(item.position))
                        Text(resume, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    }
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                        )
                    }
                }
            }
            val fileRows = buildList {
                add(stringResource(TLMR.strings.downloads_file_name) to (file?.fileName ?: item.name))
                file?.let { add(stringResource(TLMR.strings.downloads_file_size) to downloadSizeText(it.bytes)) }
                file?.let { add(stringResource(TLMR.strings.downloads_file_path) to it.filePath) }
                file?.fileName?.substringAfterLast('.', "")?.takeIf(String::isNotBlank)?.let {
                    add(stringResource(TLMR.strings.downloads_file_format) to it.uppercase())
                }
                modified?.let { add(stringResource(TLMR.strings.downloads_file_modified) to it) }
                edition?.let { add(stringResource(TLMR.strings.downloads_item_release) to it) }
                if (!anime) {
                    pageCount?.let {
                        add(
                            stringResource(TLMR.strings.downloads_page_count) to
                                stringResource(TLMR.strings.downloads_page_count_value, it),
                        )
                    }
                }
            }
            DownloadDetailsSection(stringResource(TLMR.strings.downloads_file_section), fileRows)

            val videoRows = buildList {
                videoMetadata?.let { metadata ->
                    val width = metadata.width
                    val height = metadata.height
                    if (width != null && height != null) {
                        add(
                            stringResource(TLMR.strings.downloads_video_resolution) to
                                stringResource(
                                    TLMR.strings.downloads_video_resolution_value,
                                    width,
                                    height,
                                    videoQualityText(height),
                                ),
                        )
                    }
                    metadata.videoMime?.let {
                        add(stringResource(TLMR.strings.downloads_video_codec) to mediaCodecName(it))
                    }
                    metadata.videoBitrate?.let {
                        add(stringResource(TLMR.strings.downloads_video_bitrate) to mediaBitrateText(it))
                    }
                    metadata.frameRate?.let {
                        add(stringResource(TLMR.strings.downloads_video_frame_rate) to frameRateText(it))
                    }
                    metadata.audioMime?.let {
                        add(stringResource(TLMR.strings.downloads_audio_codec) to mediaCodecName(it))
                    }
                    metadata.audioBitrate?.let {
                        add(stringResource(TLMR.strings.downloads_audio_bitrate) to mediaBitrateText(it))
                    }
                    metadata.audioSampleRate?.let {
                        add(stringResource(TLMR.strings.downloads_audio_sample_rate) to sampleRateText(it))
                    }
                    metadata.audioChannels?.let {
                        add(stringResource(TLMR.strings.downloads_audio_channels) to audioChannelsText(it))
                    }
                    add(stringResource(TLMR.strings.downloads_video_tracks) to metadata.videoTrackCount.toString())
                    add(stringResource(TLMR.strings.downloads_audio_tracks) to metadata.audioTrackCount.toString())
                    add(
                        stringResource(TLMR.strings.downloads_subtitle_tracks) to
                            metadata.subtitleTrackCount.toString(),
                    )
                }
                duration?.let {
                    add(
                        stringResource(TLMR.strings.downloads_item_duration) to
                            DateUtils.formatElapsedTime(it / 1000),
                    )
                }
            }
            if (anime && videoRows.isNotEmpty()) {
                DownloadDetailsSection(stringResource(TLMR.strings.downloads_video_section), videoRows)
            }
        }
    }
}
