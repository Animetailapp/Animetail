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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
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
import com.animetail.desktop.data.findLibraryDuplicateEntries
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEntryAiringTime
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.setFavoriteByEntry
import com.animetail.desktop.data.updateEntryAiringTime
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
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import eu.kanade.presentation.components.EntryDownloadAction
import eu.kanade.presentation.components.EntryDownloadDropdownMenu
import eu.kanade.presentation.entries.EntryScreenConstants
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.entries.anime.EpisodeOptionsDialogScreen
import eu.kanade.presentation.entries.anime.SeasonSettingsDialog
import eu.kanade.presentation.entries.anime.components.AnimeCover
import eu.kanade.presentation.entries.anime.components.AnimeInfoHeader
import eu.kanade.presentation.entries.anime.components.AnimeNotesSection
import eu.kanade.presentation.entries.anime.components.AnimeSeasonListItem
import eu.kanade.presentation.entries.anime.components.CastRow
import eu.kanade.presentation.entries.anime.components.CoverBackgroundDialog
import eu.kanade.presentation.entries.anime.components.EpisodeRow
import eu.kanade.presentation.entries.anime.components.RelatedAnimeRows
import eu.kanade.presentation.entries.anime.components.RelatedAnimesRow
import eu.kanade.presentation.entries.components.CustomDownloadAmountDialog
import eu.kanade.presentation.entries.components.DateOverrideDialog
import eu.kanade.presentation.entries.components.DetailActionButton
import eu.kanade.presentation.entries.components.EntryBottomActionMenu
import eu.kanade.presentation.entries.components.EntryDotSeparator
import eu.kanade.presentation.entries.components.EntryToolbar
import eu.kanade.presentation.entries.components.MissingItemGapRow
import eu.kanade.presentation.entries.components.SetIntervalDialog
import eu.kanade.presentation.entries.manga.ChapterSettingsDialog
import eu.kanade.presentation.entries.manga.DuplicateMangaDialog
import eu.kanade.presentation.entries.manga.MangaNotesDialog
import eu.kanade.presentation.entries.manga.components.ChapterRow
import eu.kanade.presentation.entries.manga.components.MangaCoverDialog
import eu.kanade.presentation.entries.manga.components.MangaInfoHeader
import eu.kanade.presentation.entries.manga.components.MangaNotesSection
import eu.kanade.presentation.entries.manga.components.MarkdownRender
import eu.kanade.presentation.entries.manga.components.RelatedMangasRow
import eu.kanade.presentation.entries.manga.components.ScanlatorFilterDialog
import eu.kanade.presentation.entries.manga.components.stripEmbeddedDescriptionImages
import eu.kanade.presentation.theme.CoverBasedTheme
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeSourcePreferencesScreen
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.HosterPriorityEditorDialog
import eu.kanade.tachiyomi.ui.entries.anime.EditInfoDialog
import eu.kanade.tachiyomi.ui.entries.anime.RelatedAnimesScreen
import eu.kanade.tachiyomi.ui.entries.anime.track.MultiTrackerDialog
import eu.kanade.tachiyomi.util.chapter.filterDownloadedChapters
import eu.kanade.tachiyomi.util.chapter.getNextUnread
import eu.kanade.tachiyomi.util.episode.filterDownloadedEpisodes
import eu.kanade.tachiyomi.util.episode.getNextUnseen
import eu.kanade.tachiyomi.util.episode.getUnseenInWatchOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Brush
import mihon.icons.materialsymbols.rounded.CalendarMonth
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.rounded.Share
import mihon.icons.materialsymbols.rounded.Warning
import mihon.icons.materialsymbols.roundedfilled.Favorite
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import tachiyomi.presentation.core.components.TwoPanelBox
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.util.shouldExpandFAB
import uy.kohesive.injekt.api.get
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

enum class DetailSortMode {
    SOURCE,
    NUMBER,
    UPLOAD_DATE,
    ALPHABET,
}

enum class DetailDisplayMode {
    TITLE,
    NUMBER,
}

enum class DetailTriState {
    OFF,
    INCLUDE,
    EXCLUDE,
    ;

    fun next(): DetailTriState = when (this) {
        OFF -> INCLUDE
        INCLUDE -> EXCLUDE
        EXCLUDE -> OFF
    }
}

fun matchesDetailTriState(state: DetailTriState, value: Boolean): Boolean = when (state) {
    DetailTriState.OFF -> true
    DetailTriState.INCLUDE -> value
    DetailTriState.EXCLUDE -> !value
}

sealed interface DetailEpisodeListItem {
    val key: String

    data class EpisodeEntry(val episode: EpisodeItem) : DetailEpisodeListItem {
        override val key: String = "ep_${episode.id}"
    }

    data class MissingGap(override val key: String, val count: Int) : DetailEpisodeListItem
}

sealed interface DetailChapterListItem {
    val key: String

    data class ChapterEntry(val chapter: ChapterItem) : DetailChapterListItem {
        override val key: String = "ch_${chapter.id}"
    }

    data class MissingGap(override val key: String, val count: Int) : DetailChapterListItem
}

fun calculateItemGap(firstNumber: Double, secondNumber: Double): Int {
    if (firstNumber < 0.0 || secondNumber < 0.0) return 0
    val higher = maxOf(firstNumber, secondNumber)
    val lower = minOf(firstNumber, secondNumber)
    return (floor(higher).toInt() - floor(lower).toInt() - 1).coerceAtLeast(0)
}

fun parseDetailPrefs(
    entryId: Long,
    settings: AppSettings,
): Triple<DetailSortMode, Boolean, DetailDisplayMode> {
    val raw = settings.perEntryDetailPrefs[entryId]
    if (!raw.isNullOrBlank()) {
        val parts = raw.split("|")
        val mode = runCatching { DetailSortMode.valueOf(parts.getOrNull(0).orEmpty()) }
            .getOrElse { parseDefaultSortMode(settings.detailSortMode) }
        val asc = parts.getOrNull(1)?.toBooleanStrictOrNull() ?: settings.detailSortAsc
        val display = runCatching { DetailDisplayMode.valueOf(parts.getOrNull(2).orEmpty()) }
            .getOrElse { parseDefaultDisplayMode(settings.detailDisplayMode) }
        return Triple(mode, asc, display)
    }
    return Triple(
        parseDefaultSortMode(settings.detailSortMode),
        settings.detailSortAsc,
        parseDefaultDisplayMode(settings.detailDisplayMode),
    )
}

fun parseDefaultSortMode(name: String): DetailSortMode =
    runCatching { DetailSortMode.valueOf(name) }.getOrDefault(DetailSortMode.SOURCE)

fun parseDefaultDisplayMode(name: String): DetailDisplayMode =
    runCatching { DetailDisplayMode.valueOf(name) }.getOrDefault(DetailDisplayMode.TITLE)

fun detailLocalizedStatus(status: Int, strings: DesktopStrings): String = when (status) {
    MediaStatus.ONGOING -> strings.getOrDefault("ongoing", "Ongoing")
    MediaStatus.COMPLETED -> strings.getOrDefault("completed", "Completed")
    MediaStatus.LICENSED -> strings.getOrDefault("licensed", "Licensed")
    MediaStatus.PUBLISHING_FINISHED -> strings.getOrDefault("publishing_finished", "Publishing finished")
    MediaStatus.CANCELLED -> strings.getOrDefault("cancelled", "Cancelled")
    MediaStatus.ON_HIATUS -> strings.getOrDefault("on_hiatus", "On hiatus")
    MediaStatus.UPCOMING -> strings.getOrDefault("label_upcoming", "Upcoming")
    else -> strings.getOrDefault("unknown", "Unknown")
}

