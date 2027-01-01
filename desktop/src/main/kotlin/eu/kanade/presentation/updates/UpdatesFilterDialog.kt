package eu.kanade.presentation.updates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.extensions.LibraryUpdateProgress
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.CountPill
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverSquare
import com.animetail.desktop.ui.components.ListGroupHeader
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import com.animetail.desktop.ui.theme.active
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class UpdatesSectionMode {
    RECENT,
    UPCOMING,
}

enum class UpdateTriState {
    OFF,
    INCLUDE,
    EXCLUDE,
    ;

    fun next(): UpdateTriState = when (this) {
        OFF -> INCLUDE
        INCLUDE -> EXCLUDE
        EXCLUDE -> OFF
    }
}

fun matchesUpdateTriState(state: UpdateTriState, value: Boolean): Boolean = when (state) {
    UpdateTriState.OFF -> true
    UpdateTriState.INCLUDE -> value
    UpdateTriState.EXCLUDE -> !value
}

data class UpdatesFilterState(
    val downloaded: UpdateTriState = UpdateTriState.OFF,
    val unread: UpdateTriState = UpdateTriState.OFF,
    val started: UpdateTriState = UpdateTriState.OFF,
    val bookmarked: UpdateTriState = UpdateTriState.OFF,
    val excludeScanlators: Boolean = false,
    val includedCategoryIds: Set<Long> = emptySet(),
    val excludedCategoryIds: Set<Long> = emptySet(),
) {
    val isActive: Boolean
        get() = downloaded != UpdateTriState.OFF ||
            unread != UpdateTriState.OFF ||
            started != UpdateTriState.OFF ||
            bookmarked != UpdateTriState.OFF ||
            excludeScanlators ||
            includedCategoryIds.isNotEmpty() ||
            excludedCategoryIds.isNotEmpty()

    fun matchesCategories(entryCategoryIds: List<Long>): Boolean {
        if (includedCategoryIds.isNotEmpty()) {
            val matchesIncluded = includedCategoryIds.any { catId ->
                if (catId == 0L) entryCategoryIds.isEmpty() else catId in entryCategoryIds
            }
            if (!matchesIncluded) return false
        }
        if (excludedCategoryIds.isNotEmpty()) {
            val matchesExcluded = excludedCategoryIds.any { catId ->
                if (catId == 0L) entryCategoryIds.isEmpty() else catId in entryCategoryIds
            }
            if (matchesExcluded) return false
        }
        return true
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdatesFilterDialog(
    activeType: MediaType,
    initial: UpdatesFilterState,
    categories: List<CategoryItem>,
    onApply: (UpdatesFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    var downloaded by remember { mutableStateOf(initial.downloaded) }
    var unread by remember { mutableStateOf(initial.unread) }
    var started by remember { mutableStateOf(initial.started) }
    var bookmarked by remember { mutableStateOf(initial.bookmarked) }
    var excludeScanlators by remember { mutableStateOf(initial.excludeScanlators) }
    var includedCategories by remember { mutableStateOf(initial.includedCategoryIds) }
    var excludedCategories by remember { mutableStateOf(initial.excludedCategoryIds) }

    val cycleCategory: (Long) -> Unit = { catId ->
        when {
            catId in includedCategories -> {
                includedCategories = includedCategories - catId
                excludedCategories = excludedCategories + catId
            }

            catId in excludedCategories -> {
                excludedCategories = excludedCategories - catId
            }

            else -> {
                includedCategories = includedCategories + catId
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_filter", "Filter"), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringRes("action_filter", "Filter")) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringRes("categories", "Categories")) },
                    )
                }
                if (selectedTab == 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UpdateTriStateChip(
                            label = stringRes("label_downloaded", "Downloaded"),
                            state = downloaded,
                            onClick = { downloaded = downloaded.next() },
                        )
                        UpdateTriStateChip(
                            label = if (activeType == MediaType.ANIME) {
                                stringRes("action_filter_unseen", "Unseen")
                            } else {
                                stringRes("action_filter_unread", "Unread")
                            },
                            state = unread,
                            onClick = { unread = unread.next() },
                        )
                        UpdateTriStateChip(
                            label = stringRes("label_started", "Started"),
                            state = started,
                            onClick = { started = started.next() },
                        )
                        UpdateTriStateChip(
                            label = stringRes("action_filter_bookmarked", "Bookmarked"),
                            state = bookmarked,
                            onClick = { bookmarked = bookmarked.next() },
                        )
                    }
                    HorizontalDivider()
                    FilterSwitchRow(
                        label = stringRes("action_filter_excluded_scanlators", "Filter excluded scanlators"),
                        checked = excludeScanlators,
                        onCheckedChange = { excludeScanlators = it },
                    )
                } else {
                    Text(
                        text = stringRes("pref_filter_update_categories_details", "Categories to include or exclude"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val defaultState = when {
                            0L in includedCategories -> UpdateTriState.INCLUDE
                            0L in excludedCategories -> UpdateTriState.EXCLUDE
                            else -> UpdateTriState.OFF
                        }
                        UpdateTriStateChip(
                            label = stringRes("label_default", "Default"),
                            state = defaultState,
                            onClick = { cycleCategory(0L) },
                        )
                        categories.forEach { cat ->
                            val st = when {
                                cat.id in includedCategories -> UpdateTriState.INCLUDE
                                cat.id in excludedCategories -> UpdateTriState.EXCLUDE
                                else -> UpdateTriState.OFF
                            }
                            UpdateTriStateChip(
                                label = cat.name,
                                state = st,
                                onClick = { cycleCategory(cat.id) },
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onReset) { Text(stringRes("action_reset", "Reset")) }
                TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(
                        UpdatesFilterState(
                            downloaded = downloaded,
                            unread = unread,
                            started = started,
                            bookmarked = bookmarked,
                            excludeScanlators = excludeScanlators,
                            includedCategoryIds = includedCategories,
                            excludedCategoryIds = excludedCategories,
                        ),
                    )
                },
            ) {
                Text(stringRes("desktop_apply", "Apply"), fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
fun UpdateTriStateChip(
    label: String,
    state: UpdateTriState,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = state != UpdateTriState.OFF,
        onClick = onClick,
        leadingIcon = when (state) {
            UpdateTriState.INCLUDE -> {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
            }

            UpdateTriState.EXCLUDE -> {
                { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp)) }
            }

            UpdateTriState.OFF -> null
        },
        label = { Text(label, fontSize = 12.sp) },
    )
}

@Composable
fun FilterSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
