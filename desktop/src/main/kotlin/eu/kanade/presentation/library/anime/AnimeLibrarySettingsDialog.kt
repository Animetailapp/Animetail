package eu.kanade.presentation.library.anime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CategoryDisplayOverride
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibrarySortMode
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.BadgeBox
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox
import com.animetail.desktop.ui.components.CountPill
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.theme.active
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.components.BulkActionButton
import eu.kanade.presentation.library.components.LibraryGroupHeader
import eu.kanade.presentation.library.components.LibraryOverflowMenu
import eu.kanade.presentation.library.components.NothingDueBanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class TriState {
    OFF,
    INCLUDE,
    EXCLUDE,
    ;

    fun next(): TriState = when (this) {
        OFF -> INCLUDE
        INCLUDE -> EXCLUDE
        EXCLUDE -> OFF
    }
}

data class LibraryFilterState(
    val downloaded: TriState = TriState.OFF,
    val unread: TriState = TriState.OFF,
    val started: TriState = TriState.OFF,
    val bookmarked: TriState = TriState.OFF,
    val completed: TriState = TriState.OFF,
    val intervalCustom: TriState = TriState.OFF,
    val tracked: TriState = TriState.OFF,
    val perTracker: Map<Long, TriState> = emptyMap(),
) {
    val activeCount: Int
        get() = listOf(downloaded, unread, started, bookmarked, completed, intervalCustom, tracked)
            .count { it != TriState.OFF } + perTracker.values.count { it != TriState.OFF }
}

data class LibraryGroup(
    val key: String,
    val label: String,
    val entries: List<MediaEntry>,
)

/** Resolved display/sort settings for the active library category (falling back to global defaults). */