fun copyToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(appState: DesktopAppState, initialEntry: MediaEntry) {
    val strings = LocalStrings.current
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val downloadQueue by appState.downloadManager.queue.collectAsState()
    val scope = rememberCoroutineScope()
    val systemIsDark = isSystemInDarkTheme()
    val isDark = settings.themeMode.isDark(systemIsDark)

    val entry = remember(dbVersion, initialEntry.id, initialEntry.mediaType) {
        appState.sqlDelight.getEntryById(initialEntry.id, initialEntry.mediaType, appState.extrasStore) ?: initialEntry
    }
    val episodes = remember(dbVersion, entry.id) {
        if (entry.mediaType == MediaType.ANIME) appState.sqlDelight.getEpisodeItems(entry.id) else emptyList()
    }
    val chapters = remember(dbVersion, entry.id) {
        if (entry.mediaType == MediaType.MANGA) appState.sqlDelight.getChapterItems(entry.id) else emptyList()
    }
    val seasons = remember(dbVersion, entry.id) {
        if (entry.mediaType ==
            MediaType.ANIME
        ) {
            appState.sqlDelight.getSeasons(entry.id, appState.extrasStore)
        } else {
            emptyList()
        }
    }
    val tracks = remember(dbVersion, entry.id) {
        appState.sqlDelight.getTracksByEntryId(entry.mediaType, entry.id)
    }

    val downloadsByItemId = remember(downloadQueue, entry.id, entry.mediaType) {
        downloadQueue.filter { it.entryId == entry.id && it.mediaType == entry.mediaType }
            .associateBy { it.itemId }
    }

    val initialPrefs = remember(entry.id) { parseDetailPrefs(entry.id, settings) }
    var isRefreshing by remember { mutableStateOf(false) }
    var sortMode by remember(entry.id) { mutableStateOf(initialPrefs.first) }
    var sortAscending by remember(entry.id) { mutableStateOf(initialPrefs.second) }
    var displayMode by remember(entry.id) { mutableStateOf(initialPrefs.third) }
    var showEpisodePreviews by remember(entry.id) { mutableStateOf(false) }
    var showEpisodeSummaries by remember(entry.id) { mutableStateOf(false) }

    fun persistEntryDetailPrefs(
        nextSort: DetailSortMode = sortMode,
        nextAsc: Boolean = sortAscending,
        nextDisplay: DetailDisplayMode = displayMode,
    ) {
        val encoded = "${nextSort.name}|$nextAsc|${nextDisplay.name}"
        appState.settingsStore.update { cur ->
            cur.copy(perEntryDetailPrefs = cur.perEntryDetailPrefs + (entry.id to encoded))
        }
    }
    var filterQuery by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showScanlatorDialog by remember { mutableStateOf(false) }
    var filterDownloaded by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterUnseen by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterBookmarked by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterFiller by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterScanlator by remember(entry.id) { mutableStateOf<String?>(null) }

    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }
    val (fetchInterval, nextUpdateMillis) = remember(dbVersion, entry.id, entry.mediaType) {
        appState.sqlDelight.getEntryFetchInterval(entry)
    }
    var showTrackerDialog by remember { mutableStateOf(false) }
    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showSourcePrefsDialog by remember { mutableStateOf(false) }
    val animeSourceInstance = remember(entry.sourceId, entry.mediaType) {
        if (entry.mediaType == MediaType.ANIME) appState.extensionManager.getAnimeSource(entry.sourceId) else null
    }
    val mangaSourceInstance = remember(entry.sourceId, entry.mediaType) {
        if (entry.mediaType == MediaType.MANGA) appState.extensionManager.getMangaSource(entry.sourceId) else null
    }
    val isSourceConfigurable = if (entry.mediaType == MediaType.MANGA) {
        mangaSourceInstance is eu.kanade.tachiyomi.source.ConfigurableSource
    } else {
        animeSourceInstance is eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource
    }
    var showPlayerPrefsDialog by remember { mutableStateOf(false) }
    var showHosterPriorityDialog by remember { mutableStateOf(false) }
    var showAutoDownloadDialog by remember { mutableStateOf(false) }
    var showSeasonSettingsDialog by remember { mutableStateOf(false) }
    var seasonSortAsc by remember(entry.id) { mutableStateOf(true) }
    var seasonSortByTitle by remember(entry.id) { mutableStateOf(false) }
    var seasonUnseenOnly by remember(entry.id) { mutableStateOf(false) }
    var duplicateMatches by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var episodeOptionsTarget by remember { mutableStateOf<EpisodeItem?>(null) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showDateOverrideDialog by remember { mutableStateOf(false) }
    var singleDateOverrideItemId by remember { mutableStateOf<Long?>(null) }
    var showCustomDownloadDialog by remember { mutableStateOf(false) }
    var showDownloadMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }
    var showRelatedDialog by remember(entry.id) { mutableStateOf(false) }
    var showRecommendsDialog by remember(entry.id) { mutableStateOf(false) }
    var relatedExpanded by remember(entry.id, settings.expandRelatedAnimes) {
        mutableStateOf(settings.expandRelatedAnimes || !settings.putRelatedAnimesInOverflow)
    }
    var descriptionExpanded by remember(entry.id) { mutableStateOf(false) }

    val effectiveDownloadFilter = if (settings.downloadedOnly) DetailTriState.INCLUDE else filterDownloaded
    val hasActiveFilters = effectiveDownloadFilter != DetailTriState.OFF ||
        filterUnseen != DetailTriState.OFF ||
        filterBookmarked != DetailTriState.OFF ||
        filterFiller != DetailTriState.OFF ||
        filterScanlator != null

    var castList by remember(entry.id) { mutableStateOf<List<CastMember>>(emptyList()) }
    var relatedList by remember(entry.id) { mutableStateOf<List<RelatedMediaItem>>(emptyList()) }
    var recommendationsList by remember(entry.id) { mutableStateOf<List<RelatedMediaItem>>(emptyList()) }
    val airingInfo = remember(dbVersion, entry.id) {
        if (entry.mediaType == MediaType.ANIME) {
            appState.sqlDelight.getEntryAiringTime(entry, appState.extrasStore)
        } else {
            null
        }
    }

    val availableScanlators = remember(chapters) {
        chapters.mapNotNull { it.scanlator?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct().sorted()
    }

    fun refreshFromSource() {
        if (isRefreshing) return
        scope.launch {
            isRefreshing = true
            runCatching {
                val updated = appState.extensionManager.refreshEntryDetails(entry)
                val persistedId = appState.sqlDelight.upsertEntry(updated)
                val resolvedId = if (persistedId > 0L) persistedId else updated.id
                if (entry.mediaType == MediaType.ANIME) {
                    val eps = appState.extensionManager.fetchEpisodes(updated)
                    if (eps.isNotEmpty()) appState.sqlDelight.upsertEpisodesByAnimeId(resolvedId, eps)
                } else {
                    val chs = appState.extensionManager.fetchChapters(updated)
                    if (chs.isNotEmpty()) appState.sqlDelight.upsertChaptersByMangaId(resolvedId, chs)
                }
            }.onFailure { err ->
                runCatching {
                    com.animetail.desktop.core.CrashLogger.log(
                        appState.paths,
                        "DetailRefresh",
                        err,
                    )
                }
                logcat.LogcatBridge.emit(
                    logcat.LogPriority.ERROR,
                    "DetailRefresh",
                    "${entry.title} (source=${entry.sourceId}): ${err.message.orEmpty()}",
                )
                appState.showMessage(
                    strings.getOrDefault("desktop_refresh_error", "Failed to refresh: %s", err.message.orEmpty()),
                )
            }
            isRefreshing = false
        }
    }

    LaunchedEffect(entry.id) {
        refreshFromSource()
    }

    LaunchedEffect(entry.id, settings.showCastRow, settings.tmdbApiKey) {
        if (!settings.showCastRow) {
            castList = emptyList()
            return@LaunchedEffect
        }
        val fromSource = runCatching { appState.extensionManager.fetchSourceCast(entry) }.getOrDefault(emptyList())
        val fromTmdb = if (settings.tmdbApiKey.isNotBlank()) {
            val matches = appState.tmdbService.searchMulti(entry.effectiveTitle)
            val best = matches.firstOrNull()
            if (best != null) {
                appState.tmdbService.fetchCredits(best.mediaType == "movie", best.id)
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }
        castList =
            (fromSource + fromTmdb).distinctBy {
                "${it.name.lowercase(Locale.ROOT)}_${it.character.lowercase(Locale.ROOT)}"
            }
    }

    LaunchedEffect(entry.id, entry.effectiveTitle, settings.sourceRelatedAnimes, settings.sourceRelations) {
        if (settings.sourceRelatedAnimes || settings.sourceRelations) {
            val fromSource = runCatching {
                appState.extensionManager.fetchSourceRelated(entry)
            }.getOrDefault(emptyList())
            val fromAniList = appState.aniListService.fetchRelations(entry.effectiveTitle, entry.mediaType)
            relatedList = (fromSource + fromAniList).distinctBy { it.title.lowercase(Locale.ROOT) }
        } else {
            relatedList = emptyList()
        }
    }

    LaunchedEffect(entry.id, entry.effectiveTitle, entry.mediaType, settings.sourceRecommendations) {
        if (!settings.sourceRecommendations) {
            recommendationsList = emptyList()
            return@LaunchedEffect
        }
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val typeStr = if (entry.mediaType == MediaType.ANIME) "ANIME" else "MANGA"
                val gql = """
                    query (${'$'}search: String, ${'$'}type: MediaType) {
                      Media(search: ${'$'}search, type: ${'$'}type) {
                        recommendations(page: 1, perPage: 16, sort: RATING_DESC) {
                          nodes {
                            mediaRecommendation {
                              id
                              type
                              title { userPreferred romaji english }
                              coverImage { large }
                            }
                          }
                        }
                      }
                    }
                """.trimIndent()
                val payload = JSONObject()
                    .put("query", gql)
                    .put(
                        "variables",
                        JSONObject().put("search", entry.effectiveTitle).put("type", typeStr),
                    )
                    .toString()
                val req = Request.Builder()
                    .url("https://graphql.anilist.co")
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                appState.networkHelper.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val nodes = JSONObject(resp.body.string())
                        .optJSONObject("data")
                        ?.optJSONObject("Media")
                        ?.optJSONObject("recommendations")
                        ?.optJSONArray("nodes") ?: return@use emptyList()
                    buildList {
                        for (i in 0 until nodes.length()) {
                            val rec = nodes.optJSONObject(i)?.optJSONObject("mediaRecommendation") ?: continue
                            val t = rec.optJSONObject("title")
                            val recTitle = t?.optString("userPreferred")
                                ?.ifBlank { t.optString("english") }
                                ?.ifBlank { t.optString("romaji") }
                                .orEmpty()
                            if (recTitle.isBlank()) continue
                            val recType = if (rec.optString("type").equals("MANGA", ignoreCase = true)) {
                                MediaType.MANGA
                            } else {
                                MediaType.ANIME
                            }
                            add(
                                RelatedMediaItem(
                                    id = rec.optLong("id"),
                                    title = recTitle,
                                    coverUrl = rec.optJSONObject("coverImage")?.optString("large")?.ifBlank { null },
                                    relationLabel = "",
                                    mediaType = recType,
                                ),
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
        recommendationsList = fetched
    }

    LaunchedEffect(entry.id, entry.mediaType, entry.effectiveTitle, entry.status) {
        if (entry.mediaType != MediaType.ANIME) return@LaunchedEffect
        val existing = appState.sqlDelight.getEntryAiringTime(entry, appState.extrasStore)
        val now = System.currentTimeMillis()
        if (existing != null && existing.nextAiringTime > now) return@LaunchedEffect
        if (entry.status == MediaStatus.COMPLETED) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                val gql = """
                    query (${'$'}search: String) {
                      Media(search: ${'$'}search, type: ANIME) {
                        nextAiringEpisode { episode airingAt }
                      }
                    }
                """.trimIndent()
                val payload = JSONObject()
                    .put("query", gql)
                    .put("variables", JSONObject().put("search", entry.effectiveTitle))
                    .toString()
                val req = Request.Builder()
                    .url("https://graphql.anilist.co")
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                appState.networkHelper.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = resp.body.string()
                    val next = JSONObject(body)
                        .optJSONObject("data")
                        ?.optJSONObject("Media")
                        ?.optJSONObject("nextAiringEpisode")
                    if (next != null) {
                        val epNum = next.optInt("episode", 0)
                        val airingAtMs = next.optLong("airingAt", 0L) * 1000L
                        if (epNum > 0 && airingAtMs > now) {
                            appState.sqlDelight.updateEntryAiringTime(entry, epNum, airingAtMs, appState.extrasStore)
                        }
                    }
                }
            }
        }
    }

    val displayedEpisodes = remember(
        episodes,
        sortMode,
        sortAscending,
        filterQuery,
        effectiveDownloadFilter,
        filterUnseen,
        filterBookmarked,
        filterFiller,
        downloadQueue.size,
    ) {
        val q = filterQuery.trim().lowercase(Locale.ROOT)
        val downloadedEpisodeIds = if (effectiveDownloadFilter == DetailTriState.INCLUDE) {
            episodes.filter { appState.downloadManager.isEpisodeDownloaded(entry, it) }.mapTo(HashSet()) { it.id }
        } else {
            emptySet()
        }
        val list = episodes
            .filterDownloadedEpisodes(
                downloadedIds = downloadedEpisodeIds,
                includeDownloadedOnly = effectiveDownloadFilter == DetailTriState.INCLUDE,
            )
            .filter { ep ->
                val qOk = q.isEmpty() || ep.name.lowercase(Locale.ROOT).contains(q)
                val seenOk = matchesDetailTriState(filterUnseen, !ep.seen)
                val bmOk = matchesDetailTriState(filterBookmarked, ep.bookmark)
                val dlOk = effectiveDownloadFilter == DetailTriState.INCLUDE || matchesDetailTriState(
                    effectiveDownloadFilter,
                    appState.downloadManager.isEpisodeDownloaded(entry, ep),
                )
                val fillerOk = matchesDetailTriState(filterFiller, ep.fillermark)
                qOk && seenOk && bmOk && dlOk && fillerOk
            }
        val comparator: Comparator<EpisodeItem> = when (sortMode) {
            DetailSortMode.SOURCE -> compareBy<EpisodeItem> { it.sourceOrder }.thenBy { it.episodeNumber }

            DetailSortMode.NUMBER -> compareBy<EpisodeItem> { it.episodeNumber }.thenBy { it.sourceOrder }

            DetailSortMode.UPLOAD_DATE -> compareBy<EpisodeItem> {
                if (it.dateUploadOverride > 0L) it.dateUploadOverride else it.dateUpload
            }.thenBy { it.episodeNumber }

            DetailSortMode.ALPHABET -> compareBy<EpisodeItem> { it.name.lowercase(Locale.ROOT) }
        }
        list.sortedWith(if (sortAscending) comparator else comparator.reversed())
    }

    val episodeListItems = remember(
        displayedEpisodes,
        sortMode,
        filterQuery,
        hasActiveFilters,
        settings.hideMissingChapterIndicators,
    ) {
        val showGaps = !settings.hideMissingChapterIndicators &&
            (sortMode == DetailSortMode.SOURCE || sortMode == DetailSortMode.NUMBER) &&
            filterQuery.isBlank() &&
            !hasActiveFilters
        buildList {
            displayedEpisodes.forEachIndexed { idx, ep ->
                add(DetailEpisodeListItem.EpisodeEntry(ep))
                if (showGaps && idx < displayedEpisodes.lastIndex) {
                    val next = displayedEpisodes[idx + 1]
                    val gap = calculateItemGap(ep.episodeNumber, next.episodeNumber)
                    if (gap > 0) {
                        add(DetailEpisodeListItem.MissingGap("gap_ep_${ep.id}_${next.id}", gap))
                    }
                }
            }
        }
    }

    val displayedChapters = remember(
        chapters,
        sortMode,
        sortAscending,
        filterQuery,
        effectiveDownloadFilter,
        filterUnseen,
        filterBookmarked,
        filterScanlator,
        downloadQueue.size,
    ) {
        val q = filterQuery.trim().lowercase(Locale.ROOT)
        val downloadedChapterIds = if (effectiveDownloadFilter == DetailTriState.INCLUDE) {
            chapters.filter { appState.downloadManager.isChapterDownloaded(entry, it) }.mapTo(HashSet()) { it.id }
        } else {
            emptySet()
        }
        val list = chapters
            .filterDownloadedChapters(
                downloadedIds = downloadedChapterIds,
                includeDownloadedOnly = effectiveDownloadFilter == DetailTriState.INCLUDE,
            )
            .filter { ch ->
                val qOk = q.isEmpty() || ch.name.lowercase(Locale.ROOT).contains(q)
                val readOk = matchesDetailTriState(filterUnseen, !ch.read)
                val bmOk = matchesDetailTriState(filterBookmarked, ch.bookmark)
                val dlOk = effectiveDownloadFilter == DetailTriState.INCLUDE || matchesDetailTriState(
                    effectiveDownloadFilter,
                    appState.downloadManager.isChapterDownloaded(entry, ch),
                )
                val scOk = filterScanlator == null || ch.scanlator == filterScanlator
                qOk && readOk && bmOk && dlOk && scOk
            }
        val comparator: Comparator<ChapterItem> = when (sortMode) {
            DetailSortMode.SOURCE -> compareBy<ChapterItem> { it.sourceOrder }.thenBy { it.chapterNumber }

            DetailSortMode.NUMBER -> compareBy<ChapterItem> { it.chapterNumber }.thenBy { it.sourceOrder }

            DetailSortMode.UPLOAD_DATE -> compareBy<ChapterItem> {
                if (it.dateUploadOverride > 0L) it.dateUploadOverride else it.dateUpload
            }.thenBy { it.chapterNumber }

            DetailSortMode.ALPHABET -> compareBy<ChapterItem> { it.name.lowercase(Locale.ROOT) }
        }
        list.sortedWith(if (sortAscending) comparator else comparator.reversed())
    }

    val chapterListItems = remember(
        displayedChapters,
        sortMode,
        filterQuery,
        hasActiveFilters,
        settings.hideMissingChapterIndicators,
    ) {
        val showGaps = !settings.hideMissingChapterIndicators &&
            (sortMode == DetailSortMode.SOURCE || sortMode == DetailSortMode.NUMBER) &&
            filterQuery.isBlank() &&
            !hasActiveFilters
        buildList {
            displayedChapters.forEachIndexed { idx, ch ->
                add(DetailChapterListItem.ChapterEntry(ch))
                if (showGaps && idx < displayedChapters.lastIndex) {
                    val next = displayedChapters[idx + 1]
                    val gap = calculateItemGap(ch.chapterNumber, next.chapterNumber)
                    if (gap > 0) {
                        add(DetailChapterListItem.MissingGap("gap_ch_${ch.id}_${next.id}", gap))
                    }
                }
            }
        }
    }

    val visibleItemIds = remember(entry.mediaType, displayedEpisodes, displayedChapters) {
        if (entry.mediaType == MediaType.ANIME) {
            displayedEpisodes.map { it.id }
        } else {
            displayedChapters.map { it.id }
        }
    }

    CoverBasedTheme(
        thumbnailUrl = entry.effectiveCoverUrl,
        enabled = settings.coverBasedTheme,
        isDark = isDark,
        amoled = settings.amoledDark,
        style = settings.coverBasedThemeStyle,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= 840.dp
            val leftPaneWidth = (maxWidth * 0.36f).coerceIn(480.dp, 640.dp)
            val metadataContent: LazyListScope.() -> Unit = {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val bgUrl = entry.effectiveBackgroundUrl ?: entry.effectiveCoverUrl
                        if (!bgUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = bgUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .blur(if (settings.panoramaCover) 1.dp else 4.dp)
                                    .alpha(if (settings.panoramaCover) 0.45f else 0.32f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        if (settings.panoramaCoverFlow) {
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.62f),
                                                MaterialTheme.colorScheme.background,
                                            )
                                        } else {
                                            listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                                MaterialTheme.colorScheme.background,
                                            )
                                        },
                                    ),
                                ),
                        )

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isRefreshing) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
                            }
                            EntryToolbar(
                                onBackClicked = { appState.pop() },
                            ) {
                                Box {
                                    IconButton(onClick = { showDownloadMenu = true }) {
                                        Icon(
                                            Icons.Default.Download,
                                            contentDescription = stringRes("action_download", "Download"),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    EntryDownloadDropdownMenu(
                                        expanded = showDownloadMenu,
                                        onDismissRequest = { showDownloadMenu = false },
                                        isManga = entry.mediaType == MediaType.MANGA,
                                        onDownloadClicked = { action ->
                                            showDownloadMenu = false
                                            val limit = when (action) {
                                                EntryDownloadAction.NEXT_1_ITEM -> 1
                                                EntryDownloadAction.NEXT_5_ITEMS -> 5
                                                EntryDownloadAction.NEXT_10_ITEMS -> 10
                                                EntryDownloadAction.NEXT_25_ITEMS -> 25
                                                EntryDownloadAction.UNVIEWED_ITEMS -> Int.MAX_VALUE
                                                EntryDownloadAction.BOOKMARKED_ITEMS -> -1
                                            }
                                            if (entry.mediaType == MediaType.ANIME) {
                                                val list = if (limit == -1) {
                                                    episodes.filter { it.bookmark }
                                                } else {
                                                    episodes.sortedBy { it.episodeNumber }
                                                        .filter { !it.seen }
                                                        .take(limit)
                                                }
                                                if (list.isNotEmpty()) {
                                                    appState.downloadManager.enqueueEpisodes(entry, list)
                                                    appState.showMessage(
                                                        strings.getOrDefault(
                                                            "download_summary_queued",
                                                            "%d queued",
                                                            list.size,
                                                        ),
                                                    )
                                                }
                                            } else {
                                                val list = if (limit == -1) {
                                                    chapters.filter { it.bookmark }
                                                } else {
                                                    chapters.sortedBy { it.chapterNumber }
                                                        .filter { !it.read }
                                                        .take(limit)
                                                }
                                                if (list.isNotEmpty()) {
                                                    appState.downloadManager.enqueueChapters(entry, list)
                                                    appState.showMessage(
                                                        strings.getOrDefault(
                                                            "download_summary_queued",
                                                            "%d queued",
                                                            list.size,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                                IconButton(
                                    onClick = { if (!isRefreshing) refreshFromSource() },
                                    enabled = !isRefreshing,
                                ) {
                                    if (isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = stringRes("action_webview_refresh", "Refresh"),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                                Box {
                                    IconButton(onClick = { showOverflowMenu = true }) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = stringRes("action_menu", "Menu"),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false },
                                    ) {
                                        // Android EntryToolbar.kt exact order
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_edit_info", "Edit info")) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showEditInfoDialog = true
                                            },
                                        )
                                        if (entry.mediaType == MediaType.ANIME) {
                                            DropdownMenuItem(
                                                text = {
                                                    val intro = entry.skipIntroLength
                                                    val base = stringRes(
                                                        "action_change_intro_length",
                                                        "Change intro length",
                                                    )
                                                    Text(if (intro > 0) "$base (${intro}s)" else base)
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showPlayerPrefsDialog = true
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    val ov = settings.perEntryAutoDownload[entry.id] ?: 0
                                                    val ovLabel = when (ov) {
                                                        1 -> " (${stringRes("on", "On")})"
                                                        -1 -> " (${stringRes("off", "Off")})"
                                                        else -> ""
                                                    }
                                                    Text(
                                                        stringRes(
                                                            "pref_download_new_episodes",
                                                            "Download new episodes",
                                                        ) + ovLabel,
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showAutoDownloadDialog = true
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_webview_refresh", "Refresh")) },
                                            onClick = {
                                                showOverflowMenu = false
                                                if (!isRefreshing) refreshFromSource()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_edit_categories", "Edit categories")) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showCategoriesDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_migrate", "Migrate")) },
                                            onClick = {
                                                showOverflowMenu = false
                                                appState.push(DesktopRoute.Migration(entry))
                                            },
                                        )
                                        if (entry.url.startsWith("http")) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("action_share", "Share")) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    copyToClipboard(entry.url)
                                                    appState.showMessage(
                                                        strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                                    )
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_notes", "Notes")) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showNotesDialog = true
                                            },
                                        )
                                        if (settings.putRelatedAnimesInOverflow && relatedList.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("pref_source_relations", "Relations")) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showRelatedDialog = true
                                                },
                                            )
                                        }
                                        if (settings.putRecommendsInOverflow && recommendationsList.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringRes("pref_source_recommendations", "Recommendations"))
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showRecommendsDialog = true
                                                },
                                            )
                                        }
                                        if (isSourceConfigurable) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("settings", "Settings")) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showSourcePrefsDialog = true
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            val infoCover: @Composable () -> Unit = {
                                AnimeCover(
                                    url = entry.effectiveCoverUrl,
                                    contentDescription = entry.effectiveTitle,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .clickable { showCoverDialog = true },
                                )
                            }
                            val infoMetadata: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                                Text(
                                    text = entry.effectiveTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (!entry.effectiveAuthor.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.PersonOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                                .copy(alpha = SECONDARY_ALPHA),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = entry.effectiveAuthor.orEmpty(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                                .copy(alpha = SECONDARY_ALPHA),
                                        )
                                    }
                                }
                                if (!entry.effectiveArtist.isNullOrBlank() &&
                                    entry.effectiveArtist != entry.effectiveAuthor
                                ) {
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            MaterialSymbols.Rounded.Brush,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                                .copy(alpha = SECONDARY_ALPHA),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = entry.effectiveArtist.orEmpty(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                                .copy(alpha = SECONDARY_ALPHA),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (entry.status == MediaStatus.COMPLETED) {
                                            Icons.Default.DoneAll
                                        } else {
                                            MaterialSymbols.Rounded.Schedule
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                        modifier = Modifier.padding(end = 4.dp).size(16.dp),
                                    )
                                    Text(
                                        text = detailLocalizedStatus(entry.status, strings),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                    )
                                    DotSeparatorText(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                    )
                                    Text(
                                        text = appState.extensionManager.getSourceName(
                                            entry.mediaType,
                                            entry.sourceId,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                    )
                                }
                            }
                            if (entry.mediaType == MediaType.MANGA) {
                                eu.kanade.presentation.entries.manga.components.MangaInfoHeader(
                                    topAlignCover = settings.topAlignCover,
                                    coverContent = infoCover,
                                    metadataContent = infoMetadata,
                                )
                            } else {
                                eu.kanade.presentation.entries.anime.components.AnimeInfoHeader(
                                    topAlignCover = settings.topAlignCover,
                                    coverContent = infoCover,
                                    metadataContent = infoMetadata,
                                )
                            }

                            if (!entry.effectiveDescription.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                val inlineImageUrls = remember(
                                    entry.effectiveDescription,
                                    settings.displayImagesInDescription,
                                ) {
                                    if (!settings.displayImagesInDescription) {
                                        emptyList()
                                    } else {
                                        val raw = entry.effectiveDescription.orEmpty()
                                        val htmlImgs = Regex(
                                            """<img[^>]*src=["']([^"']+)["'][^>]*>""",
                                            RegexOption.IGNORE_CASE,
                                        )
                                            .findAll(raw).map { it.groupValues[1] }.toList()
                                        val mdImgs = Regex("""!\[[^\]]*]\(([^)\s]+)[^)]*\)""")
                                            .findAll(raw).map { it.groupValues[1] }.toList()
                                        (htmlImgs + mdImgs).filter { it.startsWith("http") }.distinct().take(6)
                                    }
                                }
                                val cleanedDesc = remember(entry.effectiveDescription) {
                                    eu.kanade.presentation.entries.manga.components.stripEmbeddedDescriptionImages(
                                        entry.effectiveDescription.orEmpty(),
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp)
                                        .clickable { descriptionExpanded = !descriptionExpanded },
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (cleanedDesc.isNotBlank()) {
                                        eu.kanade.presentation.entries.manga.components.MarkdownRender(
                                            content = cleanedDesc,
                                            maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                                        )
                                    }
                                    if (descriptionExpanded && inlineImageUrls.isNotEmpty()) {
                                        inlineImageUrls.forEach { imgUrl ->
                                            AsyncImage(
                                                model = imgUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.FillWidth,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp)),
                                            )
                                        }
                                    }
                                }
                            }
                            if (entry.effectiveGenres.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    entry.effectiveGenres.take(10).forEach { g ->
                                        SuggestionChip(
                                            onClick = {
                                                appState.push(
                                                    DesktopRoute.Browse(initialQuery = g, initialTab = 2),
                                                )
                                            },
                                            label = { Text(g, style = MaterialTheme.typography.bodySmall) },
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            // Full-width Android ActionRow (clean, evenly spaced, crisp contrast)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                DetailActionButton(
                                    icon = if (entry.favorite) {
                                        MaterialSymbols.RoundedFilled.Favorite
                                    } else {
                                        Icons.Default.FavoriteBorder
                                    },
                                    label = if (entry.favorite) {
                                        stringRes("in_library", "In library")
                                    } else {
                                        stringRes("add_to_library", "Add to library")
                                    },
                                    active = entry.favorite,
                                    onClick = {
                                        if (entry.favorite) {
                                            showDeleteConfirmDialog = true
                                        } else {
                                            val dups = appState.sqlDelight.findLibraryDuplicateEntries(
                                                mediaType = entry.mediaType,
                                                title = entry.effectiveTitle,
                                                excludeId = entry.id,
                                                extrasStore = appState.extrasStore,
                                            )
                                            if (dups.isNotEmpty()) {
                                                duplicateMatches = dups
                                            } else {
                                                val defaultCatId = if (entry.mediaType == MediaType.ANIME) {
                                                    settings.defaultAnimeCategoryId
                                                } else {
                                                    settings.defaultMangaCategoryId
                                                }
                                                when {
                                                    defaultCatId > 0L -> {
                                                        appState.sqlDelight.setFavoriteByEntry(entry, true)
                                                        appState.sqlDelight.setEntryCategoriesById(
                                                            entry.mediaType,
                                                            entry.id,
                                                            listOf(defaultCatId),
                                                        )
                                                        if (settings.trackOnAddLibrary && tracks.isEmpty()) {
                                                            showTrackerDialog = true
                                                        }
                                                    }

                                                    defaultCatId == -1L &&
                                                        appState.sqlDelight.getCategories(
                                                            entry.mediaType,
                                                        ).isNotEmpty() -> {
                                                        showCategoriesDialog = true
                                                    }

                                                    else -> {
                                                        appState.sqlDelight.setFavoriteByEntry(entry, true)
                                                        if (settings.trackOnAddLibrary && tracks.isEmpty()) {
                                                            showTrackerDialog = true
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                val effectiveNextUpdateMillis = remember(nextUpdateMillis, airingInfo) {
                                    nextUpdateMillis?.takeIf { it > 0L }
                                        ?: airingInfo?.nextAiringTime?.takeIf { it > System.currentTimeMillis() }
                                }
                                val nextUpdateDays = remember(effectiveNextUpdateMillis) {
                                    if (effectiveNextUpdateMillis != null && effectiveNextUpdateMillis > 0L) {
                                        ((effectiveNextUpdateMillis - System.currentTimeMillis()) / 86_400_000L)
                                            .toInt()
                                            .coerceAtLeast(0)
                                    } else {
                                        null
                                    }
                                }
                                DetailActionButton(
                                    icon = Icons.Default.HourglassEmpty,
                                    label = when (nextUpdateDays) {
                                        null -> stringRes("not_applicable", "N/A")

                                        0 -> stringRes("manga_interval_expected_update_soon", "Soon")

                                        else -> com.animetail.desktop.i18n.pluralRes(
                                            "day",
                                            nextUpdateDays,
                                            nextUpdateDays,
                                        )
                                    },
                                    active = fetchInterval < 0,
                                    onClick = { showIntervalDialog = true },
                                    modifier = Modifier.weight(1f),
                                )
                                DetailActionButton(
                                    icon = Icons.Default.Sync,
                                    label = if (tracks.isNotEmpty()) {
                                        "${stringRes("manga_tracking_tab", "Tracking")} (${tracks.size})"
                                    } else {
                                        stringRes("manga_tracking_tab", "Tracking")
                                    },
                                    active = tracks.isNotEmpty(),
                                    onClick = { showTrackerDialog = true },
                                    modifier = Modifier.weight(1f),
                                )
                                DetailActionButton(
                                    icon = Icons.Default.Public,
                                    label = stringRes("action_web_view", "WebView"),
                                    active = false,
                                    onClick = {
                                        if (entry.url.startsWith("http")) openUrlInBrowser(entry.url)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                // Notes section (only visible when user has saved notes — editable from overflow menu)
                if (entry.notes.isNotBlank()) {
                    item {
                        if (entry.mediaType == MediaType.MANGA) {
                            MangaNotesSection(
                                notes = entry.notes,
                                onEditNotes = { showNotesDialog = true },
                            )
                        } else {
                            AnimeNotesSection(
                                notes = entry.notes,
                                onEditNotes = { showNotesDialog = true },
                            )
                        }
                    }
                }

                // Cast & Credits Carousel
                if (settings.showCastRow && castList.isNotEmpty()) {
                    item {
                        CastRow(castList = castList)
                    }
                }

                // Related titles (AniList relations) respecting Wave 2 settings
                if ((settings.sourceRelatedAnimes || settings.sourceRelations) &&
                    !settings.putRelatedAnimesInOverflow &&
                    relatedList.isNotEmpty()
                ) {
                    item {
                        if (entry.mediaType == MediaType.MANGA) {
                            RelatedMangasRow(
                                items = relatedList,
                                title = stringRes("related_mangas_more", "Related"),
                                expanded = relatedExpanded,
                                showHomeButton = settings.showHomeOnRelatedAnimes,
                                maxItems = settings.previewsRowCount,
                                onToggleExpanded = { relatedExpanded = !relatedExpanded },
                                onHomeClick = { appState.push(DesktopRoute.Home) },
                                onItemClick = { rel ->
                                    appState.push(DesktopRoute.Browse(initialQuery = rel.title))
                                },
                            )
                        } else {
                            RelatedAnimesRow(
                                items = relatedList,
                                title = stringRes("related_mangas_more", "Related"),
                                expanded = relatedExpanded,
                                showHomeButton = settings.showHomeOnRelatedAnimes,
                                maxItems = settings.previewsRowCount,
                                onToggleExpanded = { relatedExpanded = !relatedExpanded },
                                onHomeClick = { appState.push(DesktopRoute.Home) },
                                onItemClick = { rel ->
                                    appState.push(DesktopRoute.Browse(initialQuery = rel.title))
                                },
                            )
                        }
                    }
                }

                // Recommendations carousel (AniList) respecting sourceRecommendations & putRecommendsInOverflow
                if (settings.sourceRecommendations &&
                    !settings.putRecommendsInOverflow &&
                    recommendationsList.isNotEmpty()
                ) {
                    item {
                        val rowCap = settings.previewsRowCount.coerceIn(1, 24)
                        eu.kanade.presentation.entries.anime.components.RelatedAnimeRows(
                            title = stringRes("pref_source_recommendations", "Recommendations"),
                            items = recommendationsList,
                            maxItems = rowCap,
                            onItemClick = { rec ->
                                appState.push(DesktopRoute.Browse(initialQuery = rec.title))
                            },
                        )
                    }
                }

                // Seasons grid if applicable
                if (entry.fetchType.equals("SEASONS", ignoreCase = true) || seasons.isNotEmpty()) {
                    val displayedSeasons = seasons
                        .filter { !seasonUnseenOnly || it.unreadOrUnseenCount > 0 }
                        .let { list ->
                            val sortMode = if (seasonSortByTitle) {
                                tachiyomi.domain.entries.anime.model.Anime.SEASON_SORT_ALPHABET
                            } else {
                                tachiyomi.domain.entries.anime.model.Anime.SEASON_SORT_SEASON
                            }
                            val sortAnime = tachiyomi.domain.entries.anime.model.Anime.create().copy(
                                seasonFlags = sortMode,
                            )
                            val comparator = tachiyomi.domain.items.season.service.getSeasonSortComparator(sortAnime)
                            val paired = list.map { s ->
                                s to aniyomi.domain.anime.SeasonAnime(
                                    anime = tachiyomi.domain.entries.anime.model.Anime.create().copy(
                                        id = s.id,
                                        source = s.sourceId,
                                        ogTitle = s.effectiveTitle,
                                        seasonNumber = s.seasonNumber,
                                        favorite = s.favorite,
                                        url = s.url,
                                        thumbnailUrl = s.thumbnailUrl,
                                    ),
                                    totalCount = s.totalCount.toLong(),
                                    seenCount = (s.totalCount - s.unreadOrUnseenCount).coerceAtLeast(0).toLong(),
                                    bookmarkCount = if (s.hasBookmarked) 1L else 0L,
                                    fillermarkCount = 0L,
                                    latestUpload = s.latestItemDate,
                                    fetchedAt = s.lastUpdatedAt,
                                    lastSeen = s.lastReadAt,
                                )
                            }
                            val sorted = paired.sortedWith { a, b ->
                                comparator.compare(a.second, b.second)
                            }.map { it.first }
                            if (seasonSortAsc) sorted else sorted.reversed()
                        }
                    item {
                        Column(modifier = Modifier.padding(top = 14.dp, start = 24.dp, end = 24.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = pluralRes("anime_num_seasons", displayedSeasons.size, displayedSeasons.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(onClick = { showSeasonSettingsDialog = true }) {
                                    Icon(
                                        Icons.Default.FilterList,
                                        contentDescription = stringRes("action_filter", "Filter"),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (displayedSeasons.isEmpty()) {
                                Text(
                                    stringRes("no_results_found", "No seasons available"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(displayedSeasons, key = { it.id }) { season ->
                                        val seasonItem = eu.kanade.tachiyomi.ui.entries.anime.AnimeSeasonItem(
                                            seasonAnime = aniyomi.domain.anime.SeasonAnime(
                                                anime = tachiyomi.domain.entries.anime.model.Anime.create().copy(
                                                    id = season.id,
                                                    source = season.sourceId,
                                                    favorite = season.favorite,
                                                    url = season.url,
                                                    thumbnailUrl = season.thumbnailUrl,
                                                ),
                                                totalCount = season.totalCount.toLong(),
                                                seenCount = (season.totalCount - season.unreadOrUnseenCount)
                                                    .coerceAtLeast(0).toLong(),
                                                bookmarkCount = if (season.hasBookmarked) 1L else 0L,
                                                fillermarkCount = 0L,
                                                latestUpload = season.latestItemDate,
                                                fetchedAt = season.lastUpdatedAt,
                                                lastSeen = season.lastReadAt,
                                            ),
                                            unseenCount = season.unreadOrUnseenCount.toLong(),
                                            isLocal = season.sourceId == 0L,
                                        )
                                        eu.kanade.presentation.entries.anime.components.AnimeSeasonListItem(
                                            season = season.copy(
                                                unreadOrUnseenCount = seasonItem.unseenCount.toInt(),
                                                totalCount = seasonItem.seasonAnime.totalCount.toInt(),
                                            ),
                                            onClick = { appState.push(DesktopRoute.Detail(season)) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val itemsContent: LazyListScope.() -> Unit = {
                item {
                    val detailCastState by CastSessionManager.state.collectAsState()
                    if (detailCastState.connectedDevice != null && entry.mediaType == MediaType.ANIME) {
                        eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastMiniPlayer(
                            onOpenCastSheet = { showCastDialog = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                        )
                    }
                }
                // Episodes / Chapters header
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (entry.mediaType == MediaType.ANIME) {
                                    "${stringRes("episodes", "Episodes")} (${displayedEpisodes.size}/${episodes.size})"
                                } else {
                                    "${stringRes("chapters", "Chapters")} (${displayedChapters.size}/${chapters.size})"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.width(210.dp).height(36.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                            if (filterQuery.isEmpty()) {
                                                Text(
                                                    text = "${stringRes("action_search", "Search")}…",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                            BasicTextField(
                                                value = filterQuery,
                                                onValueChange = { filterQuery = it },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        if (filterQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { filterQuery = "" },
                                                modifier = Modifier.size(20.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = stringRes("action_cancel", "Clear"),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (entry.mediaType == MediaType.MANGA && availableScanlators.isNotEmpty()) {
                                    FilterChip(
                                        selected = filterScanlator != null,
                                        onClick = { showScanlatorDialog = true },
                                        label = {
                                            Text(
                                                filterScanlator ?: stringRes("scanlator", "Scanlator"),
                                                maxLines = 1,
                                            )
                                        },
                                    )
                                }
                                IconButton(onClick = { showFilterDialog = true }) {
                                    Icon(
                                        Icons.Default.FilterList,
                                        contentDescription = stringRes("action_filter", "Filter"),
                                        tint = if (hasActiveFilters) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        sortAscending = !sortAscending
                                        persistEntryDetailPrefs(nextAsc = sortAscending)
                                    },
                                ) {
                                    Icon(Icons.Default.SwapVert, contentDescription = stringRes("action_sort", "Sort"))
                                }
                                IconButton(
                                    onClick = {
                                        selectMode = !selectMode
                                        if (!selectMode) selectedIds = emptySet()
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Checklist,
                                        contentDescription = stringRes("action_select_all", "Select"),
                                        tint = if (selectMode) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                if (isRefreshing && episodes.isEmpty() && chapters.isEmpty()) {
                    item { LoadingState(stringRes("loading", "Loading...")) }
                } else if (entry.mediaType == MediaType.ANIME) {
                    if (settings.showNextEpisodeAiringTime &&
                        entry.status != MediaStatus.COMPLETED &&
                        airingInfo != null &&
                        airingInfo.nextAiringEpisode > 0 &&
                        airingInfo.nextAiringTime > System.currentTimeMillis()
                    ) {
                        item(key = "airing_time_item") {
                            var remainingMs by remember(airingInfo.nextAiringTime) {
                                mutableStateOf(
                                    (airingInfo.nextAiringTime - System.currentTimeMillis()).coerceAtLeast(0L),
                                )
                            }
                            LaunchedEffect(airingInfo.nextAiringTime) {
                                while (remainingMs > 0L) {
                                    kotlinx.coroutines.delay(1000L)
                                    remainingMs =
                                        (airingInfo.nextAiringTime - System.currentTimeMillis()).coerceAtLeast(0L)
                                }
                            }
                            if (remainingMs > 0L) {
                                val totalSeconds = remainingMs / 1000L
                                val days = totalSeconds / 86_400L
                                val hours = (totalSeconds % 86_400L) / 3_600L
                                val mins = (totalSeconds % 3_600L) / 60L
                                val secs = totalSeconds % 60L
                                val countdown = buildString {
                                    if (days > 0L) append("${days}d ")
                                    if (hours > 0L || days > 0L) append("${hours}h ")
                                    if (mins > 0L || hours > 0L || days > 0L) append("${mins}m ")
                                    append("${secs}s")
                                }.trim()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringRes(
                                                "display_mode_episode",
                                                "Episode %s",
                                                airingInfo.nextAiringEpisode.toString(),
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = countdown,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(episodeListItems, key = { it.key }) { item ->
                        when (item) {
                            is DetailEpisodeListItem.MissingGap -> {
                                MissingItemGapRow(count = item.count, mediaType = MediaType.ANIME)
                            }

                            is DetailEpisodeListItem.EpisodeEntry -> {
                                val ep = item.episode
                                val isSelected = ep.id in selectedIds
                                val epFile = remember(ep.id, downloadQueue.size) {
                                    appState.downloadManager.getDownloadedEpisodeFile(entry, ep)
                                }
                                val isDownloaded = epFile != null
                                val epSizeBytes = if (settings.showDownloadedEpisodeFileSize && epFile != null) {
                                    epFile.length()
                                } else {
                                    0L
                                }
                                val enqueueCastSingle: () -> Unit = {
                                    scope.launch {
                                        val streamUrl = epFile?.absolutePath ?: runCatching {
                                            appState.extensionManager.fetchVideos(entry, ep).firstOrNull()?.videoUrl
                                        }.getOrNull()
                                        if (!streamUrl.isNullOrBlank()) {
                                            val mime = when {
                                                streamUrl.endsWith(".m3u8", ignoreCase = true) -> {
                                                    "application/vnd.apple.mpegurl"
                                                }

                                                streamUrl.endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"

                                                streamUrl.endsWith(".webm", ignoreCase = true) -> "video/webm"

                                                else -> "video/mp4"
                                            }
                                            CastSessionManager.enqueue(
                                                listOf(
                                                    CastQueueItem(
                                                        id = "${entry.id}_${ep.id}",
                                                        title = "${entry.effectiveTitle} — ${ep.name}",
                                                        subtitle = ep.name,
                                                        streamUrl = streamUrl,
                                                        mimeType = mime,
                                                        episodeId = ep.id,
                                                        entryId = entry.id,
                                                        durationSeconds = ep.totalSeconds / 1000.0,
                                                        coverUrl = entry.effectiveCoverUrl,
                                                    ),
                                                ),
                                                replace = true,
                                                autoPlay = CastSessionManager.state.value.connectedDevice != null,
                                            )
                                            showCastDialog = true
                                        }
                                    }
                                }
                                EpisodeRow(
                                    episode = ep,
                                    settings = settings,
                                    displayMode = displayMode,
                                    showPreview = showEpisodePreviews,
                                    showSummary = showEpisodeSummaries,
                                    selectMode = selectMode,
                                    selected = isSelected,
                                    isDownloaded = isDownloaded,
                                    fileSizeBytes = epSizeBytes,
                                    task = downloadsByItemId[ep.id],
                                    onPlay = {
                                        if (selectMode) {
                                            selectedIds = if (isSelected) selectedIds - ep.id else selectedIds + ep.id
                                        } else if (settings.castTappedEpisodes &&
                                            CastSessionManager.state.value.connectedDevice != null
                                        ) {
                                            enqueueCastSingle()
                                        } else {
                                            appState.openPlayer(entry, ep, episodes)
                                        }
                                    },
                                    onLongClick = {
                                        selectMode = true
                                        selectedIds = selectedIds + ep.id
                                    },
                                    onToggleSeen = {
                                        val nextSeen = !ep.seen
                                        appState.sqlDelight.updateEpisodeById(ep.id, seen = nextSeen)
                                        if (nextSeen && settings.markDuplicateSeenEpisodeSeen &&
                                            ep.episodeNumber >= 0.0
                                        ) {
                                            episodes.filter { it.id != ep.id && it.episodeNumber == ep.episodeNumber }
                                                .forEach { appState.sqlDelight.updateEpisodeById(it.id, seen = true) }
                                        }
                                        if (nextSeen) appState.onEpisodeCompleted(entry, ep, episodes)
                                    },
                                    onCast = enqueueCastSingle,
                                    onOpenOptions = { episodeOptionsTarget = ep },
                                    onMarkPreviousSeen = {
                                        val targets = episodes.filter { other ->
                                            if (ep.episodeNumber >= 0.0 && other.episodeNumber >= 0.0) {
                                                other.episodeNumber < ep.episodeNumber
                                            } else {
                                                other.sourceOrder < ep.sourceOrder
                                            }
                                        }
                                        targets.forEach { appState.sqlDelight.updateEpisodeById(it.id, seen = true) }
                                        val label = strings.getOrDefault(
                                            "desktop_mark_previous_seen",
                                            "Marked previous",
                                        )
                                        appState.showMessage("$label (${targets.size})")
                                    },
                                    onToggleBookmark = {
                                        appState.sqlDelight.updateEpisodeById(ep.id, bookmark = !ep.bookmark)
                                    },
                                    onToggleFiller = {
                                        appState.sqlDelight.updateEpisodeById(ep.id, fillermark = !ep.fillermark)
                                    },
                                    onDownloadAction = {
                                        if (isDownloaded) {
                                            appState.downloadManager.deleteEpisodeDownload(entry, ep)
                                            appState.showMessage(strings.getOrDefault("action_delete", "Deleted"))
                                        } else {
                                            appState.downloadManager.enqueueEpisodes(entry, listOf(ep))
                                            val qLabel = strings.getOrDefault("download_state_queued", "Queued")
                                            appState.showMessage("$qLabel: ${ep.name}")
                                        }
                                    },
                                    onChangeDate = {
                                        singleDateOverrideItemId = ep.id
                                        showDateOverrideDialog = true
                                    },
                                )
                            }
                        }
                    }
                } else {
                    items(chapterListItems, key = { it.key }) { item ->
                        when (item) {
                            is DetailChapterListItem.MissingGap -> {
                                MissingItemGapRow(count = item.count, mediaType = MediaType.MANGA)
                            }

                            is DetailChapterListItem.ChapterEntry -> {
                                val ch = item.chapter
                                val isSelected = ch.id in selectedIds
                                val chFile = remember(ch.id, downloadQueue.size) {
                                    appState.downloadManager.getDownloadedChapterPath(entry, ch)
                                }
                                val isDownloaded = chFile != null
                                val chSizeBytes = if (settings.showDownloadedEpisodeFileSize && chFile != null) {
                                    if (chFile.isDirectory) {
                                        chFile.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                                    } else {
                                        chFile.length()
                                    }
                                } else {
                                    0L
                                }
                                ChapterRow(
                                    chapter = ch,
                                    settings = settings,
                                    displayMode = displayMode,
                                    selectMode = selectMode,
                                    selected = isSelected,
                                    isDownloaded = isDownloaded,
                                    fileSizeBytes = chSizeBytes,
                                    task = downloadsByItemId[ch.id],
                                    onRead = {
                                        if (selectMode) {
                                            selectedIds = if (isSelected) selectedIds - ch.id else selectedIds + ch.id
                                        } else {
                                            appState.push(DesktopRoute.Reader(entry, ch, chapters))
                                        }
                                    },
                                    onLongClick = {
                                        selectMode = true
                                        selectedIds = selectedIds + ch.id
                                    },
                                    onToggleRead = {
                                        val nextRead = !ch.read
                                        appState.sqlDelight.updateChapterById(ch.id, read = nextRead)
                                        if (nextRead && settings.markDuplicateReadChapterRead &&
                                            ch.chapterNumber >= 0.0
                                        ) {
                                            chapters.filter { it.id != ch.id && it.chapterNumber == ch.chapterNumber }
                                                .forEach { appState.sqlDelight.updateChapterById(it.id, read = true) }
                                        }
                                        if (nextRead) appState.onChapterCompleted(entry, ch, chapters)
                                    },
                                    onMarkPreviousRead = {
                                        val targets = chapters.filter { other ->
                                            if (ch.chapterNumber >= 0.0 && other.chapterNumber >= 0.0) {
                                                other.chapterNumber < ch.chapterNumber
                                            } else {
                                                other.sourceOrder < ch.sourceOrder
                                            }
                                        }
                                        targets.forEach { appState.sqlDelight.updateChapterById(it.id, read = true) }
                                        val label = strings.getOrDefault(
                                            "desktop_mark_previous_read",
                                            "Marked previous",
                                        )
                                        appState.showMessage("$label (${targets.size})")
                                    },
                                    onToggleBookmark = {
                                        appState.sqlDelight.updateChapterById(ch.id, bookmark = !ch.bookmark)
                                    },
                                    onDownloadAction = {
                                        if (isDownloaded) {
                                            appState.downloadManager.deleteChapterDownload(entry, ch)
                                            appState.showMessage(strings.getOrDefault("action_delete", "Deleted"))
                                        } else {
                                            appState.downloadManager.enqueueChapters(entry, listOf(ch))
                                            val qLabel = strings.getOrDefault("download_state_queued", "Queued")
                                            appState.showMessage("$qLabel: ${ch.name}")
                                        }
                                    },
                                    onChangeDate = {
                                        singleDateOverrideItemId = ch.id
                                        showDateOverrideDialog = true
                                    },
                                )
                            }
                        }
                    }
                }
            }

            val leftListState = rememberLazyListState()
            val rightListState = rememberLazyListState()
            val singleListState = rememberLazyListState()

            if (isTwoPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(leftPaneWidth).fillMaxHeight()) {
                        LazyColumn(
                            state = leftListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 32.dp),
                            content = metadataContent,
                        )
                        DesktopVerticalScrollbar(leftListState)
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        LazyColumn(
                            state = rightListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = if (selectMode) 96.dp else 88.dp),
                            content = itemsContent,
                        )
                        DesktopVerticalScrollbar(rightListState)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = singleListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (selectMode) 96.dp else 88.dp),
                    ) {
                        metadataContent()
                        itemsContent()
                    }
                    DesktopVerticalScrollbar(singleListState)
                }
            }

            // Android-style ExtendedFloatingActionButton (Resume / Start)
            val hasUnseen = if (entry.mediaType == MediaType.ANIME) {
                episodes.any { !it.seen }
            } else {
                chapters.any { !it.read }
            }
            val hasStarted = if (entry.mediaType == MediaType.ANIME) {
                episodes.any { it.seen || it.lastSecondSeen > 0 }
            } else {
                chapters.any { it.read || it.lastPageRead > 0 }
            }
            if (!selectMode && hasUnseen) {
                ExtendedFloatingActionButton(
                    expanded = if (isTwoPane) rightListState.shouldExpandFAB() else singleListState.shouldExpandFAB(),
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val next = episodes.sortedBy { it.episodeNumber }.getNextUnseen(sortDescending = false)
                                ?: episodes.getUnseenInWatchOrder().firstOrNull()
                                ?: episodes.firstOrNull()
                            if (next != null) appState.openPlayer(entry, next, episodes)
                        } else {
                            val next = chapters.sortedBy { it.chapterNumber }.getNextUnread(sortDescending = false)
                                ?: chapters.firstOrNull()
                            if (next != null) appState.push(DesktopRoute.Reader(entry, next, chapters))
                        }
                    },
                    icon = {
                        Icon(
                            if (entry.mediaType == MediaType.ANIME) {
                                Icons.Default.PlayArrow
                            } else {
                                Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = null,
                        )
                    },
                    text = {
                        Text(
                            if (hasStarted) {
                                stringRes("action_resume", "Resume")
                            } else {
                                stringRes("action_start", "Start")
                            },
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                )
            }

            // Multi-select bottom action bar
            EntryBottomActionMenu(
                visible = selectMode,
                selectedCount = selectedIds.size,
                onSelectAll = { selectedIds = visibleItemIds.toSet() },
                onSelectInverse = {
                    selectedIds = visibleItemIds.filterNot { it in selectedIds }.toSet()
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                IconButton(
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val targets = episodes.filter { it.id in selectedIds }
                            val mark = targets.any { !it.bookmark }
                            targets.forEach { appState.sqlDelight.updateEpisodeById(it.id, bookmark = mark) }
                        } else {
                            val targets = chapters.filter { it.id in selectedIds }
                            val mark = targets.any { !it.bookmark }
                            targets.forEach { appState.sqlDelight.updateChapterById(it.id, bookmark = mark) }
                        }
                    },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = stringRes("action_filter_bookmarked", "Bookmark"),
                    )
                }
                if (entry.mediaType == MediaType.ANIME) {
                    IconButton(
                        onClick = {
                            val targets = episodes.filter { it.id in selectedIds }
                            val mark = targets.any { !it.fillermark }
                            targets.forEach { appState.sqlDelight.updateEpisodeById(it.id, fillermark = mark) }
                        },
                        enabled = selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            MaterialSymbols.Rounded.Warning,
                            contentDescription = stringRes("filler", "Filler"),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val targets = episodes.filter { it.id in selectedIds }
                            val mark = targets.any { !it.seen }
                            targets.forEach { appState.sqlDelight.updateEpisodeById(it.id, seen = mark) }
                        } else {
                            val targets = chapters.filter { it.id in selectedIds }
                            val mark = targets.any { !it.read }
                            targets.forEach { appState.sqlDelight.updateChapterById(it.id, read = mark) }
                        }
                    },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = if (entry.mediaType == MediaType.ANIME) {
                            stringRes("action_mark_as_seen", "Mark as watched")
                        } else {
                            stringRes("action_mark_as_read", "Mark as read")
                        },
                    )
                }
                IconButton(
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val maxNum = episodes.filter { it.id in selectedIds }
                                .maxOfOrNull { it.episodeNumber } ?: return@IconButton
                            episodes.filter { it.episodeNumber <= maxNum }
                                .forEach { appState.sqlDelight.updateEpisodeById(it.id, seen = true) }
                        } else {
                            val maxNum = chapters.filter { it.id in selectedIds }
                                .maxOfOrNull { it.chapterNumber } ?: return@IconButton
                            chapters.filter { it.chapterNumber <= maxNum }
                                .forEach { appState.sqlDelight.updateChapterById(it.id, read = true) }
                        }
                        appState.showMessage(strings.getOrDefault("action_ok", "Done"))
                    },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(
                        Icons.Default.DoneAll,
                        contentDescription = if (entry.mediaType == MediaType.ANIME) {
                            tr("desktop_mark_previous_seen")
                        } else {
                            tr("desktop_mark_previous_read")
                        },
                    )
                }
                if (entry.mediaType == MediaType.ANIME) {
                    IconButton(
                        onClick = {
                            val targets = episodes.filter { it.id in selectedIds }
                                .sortedBy { it.episodeNumber }
                            scope.launch {
                                val queueItems = targets.mapNotNull { ep ->
                                    val localFile = appState.downloadManager.getDownloadedEpisodeFile(entry, ep)
                                    val streamUrl = localFile?.absolutePath ?: runCatching {
                                        appState.extensionManager.fetchVideos(entry, ep).firstOrNull()?.videoUrl
                                    }.getOrNull()
                                    if (streamUrl.isNullOrBlank()) {
                                        null
                                    } else {
                                        val mime = when {
                                            streamUrl.endsWith(".m3u8", ignoreCase = true) -> {
                                                "application/vnd.apple.mpegurl"
                                            }

                                            streamUrl.endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"

                                            streamUrl.endsWith(".webm", ignoreCase = true) -> "video/webm"

                                            else -> "video/mp4"
                                        }
                                        CastQueueItem(
                                            id = "${entry.id}_${ep.id}",
                                            title = "${entry.effectiveTitle} — ${ep.name}",
                                            subtitle = ep.name,
                                            streamUrl = streamUrl,
                                            mimeType = mime,
                                            episodeId = ep.id,
                                            entryId = entry.id,
                                            durationSeconds = ep.totalSeconds / 1000.0,
                                            coverUrl = entry.effectiveCoverUrl,
                                        )
                                    }
                                }
                                if (queueItems.isNotEmpty()) {
                                    appState.animeCastController.enqueue(queueItems, replace = true)
                                    showCastDialog = true
                                } else {
                                    appState.showMessage(
                                        strings.getOrDefault("no_results_found", "No results found"),
                                    )
                                }
                            }
                        },
                        enabled = selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.Cast,
                            contentDescription = stringRes("cast_sheet_title", "Cast to a device"),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val targets = episodes.filter { it.id in selectedIds }
                            appState.downloadManager.enqueueEpisodes(entry, targets)
                        } else {
                            val targets = chapters.filter { it.id in selectedIds }
                            appState.downloadManager.enqueueChapters(entry, targets)
                        }
                        appState.showMessage(
                            strings.getOrDefault("download_summary_queued", "%d queued", selectedIds.size),
                        )
                    },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(Icons.Default.Download, contentDescription = stringRes("action_download", "Download"))
                }
                IconButton(
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            episodes.filter { it.id in selectedIds }
                                .forEach { appState.downloadManager.deleteEpisodeDownload(entry, it) }
                        } else {
                            chapters.filter { it.id in selectedIds }
                                .forEach { appState.downloadManager.deleteChapterDownload(entry, it) }
                        }
                        appState.showMessage(strings.getOrDefault("action_delete", "Deleted"))
                    },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = stringRes("action_delete", "Delete"))
                }
                IconButton(
                    onClick = { showDateOverrideDialog = true },
                    enabled = selectedIds.isNotEmpty(),
                ) {
                    Icon(
                        MaterialSymbols.Rounded.CalendarMonth,
                        contentDescription = tr("desktop_change_date"),
                    )
                }
                TextButton(
                    onClick = {
                        selectMode = false
                        selectedIds = emptySet()
                    },
                ) { Text(stringRes("action_close", "Close")) }
            }
        }
    }

    if (showCategoriesDialog) {
        CategoriesDialog(appState, entry) { showCategoriesDialog = false }
    }

    if (showIntervalDialog) {
        val effectiveNextUpdate = nextUpdateMillis?.takeIf { it > 0L }
            ?: airingInfo?.nextAiringTime?.takeIf { it > System.currentTimeMillis() }
        SetIntervalDialog(
            interval = fetchInterval,
            nextUpdateMillis = effectiveNextUpdate,
            isManga = entry.mediaType == MediaType.MANGA,
            onDismissRequest = { showIntervalDialog = false },
            onValueChanged = { customDays ->
                appState.sqlDelight.setEntryFetchInterval(entry, customDays)
            },
        )
    }

    if (showTrackerDialog) {
        if (entry.mediaType == MediaType.MANGA) {
            eu.kanade.tachiyomi.ui.entries.manga.track.MangaTrackInfoDialog(appState, entry, tracks) {
                showTrackerDialog = false
            }
        } else {
            MultiTrackerDialog(appState, entry, tracks) { showTrackerDialog = false }
        }
    }

    if (showEditInfoDialog) {
        if (entry.mediaType == MediaType.MANGA) {
            eu.kanade.tachiyomi.ui.entries.manga.EditMangaDialog(appState, entry) { showEditInfoDialog = false }
        } else {
            EditInfoDialog(appState, entry) { showEditInfoDialog = false }
        }
    }

    if (showNotesDialog) {
        if (entry.mediaType == MediaType.MANGA) {
            eu.kanade.tachiyomi.ui.entries.manga.notes.MangaNotesScreen(appState, entry) { showNotesDialog = false }
        } else {
            eu.kanade.tachiyomi.ui.entries.anime.notes.AnimeNotesScreen(appState, entry) { showNotesDialog = false }
        }
    }

    if (showSourcePrefsDialog && isSourceConfigurable) {
        val prefsContext = remember { uy.kohesive.injekt.Injekt.get<android.content.Context>() }
        val srcName = remember(entry.sourceId, entry.mediaType) {
            appState.extensionManager.getSourceName(entry.mediaType, entry.sourceId)
        }
        if (entry.mediaType == MediaType.MANGA && mangaSourceInstance != null) {
            eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaSourcePreferencesScreen(
                sourceName = srcName,
                mangaSource = mangaSourceInstance,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { showSourcePrefsDialog = false },
            )
        } else if (animeSourceInstance != null) {
            eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeSourcePreferencesScreen(
                sourceName = srcName,
                animeSource = animeSourceInstance,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { showSourcePrefsDialog = false },
            )
        }
    }

    if (showPlayerPrefsDialog) {
        PlayerPrefsDialog(appState, entry) { showPlayerPrefsDialog = false }
    }

    if (showCoverDialog) {
        if (entry.mediaType == MediaType.MANGA) {
            MangaCoverDialog(appState, entry) { showCoverDialog = false }
        } else {
            CoverBackgroundDialog(appState, entry) { showCoverDialog = false }
        }
    }

    if (showCastDialog) {
        eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs(
            onDismiss = { showCastDialog = false },
            onCopyText = { text ->
                copyToClipboard(text)
                appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
            },
        )
    }

    if (showRelatedDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showRelatedDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(680.dp).heightIn(max = 560.dp),
            ) {
                val onRelatedClick: (RelatedMediaItem) -> Unit = { rel ->
                    showRelatedDialog = false
                    appState.push(DesktopRoute.Browse(initialQuery = rel.title))
                }
                if (entry.mediaType == MediaType.MANGA) {
                    eu.kanade.tachiyomi.ui.entries.manga.RelatedMangasScreen(
                        title = stringRes("pref_source_relations", "Relations"),
                        items = relatedList,
                        onItemClick = onRelatedClick,
                        onBack = { showRelatedDialog = false },
                    )
                } else {
                    eu.kanade.tachiyomi.ui.entries.anime.RelatedAnimesScreen(
                        title = stringRes("pref_source_relations", "Relations"),
                        items = relatedList,
                        onItemClick = onRelatedClick,
                        onBack = { showRelatedDialog = false },
                    )
                }
            }
        }
    }

    if (showRecommendsDialog) {
        AlertDialog(
            onDismissRequest = { showRecommendsDialog = false },
            title = { Text(stringRes("pref_source_recommendations", "Recommendations")) },
            text = {
                Column(
                    modifier = Modifier.width(420.dp).heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recommendationsList.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showRecommendsDialog = false
                                    appState.push(DesktopRoute.Browse(initialQuery = rec.title))
                                }
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemCoverBook(
                                url = rec.coverUrl,
                                contentDescription = rec.title,
                                modifier = Modifier.width(42.dp),
                            )
                            Text(
                                rec.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecommendsDialog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    if (showHosterPriorityDialog) {
        HosterPriorityEditorDialog(appState, entry.sourceId) { showHosterPriorityDialog = false }
    }

    if (showAutoDownloadDialog) {
        val currentOv = settings.perEntryAutoDownload[entry.id] ?: 0
        AlertDialog(
            onDismissRequest = { showAutoDownloadDialog = false },
            title = {
                Text(
                    if (entry.mediaType == MediaType.ANIME) {
                        stringRes("pref_download_new_episodes", "Download new episodes")
                    } else {
                        stringRes("pref_download_new", "Download new chapters")
                    },
                )
            },
            text = {
                Column {
                    listOf(
                        0 to stringRes("label_default", "Default"),
                        1 to stringRes("on", "On"),
                        -1 to stringRes("off", "Off"),
                    ).forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    appState.settingsStore.update { s ->
                                        val map = if (value == 0) {
                                            s.perEntryAutoDownload - entry.id
                                        } else {
                                            s.perEntryAutoDownload + (entry.id to value)
                                        }
                                        s.copy(perEntryAutoDownload = map)
                                    }
                                    showAutoDownloadDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = currentOv == value, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoDownloadDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    if (showSeasonSettingsDialog) {
        SeasonSettingsDialog(
            unseenOnly = seasonUnseenOnly,
            sortByTitle = seasonSortByTitle,
            sortAsc = seasonSortAsc,
            onUnseenOnlyChange = { seasonUnseenOnly = it },
            onSortByTitleChange = { seasonSortByTitle = it },
            onSortAscChange = { seasonSortAsc = it },
            onDismiss = { showSeasonSettingsDialog = false },
        )
    }

    if (duplicateMatches.isNotEmpty()) {
        val dup = duplicateMatches.first()
        val dupSource = appState.resolveEntrySourceName(dup)
        if (entry.mediaType == MediaType.MANGA) {
            DuplicateMangaDialog(
                duplicate = dup,
                sourceName = dupSource,
                onDismiss = { duplicateMatches = emptyList() },
                onShowExisting = {
                    duplicateMatches = emptyList()
                    appState.push(DesktopRoute.Detail(dup))
                },
                onMigrate = {
                    duplicateMatches = emptyList()
                    appState.push(DesktopRoute.Migration(dup))
                },
                onAddAnyway = {
                    duplicateMatches = emptyList()
                    appState.sqlDelight.setFavoriteByEntry(entry, true)
                },
            )
        } else {
            DuplicateAnimeDialog(
                duplicate = dup,
                sourceName = dupSource,
                onDismiss = { duplicateMatches = emptyList() },
                onShowExisting = {
                    duplicateMatches = emptyList()
                    appState.push(DesktopRoute.Detail(dup))
                },
                onMigrate = {
                    duplicateMatches = emptyList()
                    appState.push(DesktopRoute.Migration(dup))
                },
                onAddAnyway = {
                    duplicateMatches = emptyList()
                    appState.sqlDelight.setFavoriteByEntry(entry, true)
                },
            )
        }
    }

    if (showDeleteConfirmDialog) {
        var removeFromLibrary by remember { mutableStateOf(true) }
        var deleteDownloads by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringRes("action_remove", "Remove")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { removeFromLibrary = !removeFromLibrary },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = removeFromLibrary, onCheckedChange = { removeFromLibrary = it })
                        Text(stringRes("delete_from_library", "Remove from library"))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { deleteDownloads = !deleteDownloads },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = deleteDownloads, onCheckedChange = { deleteDownloads = it })
                        Text(stringRes("delete_downloaded", "Delete downloaded"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = removeFromLibrary || deleteDownloads,
                    onClick = {
                        if (deleteDownloads) appState.downloadManager.deleteAllDownloadsForEntry(entry)
                        if (removeFromLibrary) appState.sqlDelight.setFavoriteByEntry(entry, false)
                        showDeleteConfirmDialog = false
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    episodeOptionsTarget?.let { ep ->
        val isDownloaded = appState.downloadManager.isEpisodeDownloaded(entry, ep)
        EpisodeOptionsDialogScreen(
            episode = ep,
            isDownloaded = isDownloaded,
            onDismiss = { episodeOptionsTarget = null },
            onPlayInternally = {
                episodeOptionsTarget = null
                appState.push(DesktopRoute.Player(entry, ep, episodes))
            },
            onPlayExternally = {
                episodeOptionsTarget = null
                appState.openVideoPicker(entry, ep, episodes)
            },
            onToggleSeen = {
                episodeOptionsTarget = null
                val nextSeen = !ep.seen
                appState.sqlDelight.updateEpisodeById(ep.id, seen = nextSeen)
                if (nextSeen) appState.onEpisodeCompleted(entry, ep, episodes)
            },
            onDownloadOrDelete = {
                episodeOptionsTarget = null
                if (isDownloaded) {
                    appState.downloadManager.deleteEpisodeDownload(entry, ep)
                } else {
                    appState.downloadManager.enqueueEpisodes(entry, listOf(ep))
                }
            },
            onChangeDate = {
                episodeOptionsTarget = null
                singleDateOverrideItemId = ep.id
                showDateOverrideDialog = true
            },
        )
    }

    if (showDateOverrideDialog) {
        DateOverrideDialog(
            onApply = { dateMillis ->
                val targets = singleDateOverrideItemId?.let { setOf(it) } ?: selectedIds
                if (entry.mediaType == MediaType.ANIME) {
                    targets.forEach { appState.sqlDelight.setEpisodeDateOverride(it, dateMillis) }
                } else {
                    targets.forEach { appState.sqlDelight.setChapterDateOverride(it, dateMillis) }
                }
                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                singleDateOverrideItemId = null
                showDateOverrideDialog = false
            },
            onDismiss = {
                singleDateOverrideItemId = null
                showDateOverrideDialog = false
            },
        )
    }

    if (showCustomDownloadDialog) {
        val unseenTotal = if (entry.mediaType == MediaType.ANIME) {
            episodes.count { !it.seen }
        } else {
            chapters.count { !it.read }
        }
        CustomDownloadAmountDialog(
            mediaType = entry.mediaType,
            maxUnseen = unseenTotal,
            onConfirm = { amount ->
                if (entry.mediaType == MediaType.ANIME) {
                    val list = episodes.sortedBy { it.episodeNumber }
                        .filter { !it.seen }
                        .take(amount)
                    if (list.isNotEmpty()) {
                        appState.downloadManager.enqueueEpisodes(entry, list)
                        appState.showMessage(
                            strings.getOrDefault("download_summary_queued", "%d queued", list.size),
                        )
                    } else {
                        appState.showMessage(strings.getOrDefault("no_results_found", "No results found"))
                    }
                } else {
                    val list = chapters.sortedBy { it.chapterNumber }
                        .filter { !it.read }
                        .take(amount)
                    if (list.isNotEmpty()) {
                        appState.downloadManager.enqueueChapters(entry, list)
                        appState.showMessage(
                            strings.getOrDefault("download_summary_queued", "%d queued", list.size),
                        )
                    } else {
                        appState.showMessage(strings.getOrDefault("no_results_found", "No results found"))
                    }
                }
                showCustomDownloadDialog = false
            },
            onDismiss = { showCustomDownloadDialog = false },
        )
    }

    if (showScanlatorDialog && entry.mediaType == MediaType.MANGA && availableScanlators.isNotEmpty()) {
        ScanlatorFilterDialog(
            availableScanlators = availableScanlators,
            selectedScanlator = filterScanlator,
            onSelectScanlator = { filterScanlator = it },
            onDismiss = { showScanlatorDialog = false },
        )
    }

    if (showFilterDialog && entry.mediaType == MediaType.MANGA) {
        ChapterSettingsDialog(
            downloadedOnly = settings.downloadedOnly,
            filterDownloaded = effectiveDownloadFilter,
            filterUnread = filterUnseen,
            filterBookmarked = filterBookmarked,
            availableScanlators = availableScanlators,
            selectedScanlator = filterScanlator,
            sortMode = sortMode,
            sortAscending = sortAscending,
            displayMode = displayMode,
            onFilterDownloadedChange = { filterDownloaded = it },
            onFilterUnreadChange = { filterUnseen = it },
            onFilterBookmarkedChange = { filterBookmarked = it },
            onScanlatorChange = { filterScanlator = it },
            onResetFilters = {
                filterDownloaded = DetailTriState.OFF
                filterUnseen = DetailTriState.OFF
                filterBookmarked = DetailTriState.OFF
                filterFiller = DetailTriState.OFF
                filterScanlator = null
            },
            onSortSelected = { mode ->
                if (sortMode == mode) {
                    sortAscending = !sortAscending
                } else {
                    sortMode = mode
                }
                persistEntryDetailPrefs(nextSort = sortMode, nextAsc = sortAscending)
            },
            onDisplayModeChange = { mode ->
                displayMode = mode
                persistEntryDetailPrefs(nextDisplay = mode)
            },
            onSetAsDefault = {
                appState.settingsStore.update { cur ->
                    cur.copy(
                        detailSortMode = sortMode.name,
                        detailSortAsc = sortAscending,
                        detailDisplayMode = displayMode.name,
                    )
                }
                appState.showMessage(strings.getOrDefault("set_chapter_settings_as_default", "Set as default"))
            },
            onDismiss = { showFilterDialog = false },
        )
    } else if (showFilterDialog) {
        DetailSettingsDialog(
            mediaType = entry.mediaType,
            downloadedOnly = settings.downloadedOnly,
            filterDownloaded = effectiveDownloadFilter,
            filterUnseen = filterUnseen,
            filterBookmarked = filterBookmarked,
            filterFiller = filterFiller,
            availableScanlators = availableScanlators,
            selectedScanlator = filterScanlator,
            sortMode = sortMode,
            sortAscending = sortAscending,
            displayMode = displayMode,
            showPreviews = showEpisodePreviews,
            showSummaries = showEpisodeSummaries,
            onFilterDownloadedChange = { filterDownloaded = it },
            onFilterUnseenChange = { filterUnseen = it },
            onFilterBookmarkedChange = { filterBookmarked = it },
            onFilterFillerChange = { filterFiller = it },
            onScanlatorChange = { filterScanlator = it },
            onResetFilters = {
                filterDownloaded = DetailTriState.OFF
                filterUnseen = DetailTriState.OFF
                filterBookmarked = DetailTriState.OFF
                filterFiller = DetailTriState.OFF
                filterScanlator = null
            },
            onSortSelected = { mode ->
                if (sortMode == mode) {
                    sortAscending = !sortAscending
                } else {
                    sortMode = mode
                }
                persistEntryDetailPrefs(nextSort = sortMode, nextAsc = sortAscending)
            },
            onDisplayModeChange = { mode ->
                displayMode = mode
                persistEntryDetailPrefs(nextDisplay = mode)
            },
            onShowPreviewsChange = { showEpisodePreviews = it },
            onShowSummariesChange = { showEpisodeSummaries = it },
            onSetAsDefault = {
                appState.settingsStore.update { cur ->
                    cur.copy(
                        detailSortMode = sortMode.name,
                        detailSortAsc = sortAscending,
                        detailDisplayMode = displayMode.name,
                    )
                }
                appState.showMessage(strings.getOrDefault("set_chapter_settings_as_default", "Set as default"))
            },
            onDismiss = { showFilterDialog = false },
        )
    }
}
