package eu.kanade.presentation.entries.anime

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


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailSettingsDialog(
    mediaType: MediaType,
    downloadedOnly: Boolean,
    filterDownloaded: DetailTriState,
    filterUnseen: DetailTriState,
    filterBookmarked: DetailTriState,
    filterFiller: DetailTriState,
    availableScanlators: List<String>,
    selectedScanlator: String?,
    sortMode: DetailSortMode,
    sortAscending: Boolean,
    displayMode: DetailDisplayMode,
    showPreviews: Boolean,
    showSummaries: Boolean,
    onFilterDownloadedChange: (DetailTriState) -> Unit,
    onFilterUnseenChange: (DetailTriState) -> Unit,
    onFilterBookmarkedChange: (DetailTriState) -> Unit,
    onFilterFillerChange: (DetailTriState) -> Unit,
    onScanlatorChange: (String?) -> Unit,
    onResetFilters: () -> Unit,
    onSortSelected: (DetailSortMode) -> Unit,
    onDisplayModeChange: (DetailDisplayMode) -> Unit,
    onShowPreviewsChange: (Boolean) -> Unit,
    onShowSummariesChange: (Boolean) -> Unit,
    onSetAsDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringRes("action_filter", "Filter"),
        stringRes("action_sort", "Sort"),
        stringRes("action_display", "Display"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (mediaType == MediaType.ANIME) {
                    stringRes("episode_settings", "Episode settings")
                } else {
                    stringRes("chapter_settings", "Chapter settings")
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(modifier = Modifier.width(460.dp)) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.height(300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DetailTriStateChip(
                                    label = stringRes("label_downloaded", "Downloaded"),
                                    state = filterDownloaded,
                                    enabled = !downloadedOnly,
                                    onClick = { onFilterDownloadedChange(filterDownloaded.next()) },
                                )
                                DetailTriStateChip(
                                    label = if (mediaType == MediaType.ANIME) {
                                        stringRes("action_filter_unseen", "Unseen")
                                    } else {
                                        stringRes("action_filter_unread", "Unread")
                                    },
                                    state = filterUnseen,
                                    onClick = { onFilterUnseenChange(filterUnseen.next()) },
                                )
                                DetailTriStateChip(
                                    label = stringRes("action_filter_bookmarked", "Bookmarked"),
                                    state = filterBookmarked,
                                    onClick = { onFilterBookmarkedChange(filterBookmarked.next()) },
                                )
                                if (mediaType == MediaType.ANIME) {
                                    DetailTriStateChip(
                                        label = stringRes("action_filter_fillermarked", "Fillermarked"),
                                        state = filterFiller,
                                        onClick = { onFilterFillerChange(filterFiller.next()) },
                                    )
                                }
                            }
                            if (mediaType == MediaType.MANGA && availableScanlators.isNotEmpty()) {
                                HorizontalDivider()
                                Text(
                                    text = stringRes("scanlator", "Scanlator"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    availableScanlators.forEach { sc ->
                                        FilterChip(
                                            selected = selectedScanlator == sc,
                                            onClick = {
                                                onScanlatorChange(if (selectedScanlator == sc) null else sc)
                                            },
                                            label = { Text(sc, fontSize = 11.sp) },
                                        )
                                    }
                                }
                            }
                            TextButton(onClick = onResetFilters) {
                                Text(stringRes("action_reset", "Reset"))
                            }
                        }

                        1 -> {
                            val sortOptions = listOf(
                                DetailSortMode.SOURCE to stringRes("sort_by_source", "By source"),
                                DetailSortMode.NUMBER to if (mediaType == MediaType.ANIME) {
                                    stringRes("sort_by_episode_number", "By episode number")
                                } else {
                                    stringRes("sort_by_number", "By chapter number")
                                },
                                DetailSortMode.UPLOAD_DATE to stringRes("sort_by_upload_date", "By upload date"),
                                DetailSortMode.ALPHABET to stringRes("action_sort_alpha", "Alphabetically"),
                            )
                            sortOptions.forEach { (mode, label) ->
                                val isActive = sortMode == mode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSortSelected(mode) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                        if (isActive) {
                                            Icon(
                                                imageVector = if (sortAscending) {
                                                    Icons.Default.ArrowUpward
                                                } else {
                                                    Icons.Default.ArrowDownward
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isActive) FontWeight.SemiBold else null,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }

                        2 -> {
                            val displayOptions = listOf(
                                DetailDisplayMode.TITLE to stringRes("show_title", "Source title"),
                                DetailDisplayMode.NUMBER to if (mediaType == MediaType.ANIME) {
                                    stringRes("show_episode_number", "Episode number")
                                } else {
                                    stringRes("show_chapter_number", "Chapter number")
                                },
                            )
                            displayOptions.forEach { (mode, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDisplayModeChange(mode) }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = displayMode == mode,
                                        onClick = { onDisplayModeChange(mode) },
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (mediaType == MediaType.ANIME) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onShowPreviewsChange(!showPreviews) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = showPreviews, onCheckedChange = onShowPreviewsChange)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringRes("show_episode_previews", "Episode thumbnails"),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onShowSummariesChange(!showSummaries) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = showSummaries, onCheckedChange = onShowSummariesChange)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringRes("show_episode_summaries", "Episode summaries"),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onSetAsDefault) {
                Text(stringRes("set_chapter_settings_as_default", "Set as default"))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringRes("action_ok", "OK")) }
        },
    )
}


@Composable
fun DetailTriStateChip(
    label: String,
    state: DetailTriState,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val selected = state != DetailTriState.OFF
    val colors = when (state) {
        DetailTriState.EXCLUDE -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
        )

        else -> FilterChipDefaults.filterChipColors()
    }
    FilterChip(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        colors = colors,
        leadingIcon = when (state) {
            DetailTriState.INCLUDE -> {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            DetailTriState.EXCLUDE -> {
                { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            DetailTriState.OFF -> null
        },
        label = { Text(label) },
    )
}
