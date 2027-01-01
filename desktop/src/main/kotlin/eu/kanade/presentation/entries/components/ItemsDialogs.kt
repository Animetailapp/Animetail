package eu.kanade.presentation.entries.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.ClipboardImageHelper
import com.animetail.desktop.track.CastMember
import com.animetail.desktop.track.DesktopTracker
import com.animetail.desktop.track.RelatedMediaItem
import com.animetail.desktop.track.TrackerSearchResult
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.MediaPosterCard
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.components.formatRelativeDate
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.CoverBasedTheme
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import eu.kanade.presentation.entries.anime.*
import eu.kanade.presentation.entries.anime.components.*
import eu.kanade.presentation.entries.manga.components.*
import eu.kanade.presentation.entries.components.*
import eu.kanade.tachiyomi.ui.entries.anime.*
import eu.kanade.tachiyomi.ui.entries.anime.track.*
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.*


@Composable
fun DateOverrideDialog(onApply: (Long) -> Unit, onDismiss: () -> Unit) {
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var dateInput by remember { mutableStateOf(dateFmt.format(Date())) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("desktop_change_date")) },
        text = {
            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                label = { Text(stringRes("desktop_date_hint_iso", "YYYY-MM-DD")) },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val millis = if (dateInput.isBlank()) {
                        0L
                    } else {
                        runCatching { dateFmt.parse(dateInput.trim())?.time ?: 0L }.getOrDefault(0L)
                    }
                    onApply(millis)
                },
            ) { Text(tr("desktop_apply")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}


@Composable
fun CustomDownloadAmountDialog(
    mediaType: MediaType,
    maxUnseen: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var countInput by remember { mutableStateOf(if (maxUnseen > 0) minOf(10, maxUnseen).toString() else "5") }
    val parsed = countInput.toIntOrNull() ?: 0
    val countLabel = if (mediaType == MediaType.ANIME) {
        tr("desktop_episodes_count")
    } else {
        tr("desktop_chapters_count")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("desktop_custom_download_title")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$countLabel ($maxUnseen):",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { countInput = (parsed - 1).coerceAtLeast(1).toString() },
                    ) { Text("−") }
                    OutlinedTextField(
                        value = countInput,
                        onValueChange = { countInput = it.filter { c -> c.isDigit() } },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { countInput = (parsed + 1).coerceAtLeast(1).toString() },
                    ) { Text("+") }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsed > 0,
                onClick = { onConfirm(parsed) },
            ) { Text(stringRes("action_download", "Download")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
fun SetIntervalDialog(
    interval: Int,
    nextUpdateMillis: Long?,
    isManga: Boolean,
    onDismissRequest: () -> Unit,
    onValueChanged: (Int) -> Unit,
) {
    var selectedInterval by remember { mutableIntStateOf(if (interval < 0) (-interval).coerceIn(0, 28) else 0) }
    val nextUpdateDays = remember(nextUpdateMillis) {
        if (nextUpdateMillis != null && nextUpdateMillis > 0L) {
            val diffMs = nextUpdateMillis - System.currentTimeMillis()
            (diffMs / 86_400_000L).toInt().coerceAtLeast(0)
        } else {
            null
        }
    }
    val maxInterval = if (isManga) {
        tachiyomi.domain.entries.manga.interactor.MangaFetchInterval.MAX_INTERVAL
    } else {
        tachiyomi.domain.entries.anime.interactor.AnimeFetchInterval.MAX_INTERVAL
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("pref_library_update_smart_update", "Smart update")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (nextUpdateDays != null) {
                    val daysLabel = com.animetail.desktop.i18n.pluralRes("day", nextUpdateDays, nextUpdateDays)
                    val intervalAbs = kotlin.math.abs(interval).coerceAtLeast(1)
                    val intervalLabel = com.animetail.desktop.i18n.pluralRes("day", intervalAbs, intervalAbs)
                    Text(
                        text = if (isManga) {
                            stringRes(
                                "manga_interval_expected_update",
                                "New chapters predicted to be released in around %1\$s, checking around every %2\$s.",
                                daysLabel,
                                intervalLabel,
                            )
                        } else {
                            stringRes(
                                "anime_interval_expected_update",
                                "New episodes predicted to be released in around %1\$s, checking around every %2\$s.",
                                daysLabel,
                                intervalLabel,
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = if (isManga) {
                            stringRes(
                                "manga_interval_expected_update_null",
                                "This manga is either completed, or there is no predicted release date.",
                            )
                        } else {
                            stringRes(
                                "anime_interval_expected_update_null",
                                "This anime is either completed, or there is no predicted release date.",
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringRes("manga_interval_custom_amount", "Custom update frequency:"),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            enabled = selectedInterval > 0,
                            onClick = { selectedInterval = (selectedInterval - 1).coerceAtLeast(0) },
                        ) { Text("−") }
                        Text(
                            text = if (selectedInterval == 0) {
                                stringRes("label_default", "Default")
                            } else {
                                com.animetail.desktop.i18n.pluralRes("day", selectedInterval, selectedInterval)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        OutlinedButton(
                            enabled = selectedInterval < maxInterval,
                            onClick = { selectedInterval = (selectedInterval + 1).coerceAtMost(maxInterval) },
                        ) { Text("+") }
                    }
                    Slider(
                        value = selectedInterval.toFloat(),
                        onValueChange = { selectedInterval = it.toInt().coerceIn(0, maxInterval) },
                        valueRange = 0f..maxInterval.toFloat(),
                        steps = (maxInterval - 1).coerceAtLeast(0),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onValueChanged(selectedInterval)
                    onDismissRequest()
                },
            ) {
                Text(stringRes("action_ok", "OK"))
            }
        },
    )
}

