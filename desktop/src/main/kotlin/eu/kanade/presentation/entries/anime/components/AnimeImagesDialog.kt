package eu.kanade.presentation.entries.anime.components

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
import com.animetail.desktop.data.updateCustomBackground
import com.animetail.desktop.data.updateCustomCover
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
import eu.kanade.tachiyomi.util.hasCustomAnimeBackground
import eu.kanade.tachiyomi.util.hasCustomAnimeCover
import eu.kanade.tachiyomi.util.hasCustomMangaCover


@Composable
fun CoverBackgroundDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(500.dp).heightIn(max = 720.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringRes("custom_cover", "Custom cover"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 420.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!entry.effectiveCoverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = entry.effectiveCoverUrl,
                            contentDescription = entry.effectiveTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            pickFileAsync(
                                strings.getOrDefault("desktop_select_cover", "Select cover"),
                                listOf("png", "jpg", "jpeg", "webp"),
                            ) { f ->
                                if (f != null) {
                                    appState.sqlDelight.updateCustomCover(entry, f.toURI().toString(), appState.extrasStore)
                                    appState.showMessage(
                                        strings.getOrDefault("desktop_custom_cover_applied", "Custom cover applied"),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(tr("desktop_set_as_cover")) }
                    OutlinedButton(
                        onClick = {
                            pickFileAsync(
                                strings.getOrDefault("desktop_select_background", "Select background"),
                                listOf("png", "jpg", "jpeg", "webp"),
                            ) { f ->
                                if (f != null) {
                                    appState.sqlDelight.updateCustomBackground(entry, f.toURI().toString(), appState.extrasStore)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringRes("custom_background", "Custom background")) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val coverUrl = entry.effectiveCoverUrl
                    if (!coverUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                pickFileAsync(
                                    title = strings.getOrDefault("desktop_save_image", "Save image"),
                                    extensions = listOf("jpg", "png", "webp"),
                                    saveMode = true,
                                    defaultName = "${entry.effectiveTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.jpg",
                                ) { target ->
                                    if (target != null) {
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                runCatching {
                                                    if (coverUrl.startsWith("http")) {
                                                        val req = Request.Builder().url(coverUrl).build()
                                                        appState.networkHelper.client.newCall(req).execute().use { r ->
                                                            target.writeBytes(r.body.bytes())
                                                        }
                                                    } else {
                                                        File(URI(coverUrl)).copyTo(target, overwrite = true)
                                                    }
                                                }
                                            }
                                            appState.showMessage(strings.getOrDefault("cover_saved", "Cover saved"))
                                        }
                                    }
                                }
                            },
                        ) { Text(tr("desktop_save_image")) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val copied = withContext(Dispatchers.IO) {
                                        runCatching {
                                            if (coverUrl.startsWith("http")) {
                                                val req = Request.Builder().url(coverUrl).build()
                                                appState.networkHelper.client.newCall(req).execute().use { r ->
                                                    ClipboardImageHelper.copyImageBytes(r.body.bytes())
                                                }
                                            } else {
                                                ClipboardImageHelper.copyImageFile(File(URI(coverUrl)))
                                            }
                                        }.getOrDefault(false)
                                    }
                                    if (copied) {
                                        appState.showMessage(
                                            strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                        )
                                    }
                                }
                            },
                        ) { Text(tr("desktop_copy_image")) }
                    }
                    val hasCustomMedia = if (entry.mediaType == MediaType.ANIME) {
                        entry.hasCustomAnimeCover() || entry.hasCustomAnimeBackground()
                    } else {
                        entry.hasCustomMangaCover() || entry.hasCustomAnimeBackground()
                    }
                    if (hasCustomMedia) {
                        TextButton(
                            onClick = {
                                appState.sqlDelight.updateCustomCover(entry, null, appState.extrasStore)
                                appState.sqlDelight.updateCustomBackground(entry, null, appState.extrasStore)
                            },
                        ) { Text(stringRes("action_reset", "Reset")) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
                }
            }
        }
    }
}

