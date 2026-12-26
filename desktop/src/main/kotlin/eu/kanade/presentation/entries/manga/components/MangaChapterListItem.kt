package eu.kanade.presentation.entries.manga.components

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
fun ChapterRow(
    chapter: ChapterItem,
    settings: AppSettings,
    displayMode: DetailDisplayMode,
    selectMode: Boolean,
    selected: Boolean,
    isDownloaded: Boolean,
    fileSizeBytes: Long = 0L,
    task: DownloadTask?,
    onRead: () -> Unit,
    onLongClick: () -> Unit,
    onToggleRead: () -> Unit,
    onMarkPreviousRead: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadAction: () -> Unit,
    onChangeDate: () -> Unit,
) {
    val strings = LocalStrings.current
    val effectiveDate = if (chapter.dateUploadOverride > 0L) chapter.dateUploadOverride else chapter.dateUpload
    val dateLabel = if (effectiveDate > 0L) formatRelativeDate(effectiveDate, settings) else ""
    val textAlpha = if (chapter.read) DISABLED_ALPHA else 1f
    val subtitleAlpha = if (chapter.read) DISABLED_ALPHA else SECONDARY_ALPHA
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val displayTitle = remember(chapter, displayMode, strings) {
        if (displayMode == DetailDisplayMode.NUMBER && chapter.chapterNumber >= 0.0) {
            strings.getOrDefault(
                "display_mode_chapter",
                "Chapter %s",
                formatItemNumber(chapter.chapterNumber),
            )
        } else {
            chapter.name
        }
    }

    val rowBg = when {
        selected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
        isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .hoverable(interaction)
            .pointerInput(chapter.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onRead,
                onLongClick = onLongClick,
            )
            .padding(start = 16.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectMode) {
            Checkbox(checked = selected, onCheckedChange = { onRead() })
            Spacer(Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!chapter.read) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = subtitleAlpha),
                    )
                }
                if (chapter.lastPageRead > 0 && !chapter.read) {
                    if (dateLabel.isNotBlank()) {
                        DotSeparatorText(color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA))
                    }
                    Text(
                        text = stringRes("chapter_progress", "Page: %1\$d", (chapter.lastPageRead + 1).toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
                    )
                }
                if (!chapter.scanlator.isNullOrBlank()) {
                    if (dateLabel.isNotBlank() || (chapter.lastPageRead > 0 && !chapter.read)) {
                        DotSeparatorText(color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA))
                    }
                    Text(
                        text = chapter.scanlator.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = subtitleAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (chapter.bookmark) {
            Icon(
                Icons.Default.Bookmark,
                contentDescription = stringRes("action_filter_bookmarked", "Bookmarked"),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = SECONDARY_ALPHA),
                modifier = Modifier.padding(horizontal = 4.dp).size(18.dp),
            )
        }
        if (fileSizeBytes > 0L) {
            val sizeLabel = remember(fileSizeBytes) {
                val mb = fileSizeBytes / (1024.0 * 1024.0)
                if (mb >= 1024.0) String.format(Locale.US, "%.1f GB", mb / 1024.0) else String.format(Locale.US, "%.1f MB", mb)
            }
            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
        if (isHovered && !selectMode) {
            listOf(settings.chapterSwipeStart, settings.chapterSwipeEnd)
                .filter { it != SwipeAction.DISABLED }
                .distinct()
                .forEach { swipe ->
                    val (icon, action) = when (swipe) {
                        SwipeAction.TOGGLE_SEEN -> {
                            (if (chapter.read) Icons.Default.RemoveDone else Icons.Default.CheckCircle) to onToggleRead
                        }
                        SwipeAction.TOGGLE_BOOKMARK -> {
                            (if (chapter.bookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder) to onToggleBookmark
                        }
                        SwipeAction.DOWNLOAD -> Icons.Default.Download to onDownloadAction
                        SwipeAction.DELETE -> Icons.Default.Delete to onDownloadAction
                        SwipeAction.FILLER -> Icons.Default.Bookmark to onToggleBookmark
                        SwipeAction.CAST -> Icons.Default.Check to onToggleRead
                        SwipeAction.DISABLED -> Icons.Default.Check to {}
                    }
                    IconButton(onClick = action, modifier = Modifier.size(30.dp)) {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
        }
        DownloadStatusIcon(isDownloaded, task, onDownloadAction)
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(36.dp).alpha(if (isHovered || menuExpanded) 1f else 0.55f),
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringRes("action_menu", "Menu"),
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (chapter.read) {
                                stringRes("action_mark_as_unread", "Mark as unread")
                            } else {
                                stringRes("action_mark_as_read", "Mark as read")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (chapter.read) Icons.Default.RemoveDone else Icons.Default.CheckCircle,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleRead()
                    },
                )
                DropdownMenuItem(
                    text = { Text(tr("desktop_mark_previous_read")) },
                    leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onMarkPreviousRead()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (chapter.bookmark) {
                                stringRes("action_remove_bookmark", "Unbookmark chapter")
                            } else {
                                stringRes("action_bookmark", "Bookmark chapter")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (chapter.bookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleBookmark()
                    },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isDownloaded) {
                                stringRes("action_delete", "Delete")
                            } else {
                                stringRes("action_download", "Download")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isDownloaded) Icons.Default.Delete else Icons.Default.Download,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDownloadAction()
                    },
                )
                DropdownMenuItem(
                    text = { Text(tr("desktop_change_date")) },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onChangeDate()
                    },
                )
            }
        }
    }
}