fun matchesTriState(state: TriState, value: Boolean): Boolean = when (state) {
    TriState.OFF -> true
    TriState.INCLUDE -> value
    TriState.EXCLUDE -> !value
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibrarySettingsDialog(
    mediaType: MediaType,
    selectedCategoryId: Long?,
    selectedCategoryName: String?,
    effectiveDisplay: EffectiveCategoryDisplay,
    filters: LibraryFilterState,
    availableTrackers: List<Pair<Long, String>>,
    onFiltersChange: (LibraryFilterState) -> Unit,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var usePerCategory by remember(selectedCategoryId, effectiveDisplay.hasOverride) {
        mutableStateOf(selectedCategoryId != null && effectiveDisplay.hasOverride)
    }
    val updateDisplay: ((AppSettings) -> AppSettings, (CategoryDisplayOverride) -> CategoryDisplayOverride) -> Unit =
        { globalTransform, catTransform ->
            if (usePerCategory && selectedCategoryId != null) {
                onUpdateSettings { s ->
                    val current = s.categorizedDisplaySettings[selectedCategoryId] ?: CategoryDisplayOverride()
                    val updated = s.categorizedDisplaySettings + (selectedCategoryId to catTransform(current))
                    s.copy(categorizedDisplaySettings = updated)
                }
            } else {
                onUpdateSettings(globalTransform)
            }
        }
    val tabs = listOf(
        stringRes("action_filter", "Filter"),
        stringRes("action_sort", "Sort"),
        stringRes("action_display", "Display"),
        stringRes("group", "Group"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("label_library", "Library"), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.width(500.dp)) {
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
                    modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TriStateFilterChip(
                                    label = stringRes("label_downloaded", "Downloaded"),
                                    state = if (settings.downloadedOnly) TriState.INCLUDE else filters.downloaded,
                                    enabled = !settings.downloadedOnly,
                                ) {
                                    onFiltersChange(filters.copy(downloaded = filters.downloaded.next()))
                                }
                                TriStateFilterChip(
                                    label = if (mediaType == MediaType.ANIME) {
                                        stringRes("action_filter_unseen", "Unseen")
                                    } else {
                                        stringRes("action_filter_unread", "Unread")
                                    },
                                    state = filters.unread,
                                ) {
                                    onFiltersChange(filters.copy(unread = filters.unread.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("label_started", "Started"),
                                    state = filters.started,
                                ) {
                                    onFiltersChange(filters.copy(started = filters.started.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_bookmarked", "Bookmarked"),
                                    state = filters.bookmarked,
                                ) {
                                    onFiltersChange(filters.copy(bookmarked = filters.bookmarked.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("completed", "Completed"),
                                    state = filters.completed,
                                ) {
                                    onFiltersChange(filters.copy(completed = filters.completed.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_interval_custom", "Customized update frequency"),
                                    state = filters.intervalCustom,
                                ) {
                                    onFiltersChange(filters.copy(intervalCustom = filters.intervalCustom.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_tracked", "Tracked"),
                                    state = filters.tracked,
                                ) {
                                    onFiltersChange(filters.copy(tracked = filters.tracked.next()))
                                }
                            }
                            if (availableTrackers.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = stringRes("action_filter_tracked", "Tracked"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    availableTrackers.forEach { (trackerId, name) ->
                                        val st = filters.perTracker[trackerId] ?: TriState.OFF
                                        TriStateFilterChip(label = name, state = st) {
                                            val next = st.next()
                                            val updated = filters.perTracker.toMutableMap()
                                            if (next == TriState.OFF) {
                                                updated.remove(trackerId)
                                            } else {
                                                updated[trackerId] = next
                                            }
                                            onFiltersChange(filters.copy(perTracker = updated))
                                        }
                                    }
                                }
                            }
                            if (filters.activeCount > 0) {
                                TextButton(onClick = { onFiltersChange(LibraryFilterState()) }) {
                                    Text(stringRes("action_reset", "Reset"))
                                }
                            }
                        }

                        1 -> {
                            if (selectedCategoryId != null && !selectedCategoryName.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    DialogCheckboxRow(
                                        label = "${stringRes(
                                            "categorized_display_settings",
                                            "Per-category settings",
                                        )} ($selectedCategoryName)",
                                        checked = usePerCategory,
                                    ) { enabled ->
                                        usePerCategory = enabled
                                        if (!enabled) {
                                            onUpdateSettings { s ->
                                                s.copy(
                                                    categorizedDisplaySettings =
                                                    s.categorizedDisplaySettings - selectedCategoryId,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = effectiveDisplay.sortAsc,
                                    onClick = {
                                        updateDisplay(
                                            { it.copy(librarySortAsc = true) },
                                            { it.copy(sortAsc = true) },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(stringRes("desktop_sort_asc", "A → Z")) },
                                )
                                FilterChip(
                                    selected = !effectiveDisplay.sortAsc,
                                    onClick = {
                                        updateDisplay(
                                            { it.copy(librarySortAsc = false) },
                                            { it.copy(sortAsc = false) },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(stringRes("desktop_sort_desc", "Z → A")) },
                                )
                            }
                            LibrarySortMode.entries.forEach { mode ->
                                val sortLabel = when {
                                    mode == LibrarySortMode.FETCH_DATE && mediaType == MediaType.MANGA ->
                                        stringRes("action_sort_chapter_fetch_date", mode.displayName)

                                    mode == LibrarySortMode.LAST_READ && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_last_seen", mode.displayName)

                                    mode == LibrarySortMode.LAST_UPDATE && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_last_anime_update", mode.displayName)

                                    mode == LibrarySortMode.UNREAD_COUNT && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_unseen_count", mode.displayName)

                                    mode == LibrarySortMode.TOTAL_COUNT && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_total_episodes", mode.displayName)

                                    mode == LibrarySortMode.LATEST_CHAPTER && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_latest_episode", mode.displayName)

                                    else -> mode.localizedLabel()
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            updateDisplay(
                                                { it.copy(librarySortMode = mode) },
                                                { it.copy(sortMode = mode) },
                                            )
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = effectiveDisplay.sortMode == mode,
                                        onClick = {
                                            updateDisplay(
                                                { it.copy(librarySortMode = mode) },
                                                { it.copy(sortMode = mode) },
                                            )
                                        },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(sortLabel, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        2 -> {
                            if (selectedCategoryId != null && !selectedCategoryName.isNullOrBlank()) {
                                DialogCheckboxRow(
                                    label = "${stringRes(
                                        "categorized_display_settings",
                                        "Per-category settings",
                                    )} ($selectedCategoryName)",
                                    checked = usePerCategory,
                                ) { enabled ->
                                    usePerCategory = enabled
                                    if (!enabled) {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                categorizedDisplaySettings =
                                                s.categorizedDisplaySettings - selectedCategoryId,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = stringRes("action_display_mode", "Display mode"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LibraryDisplayMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = effectiveDisplay.displayMode == mode,
                                        onClick = {
                                            updateDisplay(
                                                { it.copy(libraryDisplayMode = mode) },
                                                { it.copy(displayMode = mode) },
                                            )
                                        },
                                        label = { Text(mode.localizedLabel()) },
                                    )
                                }
                            }
                            val colsVal = if (effectiveDisplay.columns == 0) {
                                stringRes("label_auto", "Auto")
                            } else {
                                effectiveDisplay.columns.toString()
                            }
                            Text(
                                "${stringRes("pref_library_columns", "Items per row")}: $colsVal",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Slider(
                                value = effectiveDisplay.columns.toFloat(),
                                onValueChange = { v ->
                                    val c = v.roundToInt().coerceIn(0, 10)
                                    updateDisplay(
                                        { it.copy(libraryColumns = c) },
                                        { it.copy(columns = c) },
                                    )
                                },
                                valueRange = 0f..10f,
                                steps = 9,
                            )
                            DialogCheckboxRow(
                                stringRes("action_display_download_badge", "Downloaded badge"),
                                settings.showDownloadedBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showDownloadedBadge = v) }
                            }
                            DialogCheckboxRow(
                                if (mediaType == MediaType.ANIME) {
                                    stringRes("action_display_unseen_badge", "Unseen badge")
                                } else {
                                    stringRes("action_display_unread_badge", "Unread badge")
                                },
                                settings.showUnreadBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showUnreadBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_local_badge", "Local source"),
                                settings.showLocalBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showLocalBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_language_badge", "Language"),
                                settings.showLangBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showLangBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_continue_reading_button", "Continue button"),
                                settings.showContinueButton,
                            ) { v ->
                                onUpdateSettings { it.copy(showContinueButton = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_tabs", "Show category tabs"),
                                settings.showCategoryTabs,
                            ) { v ->
                                onUpdateSettings { it.copy(showCategoryTabs = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_number_of_items", "Show number of items"),
                                settings.showCategoryCounts,
                            ) { v ->
                                onUpdateSettings { it.copy(showCategoryCounts = v) }
                            }
                        }

                        3 -> {
                            LibraryGroupMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onUpdateSettings { it.copy(libraryGroupMode = mode) } }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = settings.libraryGroupMode == mode,
                                        onClick = { onUpdateSettings { it.copy(libraryGroupMode = mode) } },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(mode.localizedLabel(), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringRes("action_ok", "OK")) }
        },
    )
}

@Composable
fun TriStateFilterChip(
    label: String,
    state: TriState,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val selected = state != TriState.OFF
    val colors = when (state) {
        TriState.EXCLUDE -> FilterChipDefaults.filterChipColors(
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
            TriState.INCLUDE -> {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            TriState.EXCLUDE -> {
                { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            TriState.OFF -> null
        },
        label = { Text(label) },
    )
}

@Composable
fun DialogCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun BulkCategoryDialog(
    categories: List<CategoryItem>,
    initialIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by remember { mutableStateOf(initialIds) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_edit_categories", "Edit categories")) },
        text = {
            if (categories.isEmpty()) {
                Text(stringRes("no_results_found", "No categories"))
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    categories.forEach { cat ->
                        val checked = cat.id in chosen
                        DialogCheckboxRow(label = cat.name, checked = checked) { v ->
                            chosen = if (v) chosen + cat.id else chosen - cat.id
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(chosen) }) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

fun sortEntries(
    entries: List<MediaEntry>,
    sortMode: LibrarySortMode,
    asc: Boolean,
    tracksByEntry: Map<Long, List<TrackItem>>,
    latestFetchDates: Map<Long, Long>,
    airingTimes: Map<Long, Long>,
    randomSeed: Long,
): List<MediaEntry> {
    if (sortMode == LibrarySortMode.RANDOM) {
        return entries.shuffled(Random(randomSeed))
    }
    if (sortMode == LibrarySortMode.AIRING_TIME) {
        val now = System.currentTimeMillis()
        val withAiring = entries.filter { (airingTimes[it.id] ?: 0L) > now }
        val withoutAiring = entries.filterNot { (airingTimes[it.id] ?: 0L) > now }
        val sortedWith = withAiring.sortedBy { airingTimes[it.id] ?: Long.MAX_VALUE }
        val sortedWithout = withoutAiring.sortedBy { it.effectiveTitle.lowercase(Locale.ROOT) }
        return if (asc) sortedWith + sortedWithout else sortedWith.reversed() + sortedWithout
    }
    val comparator: Comparator<MediaEntry> = when (sortMode) {
        LibrarySortMode.ALPHABETICAL -> compareBy { it.effectiveTitle.lowercase(Locale.ROOT) }

        LibrarySortMode.LAST_UPDATE -> compareBy { it.lastUpdatedAt }

        LibrarySortMode.DATE_ADDED -> compareBy { it.dateAdded }

        LibrarySortMode.UNREAD_COUNT -> compareBy { it.unreadOrUnseenCount }

        LibrarySortMode.TOTAL_COUNT -> compareBy { it.totalCount }

        LibrarySortMode.LAST_READ -> compareBy { it.lastReadAt }

        LibrarySortMode.LATEST_CHAPTER -> compareBy { it.latestItemDate }

        LibrarySortMode.FETCH_DATE -> compareBy { latestFetchDates[it.id] ?: 0L }

        LibrarySortMode.TRACKER_SCORE -> compareBy { entry ->
            tracksByEntry[entry.id].orEmpty().map { it.score }.filter { it > 0.0 }.average().let {
                if (it.isNaN()) 0.0 else it
            }
        }

        LibrarySortMode.AIRING_TIME, LibrarySortMode.RANDOM -> compareBy { it.id }
    }
    return entries.sortedWith(if (asc) comparator else comparator.reversed())
}

fun libraryLocalizedStatus(status: Int, strings: DesktopStrings): String =
    strings.getOrDefault(MediaStatus.labelKey(status), MediaStatus.englishLabel(status))

fun buildGroups(
    entries: List<MediaEntry>,
    groupMode: LibraryGroupMode,
    categories: List<CategoryItem>,
    tracksByEntry: Map<Long, List<TrackItem>>,
    appState: DesktopAppState,
    strings: DesktopStrings,
): List<LibraryGroup> = when (groupMode) {
    LibraryGroupMode.DEFAULT, LibraryGroupMode.UNGROUPED -> {
        listOf(LibraryGroup(key = "all", label = strings.getOrDefault("all", "All"), entries = entries))
    }

    LibraryGroupMode.SOURCE -> {
        entries.groupBy { appState.resolveEntrySourceName(it) }
            .entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "src_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.TAG -> {
        val catMap = categories.associateBy { it.id }
        val untaggedLabel = strings.getOrDefault("unknown", "Unknown")
        val bucket = linkedMapOf<String, MutableList<MediaEntry>>()
        entries.forEach { entry ->
            val tags = entry.effectiveGenres.ifEmpty {
                entry.categoryIds.mapNotNull { catMap[it]?.name }
            }.ifEmpty { listOf(untaggedLabel) }
            tags.forEach { tag ->
                bucket.getOrPut(tag) { mutableListOf() }.add(entry)
            }
        }
        bucket.entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "tag_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.STATUS -> {
        entries.groupBy { libraryLocalizedStatus(it.status, strings) }
            .entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "st_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.TRACKER -> {
        val untrackedLabel = strings.getOrDefault("unknown", "Untracked")
        val bucket = linkedMapOf<String, MutableList<MediaEntry>>()
        entries.forEach { entry ->
            val trackers = tracksByEntry[entry.id].orEmpty()
            if (trackers.isEmpty()) {
                bucket.getOrPut(untrackedLabel) { mutableListOf() }.add(entry)
            } else {
                trackers.forEach { tr ->
                    val name = appState.trackerManager.trackerById(tr.trackerId)?.name ?: "Tracker #${tr.trackerId}"
                    bucket.getOrPut(name) { mutableListOf() }.add(entry)
                }
            }
        }
        bucket.entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "tr_${it.key}", label = it.key, entries = it.value) }
    }
}
