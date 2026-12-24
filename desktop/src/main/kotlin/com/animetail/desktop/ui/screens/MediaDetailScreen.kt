package com.animetail.desktop.ui.screens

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

private enum class DetailSortMode {
    SOURCE,
    NUMBER,
    UPLOAD_DATE,
    ALPHABET,
}

private enum class DetailDisplayMode {
    TITLE,
    NUMBER,
}

private enum class DetailTriState {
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

private fun matchesDetailTriState(state: DetailTriState, value: Boolean): Boolean = when (state) {
    DetailTriState.OFF -> true
    DetailTriState.INCLUDE -> value
    DetailTriState.EXCLUDE -> !value
}

private sealed interface DetailEpisodeListItem {
    val key: String

    data class EpisodeEntry(val episode: EpisodeItem) : DetailEpisodeListItem {
        override val key: String = "ep_${episode.id}"
    }

    data class MissingGap(override val key: String, val count: Int) : DetailEpisodeListItem
}

private sealed interface DetailChapterListItem {
    val key: String

    data class ChapterEntry(val chapter: ChapterItem) : DetailChapterListItem {
        override val key: String = "ch_${chapter.id}"
    }

    data class MissingGap(override val key: String, val count: Int) : DetailChapterListItem
}

private fun calculateItemGap(firstNumber: Double, secondNumber: Double): Int {
    if (firstNumber < 0.0 || secondNumber < 0.0) return 0
    val higher = maxOf(firstNumber, secondNumber)
    val lower = minOf(firstNumber, secondNumber)
    return (floor(higher).toInt() - floor(lower).toInt() - 1).coerceAtLeast(0)
}

private fun formatItemNumber(number: Double): String {
    if (number < 0.0) return ""
    val asLong = number.toLong()
    return if (number == asLong.toDouble()) asLong.toString() else number.toString()
}

private fun parseDetailPrefs(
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

private fun parseDefaultSortMode(name: String): DetailSortMode =
    runCatching { DetailSortMode.valueOf(name) }.getOrDefault(DetailSortMode.SOURCE)

private fun parseDefaultDisplayMode(name: String): DetailDisplayMode =
    runCatching { DetailDisplayMode.valueOf(name) }.getOrDefault(DetailDisplayMode.TITLE)

private fun detailLocalizedStatus(status: Int, strings: DesktopStrings): String = when (status) {
    MediaStatus.ONGOING -> strings.getOrDefault("ongoing", "Ongoing")
    MediaStatus.COMPLETED -> strings.getOrDefault("completed", "Completed")
    MediaStatus.LICENSED -> strings.getOrDefault("licensed", "Licensed")
    MediaStatus.PUBLISHING_FINISHED -> strings.getOrDefault("publishing_finished", "Publishing finished")
    MediaStatus.CANCELLED -> strings.getOrDefault("cancelled", "Cancelled")
    MediaStatus.ON_HIATUS -> strings.getOrDefault("on_hiatus", "On hiatus")
    MediaStatus.UPCOMING -> strings.getOrDefault("label_upcoming", "Upcoming")
    else -> strings.getOrDefault("unknown", "Unknown")
}

private fun copyToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(appState: DesktopAppState, initialEntry: MediaEntry) {
    val strings = LocalStrings.current
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val downloadQueue by appState.downloadManager.queue.collectAsState()
    val scope = rememberCoroutineScope()
    val systemIsDark = isSystemInDarkTheme()
    val isDark = settings.themeMode.isDark(systemIsDark)

    val entry = remember(dbVersion, initialEntry.id) {
        appState.db.getEntryById(initialEntry.id) ?: initialEntry
    }
    val episodes = remember(dbVersion, entry.id) {
        if (entry.mediaType == MediaType.ANIME) appState.db.getEpisodes(entry.id) else emptyList()
    }
    val chapters = remember(dbVersion, entry.id) {
        if (entry.mediaType == MediaType.MANGA) appState.db.getChapters(entry.id) else emptyList()
    }
    val seasons = remember(dbVersion, entry.id) { appState.db.getSeasons(entry.id) }
    val tracks = remember(dbVersion, entry.id) { appState.db.getTracks(entry.id) }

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
    var filterDownloaded by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterUnseen by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterBookmarked by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterFiller by remember(entry.id) { mutableStateOf(DetailTriState.OFF) }
    var filterScanlator by remember(entry.id) { mutableStateOf<String?>(null) }

    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showTrackerDialog by remember { mutableStateOf(false) }
    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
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
        if (entry.mediaType == MediaType.ANIME) appState.db.getEntryAiringTime(entry.id) else null
    }

    val availableScanlators = remember(chapters) {
        chapters.mapNotNull { it.scanlator?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct().sorted()
    }

    fun refreshFromSource() {
        scope.launch {
            isRefreshing = true
            runCatching {
                val updated = appState.extensionManager.refreshEntryDetails(entry)
                appState.db.upsertEntry(updated)
                if (entry.mediaType == MediaType.ANIME) {
                    val eps = appState.extensionManager.fetchEpisodes(updated)
                    if (eps.isNotEmpty()) appState.db.upsertEpisodes(updated.id, eps)
                } else {
                    val chs = appState.extensionManager.fetchChapters(updated)
                    if (chs.isNotEmpty()) appState.db.upsertChapters(updated.id, chs)
                }
            }.onFailure { err ->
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
        if (settings.showCastRow && settings.tmdbApiKey.isNotBlank()) {
            val matches = appState.tmdbService.searchMulti(entry.effectiveTitle)
            val best = matches.firstOrNull()
            if (best != null) {
                castList = appState.tmdbService.fetchCredits(best.mediaType == "movie", best.id)
            }
        }
    }

    LaunchedEffect(entry.id, entry.effectiveTitle, settings.sourceRelatedAnimes, settings.sourceRelations) {
        if (settings.sourceRelatedAnimes || settings.sourceRelations) {
            relatedList = appState.aniListService.fetchRelations(entry.effectiveTitle, entry.mediaType)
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
        val existing = appState.db.getEntryAiringTime(entry.id)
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
                            appState.db.updateEntryAiringTime(entry.id, epNum, airingAtMs)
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
        val list = episodes.filter { ep ->
            val qOk = q.isEmpty() || ep.name.lowercase(Locale.ROOT).contains(q)
            val seenOk = matchesDetailTriState(filterUnseen, !ep.seen)
            val bmOk = matchesDetailTriState(filterBookmarked, ep.bookmark)
            val dlOk = matchesDetailTriState(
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
        val list = chapters.filter { ch ->
            val qOk = q.isEmpty() || ch.name.lowercase(Locale.ROOT).contains(q)
            val readOk = matchesDetailTriState(filterUnseen, !ch.read)
            val bmOk = matchesDetailTriState(filterBookmarked, ch.bookmark)
            val dlOk = matchesDetailTriState(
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
        coverUrl = entry.effectiveCoverUrl,
        enabled = settings.coverBasedTheme,
        isDark = isDark,
        amoled = settings.amoledDark,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= 840.dp
            val leftPaneWidth = (maxWidth * 0.42f).coerceIn(360.dp, 480.dp)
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
                                    .alpha(if (settings.panoramaCover) 0.40f else 0.22f),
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { appState.pop() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringRes("action_cancel", "Back"),
                                        tint = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Box {
                                    IconButton(onClick = { showDownloadMenu = true }) {
                                        Icon(
                                            Icons.Default.Download,
                                            contentDescription = stringRes("action_download", "Download"),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showDownloadMenu,
                                        onDismissRequest = { showDownloadMenu = false },
                                    ) {
                                        val dlAmountKey = if (entry.mediaType == MediaType.ANIME) {
                                            "download_amount_anime"
                                        } else {
                                            "download_amount"
                                        }
                                        val enqueueNext: (Int) -> Unit = { limit ->
                                            showDownloadMenu = false
                                            if (entry.mediaType == MediaType.ANIME) {
                                                val list = episodes.sortedBy { it.episodeNumber }
                                                    .filter { !it.seen }
                                                    .take(limit)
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
                                                val list = chapters.sortedBy { it.chapterNumber }
                                                    .filter { !it.read }
                                                    .take(limit)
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
                                        }
                                        listOf(1, 5, 10, 25).forEach { count ->
                                            DropdownMenuItem(
                                                text = { Text(pluralRes(dlAmountKey, count, count)) },
                                                onClick = { enqueueNext(count) },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (entry.mediaType == MediaType.ANIME) {
                                                        stringRes("download_unseen", "Unseen")
                                                    } else {
                                                        stringRes("download_unread", "Unread")
                                                    },
                                                )
                                            },
                                            onClick = { enqueueNext(Int.MAX_VALUE) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("all", "All")) },
                                            onClick = {
                                                showDownloadMenu = false
                                                if (entry.mediaType == MediaType.ANIME) {
                                                    appState.downloadManager.enqueueEpisodes(entry, episodes)
                                                    appState.showMessage(
                                                        strings.getOrDefault(
                                                            "download_summary_queued",
                                                            "%d queued",
                                                            episodes.size,
                                                        ),
                                                    )
                                                } else {
                                                    appState.downloadManager.enqueueChapters(entry, chapters)
                                                    appState.showMessage(
                                                        strings.getOrDefault(
                                                            "download_summary_queued",
                                                            "%d queued",
                                                            chapters.size,
                                                        ),
                                                    )
                                                }
                                            },
                                        )
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text(tr("desktop_custom_amount")) },
                                            onClick = {
                                                showDownloadMenu = false
                                                showCustomDownloadDialog = true
                                            },
                                        )
                                    }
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
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_edit_info", "Edit info")) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showEditInfoDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("custom_cover", "Custom cover")) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Image, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showCoverDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_migrate", "Migrate")) },
                                            leadingIcon = {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                appState.push(DesktopRoute.Migration(entry))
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
                                                leadingIcon = {
                                                    Icon(Icons.Default.FastForward, contentDescription = null)
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showPlayerPrefsDialog = true
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringRes("desktop_hoster_priority", "Hoster priority")) },
                                                leadingIcon = {
                                                    Icon(Icons.Default.SwapVert, contentDescription = null)
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showHosterPriorityDialog = true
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
                                                        stringRes("pref_download_new", "Auto-download") + ovLabel,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Download, contentDescription = null)
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showAutoDownloadDialog = true
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_notes", "Notes")) },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.Note, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showNotesDialog = true
                                            },
                                        )
                                        if (entry.url.startsWith("http")) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("action_open_in_browser", "Open in browser")) },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.OpenInNew,
                                                        contentDescription = null,
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    openUrlInBrowser(entry.url)
                                                },
                                            )
                                        }
                                        if (settings.putRelatedAnimesInOverflow && relatedList.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("pref_source_relations", "Relations")) },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Search, contentDescription = null)
                                                },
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
                                                leadingIcon = {
                                                    Icon(Icons.Default.FavoriteBorder, contentDescription = null)
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showRecommendsDialog = true
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_copy_to_clipboard", "Copy to clipboard")) },
                                            leadingIcon = {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                copyToClipboard(entry.url)
                                                appState.showMessage(
                                                    strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = if (settings.topAlignCover) {
                                    Alignment.Top
                                } else {
                                    Alignment.CenterVertically
                                },
                            ) {
                                ItemCoverBook(
                                    url = entry.effectiveCoverUrl,
                                    contentDescription = entry.effectiveTitle,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .clickable { showCoverDialog = true },
                                )

                                Column(modifier = Modifier.weight(1f)) {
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
                                                Icons.Default.Brush,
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
                                                Icons.Default.Schedule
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
                                    if (settings.showNextEpisodeAiringTime &&
                                        airingInfo != null &&
                                        airingInfo.nextAiringEpisode > 0 &&
                                        airingInfo.nextAiringTime > System.currentTimeMillis()
                                    ) {
                                        val diffMs = airingInfo.nextAiringTime - System.currentTimeMillis()
                                        val totalMinutes = (diffMs / 60_000L).coerceAtLeast(1L)
                                        val days = totalMinutes / (60L * 24L)
                                        val hours = (totalMinutes / 60L) % 24L
                                        val mins = totalMinutes % 60L
                                        val countdown = when {
                                            days > 0L -> "${days}d ${hours}h"
                                            hours > 0L -> "${hours}h ${mins}m"
                                            else -> "${mins}m"
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                                Text(
                                                    text = strings.getOrDefault(
                                                        "desktop_next_airing",
                                                        "Ep %1\$d in %2\$s",
                                                        airingInfo.nextAiringEpisode,
                                                        countdown,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                    if (!entry.effectiveDescription.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        val cleanedDesc = remember(
                                            entry.effectiveDescription,
                                            settings.displayImagesInDescription,
                                        ) {
                                            val raw = entry.effectiveDescription.orEmpty()
                                            if (settings.displayImagesInDescription) {
                                                raw
                                            } else {
                                                raw.replace(Regex("""<img[^>]*>""", RegexOption.IGNORE_CASE), "")
                                                    .replace(Regex("""!\[[^\]]*]\([^)]*\)"""), "")
                                                    .trim()
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { descriptionExpanded = !descriptionExpanded },
                                        ) {
                                            Text(
                                                text = cleanedDesc,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onBackground
                                                    .copy(alpha = SECONDARY_ALPHA),
                                                maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (entry.effectiveGenres.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                        Icons.Default.Favorite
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
                                            val dups = appState.db.findLibraryDuplicates(
                                                mediaType = entry.mediaType,
                                                title = entry.effectiveTitle,
                                                excludeEntryId = entry.id,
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
                                                        appState.db.setFavorite(entry.id, true)
                                                        appState.db.setEntryCategories(
                                                            entry.id,
                                                            listOf(defaultCatId),
                                                        )
                                                        if (settings.trackOnAddLibrary && tracks.isEmpty()) {
                                                            showTrackerDialog = true
                                                        }
                                                    }

                                                    defaultCatId == -1L &&
                                                        appState.db.getCategories(entry.mediaType).isNotEmpty() -> {
                                                        showCategoriesDialog = true
                                                    }

                                                    else -> {
                                                        appState.db.setFavorite(entry.id, true)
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
                                DetailActionButton(
                                    icon = Icons.AutoMirrored.Filled.Label,
                                    label = stringRes("categories", "Categories"),
                                    active = entry.categoryIds.isNotEmpty(),
                                    onClick = { showCategoriesDialog = true },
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 6.dp)
                                .clickable { showNotesDialog = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Note,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = entry.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { showNotesDialog = true }) {
                                    Text(stringRes("action_edit", "Edit"))
                                }
                            }
                        }
                    }
                }

                // Cast & Credits Carousel
                if (settings.showCastRow && castList.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = stringRes("cast_and_crew", "Cast & Crew"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(castList, key = { "${it.name}_${it.character}" }) { member ->
                                    Column(
                                        modifier = Modifier.width(88.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(64.dp),
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            if (!member.imageUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = member.imageUrl,
                                                    contentDescription = member.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = member.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (member.character.isNotBlank()) {
                                            Text(
                                                text = member.character,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Related titles (AniList relations) respecting Wave 2 settings
                if ((settings.sourceRelatedAnimes || settings.sourceRelations) &&
                    !settings.putRelatedAnimesInOverflow &&
                    relatedList.isNotEmpty()
                ) {
                    item {
                        val rowCap = settings.previewsRowCount.coerceIn(1, 24)
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { relatedExpanded = !relatedExpanded }
                                    .padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringRes("related_mangas_more", "Related"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (settings.showHomeOnRelatedAnimes) {
                                        IconButton(
                                            onClick = { appState.push(DesktopRoute.Home) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Home,
                                                contentDescription = stringRes("label_home", "Home"),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (relatedExpanded) {
                                            Icons.Default.ExpandLess
                                        } else {
                                            Icons.Default.ExpandMore
                                        },
                                        contentDescription = null,
                                    )
                                }
                            }
                            if (relatedExpanded) {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(
                                        relatedList.take(rowCap),
                                        key = { "${it.id}_${it.relationLabel}" },
                                    ) { rel ->
                                        Column(
                                            modifier = Modifier
                                                .width(104.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    appState.push(DesktopRoute.Browse(initialQuery = rel.title))
                                                }
                                                .padding(2.dp),
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                ItemCoverBook(
                                                    url = rel.coverUrl,
                                                    contentDescription = rel.title,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                if (rel.relationLabel.isNotBlank()) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                                            alpha = 0.92f,
                                                        ),
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                                                    ) {
                                                        Text(
                                                            text = rel.relationLabel,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = rel.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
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
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            Text(
                                text = stringRes("pref_source_recommendations", "Recommendations"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(
                                    recommendationsList.take(rowCap),
                                    key = { "rec_${it.id}_${it.title}" },
                                ) { rec ->
                                    Column(
                                        modifier = Modifier
                                            .width(104.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                appState.push(DesktopRoute.Browse(initialQuery = rec.title))
                                            }
                                            .padding(2.dp),
                                    ) {
                                        ItemCoverBook(
                                            url = rec.coverUrl,
                                            contentDescription = rec.title,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = rec.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Seasons grid if applicable
                if (entry.fetchType.equals("SEASONS", ignoreCase = true) || seasons.isNotEmpty()) {
                    val displayedSeasons = seasons
                        .filter { !seasonUnseenOnly || it.unreadOrUnseenCount > 0 }
                        .let { list ->
                            val sorted = if (seasonSortByTitle) {
                                list.sortedBy { it.effectiveTitle.lowercase(Locale.ROOT) }
                            } else {
                                list.sortedBy { it.seasonNumber }
                            }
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
                                        MediaPosterCard(
                                            title = season.effectiveTitle,
                                            thumbnailUrl = season.effectiveCoverUrl,
                                            mediaType = season.mediaType,
                                            badgeCount = season.unreadOrUnseenCount,
                                            width = 136.dp,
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
                                OutlinedTextField(
                                    value = filterQuery,
                                    onValueChange = { filterQuery = it },
                                    placeholder = { Text("${stringRes("action_search", "Search")}…") },
                                    singleLine = true,
                                    modifier = Modifier.width(200.dp),
                                )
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
                                        appState.db.setEpisodeSeen(ep.id, nextSeen)
                                        if (nextSeen && settings.markDuplicateSeenEpisodeSeen && ep.episodeNumber >= 0.0) {
                                            episodes.filter { it.id != ep.id && it.episodeNumber == ep.episodeNumber }
                                                .forEach { appState.db.setEpisodeSeen(it.id, true) }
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
                                        targets.forEach { appState.db.setEpisodeSeen(it.id, true) }
                                        val label = strings.getOrDefault(
                                            "desktop_mark_previous_seen",
                                            "Marked previous",
                                        )
                                        appState.showMessage("$label (${targets.size})")
                                    },
                                    onToggleBookmark = { appState.db.setEpisodeBookmark(ep.id, !ep.bookmark) },
                                    onToggleFiller = { appState.db.setEpisodeFillermark(ep.id, !ep.fillermark) },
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
                                val isDownloaded = remember(ch.id, downloadQueue.size) {
                                    appState.downloadManager.isChapterDownloaded(entry, ch)
                                }
                                ChapterRow(
                                    chapter = ch,
                                    settings = settings,
                                    displayMode = displayMode,
                                    selectMode = selectMode,
                                    selected = isSelected,
                                    isDownloaded = isDownloaded,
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
                                        appState.db.setChapterRead(ch.id, nextRead)
                                        if (nextRead && settings.markDuplicateReadChapterRead && ch.chapterNumber >= 0.0) {
                                            chapters.filter { it.id != ch.id && it.chapterNumber == ch.chapterNumber }
                                                .forEach { appState.db.setChapterRead(it.id, true) }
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
                                        targets.forEach { appState.db.setChapterRead(it.id, true) }
                                        val label = strings.getOrDefault(
                                            "desktop_mark_previous_read",
                                            "Marked previous",
                                        )
                                        appState.showMessage("$label (${targets.size})")
                                    },
                                    onToggleBookmark = { appState.db.setChapterBookmark(ch.id, !ch.bookmark) },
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
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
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
                    onClick = {
                        if (entry.mediaType == MediaType.ANIME) {
                            val next = episodes.sortedBy { it.episodeNumber }.firstOrNull { !it.seen }
                                ?: episodes.firstOrNull()
                            if (next != null) appState.openPlayer(entry, next, episodes)
                        } else {
                            val next = chapters.sortedBy { it.chapterNumber }.firstOrNull { !it.read }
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
            AnimatedVisibility(
                visible = selectMode,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${selectedIds.size}",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        IconButton(onClick = { selectedIds = visibleItemIds.toSet() }) {
                            Icon(
                                Icons.Default.SelectAll,
                                contentDescription = stringRes("action_select_all", "Select all"),
                            )
                        }
                        IconButton(
                            onClick = {
                                selectedIds = visibleItemIds.filterNot { it in selectedIds }.toSet()
                            },
                        ) {
                            Icon(
                                Icons.Default.CheckBox,
                                contentDescription = stringRes("action_select_inverse", "Select inverse"),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                if (entry.mediaType == MediaType.ANIME) {
                                    val targets = episodes.filter { it.id in selectedIds }
                                    val mark = targets.any { !it.bookmark }
                                    targets.forEach { appState.db.setEpisodeBookmark(it.id, mark) }
                                } else {
                                    val targets = chapters.filter { it.id in selectedIds }
                                    val mark = targets.any { !it.bookmark }
                                    targets.forEach { appState.db.setChapterBookmark(it.id, mark) }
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
                                    targets.forEach { appState.db.setEpisodeFillermark(it.id, mark) }
                                },
                                enabled = selectedIds.isNotEmpty(),
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = stringRes("filler", "Filler"))
                            }
                        }
                        IconButton(
                            onClick = {
                                if (entry.mediaType == MediaType.ANIME) {
                                    val targets = episodes.filter { it.id in selectedIds }
                                    val mark = targets.any { !it.seen }
                                    targets.forEach { appState.db.setEpisodeSeen(it.id, mark) }
                                } else {
                                    val targets = chapters.filter { it.id in selectedIds }
                                    val mark = targets.any { !it.read }
                                    targets.forEach { appState.db.setChapterRead(it.id, mark) }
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
                                        .forEach { appState.db.setEpisodeSeen(it.id, true) }
                                } else {
                                    val maxNum = chapters.filter { it.id in selectedIds }
                                        .maxOfOrNull { it.chapterNumber } ?: return@IconButton
                                    chapters.filter { it.chapterNumber <= maxNum }
                                        .forEach { appState.db.setChapterRead(it.id, true) }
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
                                            CastSessionManager.enqueue(queueItems, replace = true)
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
                                Icons.Default.CalendarMonth,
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
        }
    }

    if (showCategoriesDialog) {
        CategoriesDialog(appState, entry) { showCategoriesDialog = false }
    }

    if (showTrackerDialog) {
        MultiTrackerDialog(appState, entry, tracks) { showTrackerDialog = false }
    }

    if (showEditInfoDialog) {
        EditInfoDialog(appState, entry) { showEditInfoDialog = false }
    }

    if (showNotesDialog) {
        EditNotesDialog(appState, entry) { showNotesDialog = false }
    }

    if (showPlayerPrefsDialog) {
        PlayerPrefsDialog(appState, entry) { showPlayerPrefsDialog = false }
    }

    if (showCoverDialog) {
        CoverBackgroundDialog(appState, entry) { showCoverDialog = false }
    }

    if (showCastDialog) {
        CastPickerAndQueueDialog(
            onDismiss = { showCastDialog = false },
            onCopyText = { text ->
                copyToClipboard(text)
                appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
            },
        )
    }

    if (showRelatedDialog) {
        AlertDialog(
            onDismissRequest = { showRelatedDialog = false },
            title = { Text(stringRes("pref_source_relations", "Relations")) },
            text = {
                Column(
                    modifier = Modifier.width(420.dp).heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    relatedList.forEach { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showRelatedDialog = false
                                    appState.push(DesktopRoute.Browse(initialQuery = rel.title))
                                }
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemCoverBook(url = rel.coverUrl, contentDescription = rel.title, modifier = Modifier.width(42.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rel.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                if (rel.relationLabel.isNotBlank()) {
                                    Text(rel.relationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRelatedDialog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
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
                            ItemCoverBook(url = rec.coverUrl, contentDescription = rec.title, modifier = Modifier.width(42.dp))
                            Text(rec.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, modifier = Modifier.weight(1f))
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
            title = { Text(stringRes("pref_download_new", "Auto-download")) },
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
        AlertDialog(
            onDismissRequest = { showSeasonSettingsDialog = false },
            title = { Text(stringRes("desktop_season_settings", "Season settings")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { seasonUnseenOnly = !seasonUnseenOnly },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = seasonUnseenOnly, onCheckedChange = { seasonUnseenOnly = it })
                        Text(stringRes("action_filter_unseen", "Unseen only"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !seasonSortByTitle,
                            onClick = { seasonSortByTitle = false },
                            label = { Text(stringRes("desktop_sort_number", "By number")) },
                        )
                        FilterChip(
                            selected = seasonSortByTitle,
                            onClick = { seasonSortByTitle = true },
                            label = { Text(stringRes("desktop_sort_alphabet", "Alphabetical")) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { seasonSortAsc = !seasonSortAsc },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = seasonSortAsc, onCheckedChange = { seasonSortAsc = it })
                        Text(stringRes("action_sort", "Ascending"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSeasonSettingsDialog = false }) {
                    Text(stringRes("action_ok", "OK"))
                }
            },
        )
    }

    if (duplicateMatches.isNotEmpty()) {
        val dup = duplicateMatches.first()
        val dupSource = appState.resolveEntrySourceName(dup)
        AlertDialog(
            onDismissRequest = { duplicateMatches = emptyList() },
            title = { Text(stringRes("desktop_already_in_library", "Already in library")) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ItemCoverBook(
                        url = dup.effectiveCoverUrl,
                        contentDescription = dup.effectiveTitle,
                        modifier = Modifier.width(56.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(dup.effectiveTitle, fontWeight = FontWeight.Bold)
                        Text(
                            "$dupSource · ${dup.totalCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            duplicateMatches = emptyList()
                            appState.push(DesktopRoute.Detail(dup))
                        },
                    ) {
                        Text(
                            if (dup.mediaType == MediaType.ANIME) {
                                stringRes("action_show_anime", "Show anime")
                            } else {
                                stringRes("action_show_manga", "Show manga")
                            },
                        )
                    }
                    TextButton(
                        onClick = {
                            duplicateMatches = emptyList()
                            appState.push(DesktopRoute.Migration(dup))
                        },
                    ) { Text(stringRes("label_migration", "Migrate")) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        duplicateMatches = emptyList()
                        appState.db.setFavorite(entry.id, true)
                    },
                ) { Text(stringRes("desktop_add_anyway", "Add anyway")) }
            },
        )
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
                        if (removeFromLibrary) appState.db.setFavorite(entry.id, false)
                        showDeleteConfirmDialog = false
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    episodeOptionsTarget?.let { ep ->
        val isDownloaded = appState.downloadManager.isEpisodeDownloaded(entry, ep)
        AlertDialog(
            onDismissRequest = { episodeOptionsTarget = null },
            title = { Text(ep.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            episodeOptionsTarget = null
                            appState.push(DesktopRoute.Player(entry, ep, episodes))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringRes("action_play_internally", "Play internally"))
                        }
                    }
                    TextButton(
                        onClick = {
                            episodeOptionsTarget = null
                            appState.openVideoPicker(entry, ep, episodes)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringRes("action_play_externally", "Play externally"))
                        }
                    }
                    TextButton(
                        onClick = {
                            episodeOptionsTarget = null
                            val nextSeen = !ep.seen
                            appState.db.setEpisodeSeen(ep.id, nextSeen)
                            if (nextSeen) appState.onEpisodeCompleted(entry, ep, episodes)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                if (ep.seen) {
                                    stringRes("action_mark_as_unseen", "Mark as unseen")
                                } else {
                                    stringRes("action_mark_as_seen", "Mark as seen")
                                },
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            episodeOptionsTarget = null
                            if (isDownloaded) {
                                appState.downloadManager.deleteEpisodeDownload(entry, ep)
                            } else {
                                appState.downloadManager.enqueueEpisodes(entry, listOf(ep))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isDownloaded) Icons.Default.Delete else Icons.Default.Download,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                if (isDownloaded) {
                                    stringRes("action_delete", "Delete download")
                                } else {
                                    stringRes("action_download", "Download")
                                },
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            episodeOptionsTarget = null
                            singleDateOverrideItemId = ep.id
                            showDateOverrideDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(tr("desktop_change_date"))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { episodeOptionsTarget = null }) {
                    Text(stringRes("action_cancel", "Close"))
                }
            },
        )
    }

    if (showDateOverrideDialog) {
        DateOverrideDialog(
            onApply = { dateMillis ->
                val targets = singleDateOverrideItemId?.let { setOf(it) } ?: selectedIds
                if (entry.mediaType == MediaType.ANIME) {
                    targets.forEach { appState.db.setEpisodeDateOverride(it, dateMillis) }
                } else {
                    targets.forEach { appState.db.setChapterDateOverride(it, dateMillis) }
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

    if (showFilterDialog) {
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

@Composable
private fun MissingItemGapRow(
    count: Int,
    mediaType: MediaType,
) {
    val label = if (mediaType == MediaType.ANIME) {
        pluralRes("missing_items", count, count)
    } else {
        pluralRes("missing_chapters", count, count)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(SECONDARY_ALPHA),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DetailActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA)
    }
    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: EpisodeItem,
    settings: AppSettings,
    displayMode: DetailDisplayMode,
    showPreview: Boolean,
    showSummary: Boolean,
    selectMode: Boolean,
    selected: Boolean,
    isDownloaded: Boolean,
    fileSizeBytes: Long = 0L,
    task: DownloadTask?,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSeen: () -> Unit,
    onCast: () -> Unit = {},
    onOpenOptions: () -> Unit = {},
    onMarkPreviousSeen: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleFiller: () -> Unit,
    onDownloadAction: () -> Unit,
    onChangeDate: () -> Unit,
) {
    val strings = LocalStrings.current
    val effectiveDate = if (episode.dateUploadOverride > 0L) episode.dateUploadOverride else episode.dateUpload
    val dateLabel = if (effectiveDate > 0L) formatRelativeDate(effectiveDate, settings) else ""
    val textAlpha = if (episode.seen) DISABLED_ALPHA else 1f
    val subtitleAlpha = if (episode.seen) DISABLED_ALPHA else SECONDARY_ALPHA
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val displayTitle = remember(episode, displayMode, strings) {
        if (displayMode == DetailDisplayMode.NUMBER && episode.episodeNumber >= 0.0) {
            strings.getOrDefault(
                "display_mode_episode",
                "Episode %s",
                formatItemNumber(episode.episodeNumber),
            )
        } else {
            episode.name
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
            .pointerInput(episode.id) {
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
                onClick = onPlay,
                onLongClick = onLongClick,
            )
            .padding(start = 16.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectMode) {
            Checkbox(checked = selected, onCheckedChange = { onPlay() })
            Spacer(Modifier.width(8.dp))
        }
        if (showPreview && !episode.previewUrl.isNullOrBlank()) {
            AsyncImage(
                model = episode.previewUrl,
                contentDescription = displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(width = 88.dp, height = 50.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!episode.seen) {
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
                if (episode.fillermark) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(end = 4.dp).size(12.dp),
                    )
                    Text(
                        text = stringRes("filler", "Filler"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = subtitleAlpha),
                    )
                }
                if (episode.lastSecondSeen > 0 && !episode.seen) {
                    if (dateLabel.isNotBlank()) {
                        DotSeparatorText(color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA))
                    }
                    val dur = if (episode.totalSeconds > 0) " / ${formatDuration(episode.totalSeconds)}" else ""
                    Text(
                        text = "${formatDuration(episode.lastSecondSeen)}$dur",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
                    )
                }
                if (!episode.scanlator.isNullOrBlank()) {
                    if (dateLabel.isNotBlank() || (episode.lastSecondSeen > 0 && !episode.seen)) {
                        DotSeparatorText(color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA))
                    }
                    Text(
                        text = episode.scanlator.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = subtitleAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showSummary && !episode.summary.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = episode.summary.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = subtitleAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (episode.bookmark) {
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
            listOf(settings.episodeSwipeStart, settings.episodeSwipeEnd)
                .filter { it != SwipeAction.DISABLED }
                .distinct()
                .forEach { swipe ->
                    val (icon, action) = when (swipe) {
                        SwipeAction.TOGGLE_SEEN -> (if (episode.seen) Icons.Default.RemoveDone else Icons.Default.CheckCircle) to onToggleSeen
                        SwipeAction.TOGGLE_BOOKMARK -> (if (episode.bookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder) to onToggleBookmark
                        SwipeAction.DOWNLOAD -> Icons.Default.Download to onDownloadAction
                        SwipeAction.DELETE -> Icons.Default.Delete to onDownloadAction
                        SwipeAction.FILLER -> Icons.Default.Warning to onToggleFiller
                        SwipeAction.CAST -> Icons.Default.Cast to onCast
                        SwipeAction.DISABLED -> Icons.Default.Check to {}
                    }
                    IconButton(onClick = action, modifier = Modifier.size(30.dp)) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            if (episode.seen) {
                                stringRes("action_mark_as_unseen", "Mark as unwatched")
                            } else {
                                stringRes("action_mark_as_seen", "Mark as watched")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (episode.seen) Icons.Default.RemoveDone else Icons.Default.CheckCircle,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleSeen()
                    },
                )
                DropdownMenuItem(
                    text = { Text(tr("desktop_mark_previous_seen")) },
                    leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onMarkPreviousSeen()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (episode.bookmark) {
                                stringRes("action_remove_bookmark_episode", "Unbookmark episode")
                            } else {
                                stringRes("action_bookmark_episode", "Bookmark episode")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (episode.bookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleBookmark()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (episode.fillermark) {
                                stringRes("action_remove_fillermark_episode", "Unfillermark episode")
                            } else {
                                stringRes("action_fillermark_episode", "Fillermark episode")
                            },
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onToggleFiller()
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
                DropdownMenuItem(
                    text = { Text(stringRes("action_settings", "Episode options")) },
                    leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onOpenOptions()
                    },
                )
            }
        }
    }
}

@Composable
private fun ChapterRow(
    chapter: ChapterItem,
    settings: AppSettings,
    displayMode: DetailDisplayMode,
    selectMode: Boolean,
    selected: Boolean,
    isDownloaded: Boolean,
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

@Composable
private fun DownloadStatusIcon(
    isDownloaded: Boolean,
    task: DownloadTask?,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick) {
            when {
                isDownloaded -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = stringRes("label_downloaded", "Downloaded"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )

                task != null && task.status == DownloadStatus.DOWNLOADING -> Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { task.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                    )
                }

                task != null && task.status == DownloadStatus.QUEUED -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )

                else -> Icon(
                    Icons.Default.Download,
                    contentDescription = stringRes("action_download", "Download"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = SECONDARY_ALPHA),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoriesDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
    val categories = remember(entry.mediaType) { appState.db.getCategories(entry.mediaType) }
    var selected by remember { mutableStateOf(entry.categoryIds.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("categories", "Categories")) },
        text = {
            if (categories.isEmpty()) {
                Text(stringRes("no_results_found", "No categories"))
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    categories.forEach { cat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (cat.id in selected) selected - cat.id else selected + cat.id
                                }
                                .padding(vertical = 4.dp),
                        ) {
                            Checkbox(
                                checked = cat.id in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + cat.id else selected - cat.id
                                },
                            )
                            Text(cat.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    appState.db.setEntryCategories(entry.id, selected.toList())
                    if (!entry.favorite && selected.isNotEmpty()) {
                        appState.db.setFavorite(entry.id, true)
                    }
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) } },
    )
}

@Composable
private fun MultiTrackerDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    existingTracks: List<TrackItem>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val supportedTrackers = remember(entry.mediaType) {
        appState.trackerManager.trackers.filter {
            if (entry.mediaType == MediaType.ANIME) it.supportsAnime else it.supportsManga
        }
    }
    val loggedInTrackers = remember(supportedTrackers, existingTracks) {
        supportedTrackers.filter { it.isLoggedIn() || existingTracks.any { t -> t.trackerId == it.id } }
    }

    var searchTracker by remember { mutableStateOf<DesktopTracker?>(null) }
    var statusDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var progressDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var scoreDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var dateDialogTarget by remember { mutableStateOf<Triple<DesktopTracker, TrackItem, Boolean>?>(null) }

    fun saveAndSync(tracker: DesktopTracker, updated: TrackItem) {
        appState.db.upsertTrack(updated)
        if (tracker.isLoggedIn()) {
            scope.launch {
                val ok = tracker.syncProgress(
                    mediaType = entry.mediaType,
                    remoteId = updated.remoteId,
                    progress = updated.progress.toInt(),
                    status = updated.status,
                    score = updated.score,
                )
                appState.showMessage(
                    if (ok) {
                        strings.getOrDefault("desktop_tracker_synced", "%s synced", tracker.name)
                    } else {
                        strings.getOrDefault(
                            "desktop_tracker_saved_local",
                            "Saved locally (%s did not respond)",
                            tracker.name,
                        )
                    },
                )
            }
        }
    }

    fun removeTrack(tracker: DesktopTracker, track: TrackItem) {
        appState.db.deleteTrack(entry.id, tracker.id)
        if (tracker.isLoggedIn()) {
            scope.launch {
                tracker.removeRemote(entry.mediaType, track.remoteId)
            }
        }
        appState.showMessage(
            strings.getOrDefault("desktop_tracker_removed", "Tracking removed from %s", tracker.name),
        )
    }

    val activeSearchTracker = searchTracker
    if (activeSearchTracker != null) {
        TrackerSearchDialog(
            tracker = activeSearchTracker,
            entry = entry,
            onBack = { searchTracker = null },
            onDismiss = onDismiss,
            onSelect = { item ->
                appState.db.upsertTrack(
                    TrackItem(
                        mediaType = entry.mediaType,
                        entryId = entry.id,
                        trackerId = activeSearchTracker.id,
                        remoteId = item.remoteId,
                        title = item.title,
                        totalCount = item.totalCount,
                        status = 1L,
                        remoteUrl = item.siteUrl,
                    ),
                )
                searchTracker = null
                appState.showMessage(
                    strings.getOrDefault(
                        "desktop_tracker_linked",
                        "Linked on %1\$s: %2\$s",
                        activeSearchTracker.name,
                        item.title,
                    ),
                )
            },
        )
    } else {
        androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.width(520.dp).heightIn(max = 620.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        if (loggedInTrackers.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringRes("desktop_no_trackers_connected", "No trackers connected"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringRes(
                                        "desktop_no_trackers_connected_desc",
                                        "Connect AniList, MyAnimeList, Kitsu or another service to sync your progress.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = {
                                        onDismiss()
                                        appState.push(DesktopRoute.Settings("TRACKERS"))
                                    },
                                ) {
                                    Text(stringRes("pref_category_tracking", "Tracking"))
                                }
                                Spacer(Modifier.height(4.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    supportedTrackers.forEach { tracker ->
                                        TrackerLogoSquare(
                                            tracker = tracker,
                                            size = 36.dp,
                                            onClick = {
                                                onDismiss()
                                                appState.push(DesktopRoute.Settings("TRACKERS"))
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            loggedInTrackers.forEach { tracker ->
                                val linked = existingTracks.firstOrNull { it.trackerId == tracker.id }
                                if (linked != null) {
                                    AndroidStyleTrackInfoItem(
                                        tracker = tracker,
                                        track = linked,
                                        mediaType = entry.mediaType,
                                        onStatusClick = { statusDialogTarget = tracker to linked },
                                        onProgressClick = { progressDialogTarget = tracker to linked },
                                        onScoreClick = { scoreDialogTarget = tracker to linked },
                                        onStartDateClick = { dateDialogTarget = Triple(tracker, linked, true) },
                                        onFinishDateClick = { dateDialogTarget = Triple(tracker, linked, false) },
                                        onTogglePrivate = {
                                            saveAndSync(tracker, linked.copy(isPrivate = !linked.isPrivate))
                                        },
                                        onNewSearch = { searchTracker = tracker },
                                        onOpenInBrowser = {
                                            if (linked.remoteUrl.isNotBlank()) openUrlInBrowser(linked.remoteUrl)
                                        },
                                        onCopyLink = {
                                            if (linked.remoteUrl.isNotBlank()) {
                                                copyToClipboard(linked.remoteUrl)
                                                appState.showMessage(
                                                    strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                                )
                                            }
                                        },
                                        onRemove = { removeTrack(tracker, linked) },
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackerLogoSquare(
                                            tracker = tracker,
                                            onClick = { searchTracker = tracker },
                                        )
                                        TextButton(
                                            onClick = { searchTracker = tracker },
                                            modifier = Modifier.padding(start = 16.dp).weight(1f),
                                        ) {
                                            Text(stringRes("action_add", "Add tracking"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (loggedInTrackers.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    appState.push(DesktopRoute.Settings("TRACKERS"))
                                },
                            ) {
                                Text(stringRes("pref_category_tracking", "Tracking"))
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
                    }
                }
            }
        }
    }

    statusDialogTarget?.let { (tracker, track) ->
        val statuses = remember(tracker.id, entry.mediaType) { tracker.statusLabels(entry.mediaType) }
        var selection by remember(track.id) { mutableStateOf(track.status) }
        AlertDialog(
            onDismissRequest = { statusDialogTarget = null },
            title = { Text(stringRes("status", "Status")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    statuses.forEach { (id, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selection = id }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                        ) {
                            RadioButton(selected = selection == id, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { statusDialogTarget = null }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        saveAndSync(tracker, track.copy(status = selection))
                        statusDialogTarget = null
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    progressDialogTarget?.let { (tracker, track) ->
        val label = if (entry.mediaType == MediaType.ANIME) {
            stringRes("episodes", "Episodes")
        } else {
            stringRes("chapters", "Chapters")
        }
        var progressText by remember(track.id) { mutableStateOf(track.progress.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { progressDialogTarget = null },
            title = { Text(label) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = ((progressText.toIntOrNull() ?: 0) - 1).coerceAtLeast(0)
                            progressText = next.toString()
                        },
                    ) { Text("−") }
                    OutlinedTextField(
                        value = progressText,
                        onValueChange = { progressText = it.filter { c -> c.isDigit() } },
                        label = { Text("$label / ${if (track.totalCount > 0) track.totalCount else "?"}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val max = if (track.totalCount > 0) track.totalCount.toInt() else Int.MAX_VALUE
                            val next = ((progressText.toIntOrNull() ?: 0) + 1).coerceAtMost(max)
                            progressText = next.toString()
                        },
                    ) { Text("+") }
                }
            },
            dismissButton = {
                TextButton(onClick = { progressDialogTarget = null }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val next = (progressText.toDoubleOrNull() ?: track.progress).coerceAtLeast(0.0)
                        saveAndSync(tracker, track.copy(progress = next))
                        progressDialogTarget = null
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    scoreDialogTarget?.let { (tracker, track) ->
        var score by remember(track.id) { mutableStateOf(track.score.toFloat()) }
        AlertDialog(
            onDismissRequest = { scoreDialogTarget = null },
            title = { Text(stringRes("score", "Score")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (score <= 0f) "-" else "${"%.1f".format(score)} / 10",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Slider(
                        value = score,
                        onValueChange = { score = it },
                        valueRange = 0f..10f,
                        steps = 19,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { scoreDialogTarget = null }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        saveAndSync(tracker, track.copy(score = score.toDouble()))
                        scoreDialogTarget = null
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    dateDialogTarget?.let { (tracker, track, isStart) ->
        val currentMs = if (isStart) track.startDate else track.finishDate
        val formatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false } }
        var dateText by remember(track.id, isStart) {
            mutableStateOf(if (currentMs > 0L) formatter.format(Date(currentMs)) else "")
        }
        var parseError by remember(track.id, isStart) { mutableStateOf(false) }
        val title = if (isStart) {
            stringRes("track_started_reading_date", "Start date")
        } else {
            stringRes("track_finished_reading_date", "Finish date")
        }
        AlertDialog(
            onDismissRequest = { dateDialogTarget = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = {
                            dateText = it
                            parseError = false
                        },
                        label = { Text(stringRes("desktop_date_hint_iso", "YYYY-MM-DD")) },
                        isError = parseError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                dateText = formatter.format(Date())
                                parseError = false
                            },
                        ) { Text(stringRes("relative_time_today", "Today")) }
                        TextButton(
                            onClick = {
                                val updated = if (isStart) {
                                    track.copy(startDate = 0L)
                                } else {
                                    track.copy(finishDate = 0L)
                                }
                                saveAndSync(tracker, updated)
                                dateDialogTarget = null
                            },
                        ) { Text(stringRes("action_reset", "Reset")) }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { dateDialogTarget = null }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = dateText.trim()
                        val parsedMs = if (trimmed.isEmpty()) {
                            0L
                        } else {
                            runCatching { formatter.parse(trimmed)?.time }.getOrNull()
                        }
                        if (parsedMs == null) {
                            parseError = true
                        } else {
                            val updated = if (isStart) {
                                track.copy(startDate = parsedMs)
                            } else {
                                track.copy(finishDate = parsedMs)
                            }
                            saveAndSync(tracker, updated)
                            dateDialogTarget = null
                        }
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }
}

@Composable
private fun AndroidStyleTrackInfoItem(
    tracker: DesktopTracker,
    track: TrackItem,
    mediaType: MediaType,
    onStatusClick: () -> Unit,
    onProgressClick: () -> Unit,
    onScoreClick: () -> Unit,
    onStartDateClick: () -> Unit,
    onFinishDateClick: () -> Unit,
    onTogglePrivate: () -> Unit,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onRemove: () -> Unit,
) {
    val strings = LocalStrings.current
    val statuses = remember(tracker.id, mediaType) { tracker.statusLabels(mediaType) }
    val statusText = statuses.firstOrNull { it.first == track.status }?.second
        ?: stringRes("desktop_watching_fallback", "In progress")
    val progressText = if (track.totalCount > 0) {
        "${track.progress.toInt()} / ${track.totalCount}"
    } else {
        track.progress.toInt().toString()
    }
    val scoreText = if (track.score > 0.0) {
        if (track.score % 1.0 == 0.0) "${track.score.toInt()}/10" else "${"%.1f".format(track.score)}/10"
    } else {
        null
    }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT) }
    val startDateText = if (track.startDate > 0L) dateFormat.format(Date(track.startDate)) else null
    val finishDateText = if (track.finishDate > 0L) dateFormat.format(Date(track.finishDate)) else null
    var menuExpanded by remember { mutableStateOf(false) }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TrackerLogoSquare(
                tracker = tracker,
                isPrivate = track.isPrivate,
                onClick = if (track.remoteUrl.isNotBlank()) onOpenInBrowser else onNewSearch,
            )
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .weight(1f)
                    .clickable(onClick = onNewSearch)
                    .padding(start = 16.dp, end = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            VerticalDivider(modifier = Modifier.height(32.dp))
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringRes("action_menu_overflow_description", "More options"),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (track.remoteUrl.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text(stringRes("action_open_in_browser", "Open in browser")) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenInBrowser()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_copy_to_clipboard", "Copy to clipboard")) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCopyLink()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringRes("action_search", "Search")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNewSearch()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (track.isPrivate) {
                                    stringRes("action_toggle_private_off", "Track publicly")
                                } else {
                                    stringRes("action_toggle_private_on", "Track privately")
                                },
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (track.isPrivate) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePrivate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringRes("action_delete", "Delete")) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRemove()
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    TrackDetailsCell(
                        text = statusText,
                        onClick = onStatusClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = progressText,
                        onClick = onProgressClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = scoreText,
                        placeholder = stringRes("score", "Score"),
                        onClick = onScoreClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    TrackDetailsCell(
                        text = startDateText,
                        placeholder = stringRes("track_started_reading_date", "Start date"),
                        onClick = onStartDateClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = finishDateText,
                        placeholder = stringRes("track_finished_reading_date", "Finish date"),
                        onClick = onFinishDateClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackDetailsCell(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .fillMaxHeight()
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text ?: placeholder,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (text == null) 0.5f else 1f),
        )
    }
}

@Composable
private fun TrackerLogoSquare(
    tracker: DesktopTracker,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    isPrivate: Boolean = false,
) {
    val (bg, code) = trackerBrandStyle(tracker.id, tracker.name)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = code,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (code.length >= 4) {
                10.sp
            } else if (size <= 36.dp) {
                11.sp
            } else {
                14.sp
            },
            maxLines = 1,
        )
        if (isPrivate) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = stringRes("action_toggle_private_on", "Track privately"),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

private fun trackerBrandStyle(trackerId: Long, fallbackName: String): Pair<Color, String> = when (trackerId) {
    TrackerIds.ANILIST -> Color(0xFF02A9FF) to "AL"
    TrackerIds.MY_ANIME_LIST -> Color(0xFF2E51A2) to "MAL"
    TrackerIds.KITSU -> Color(0xFF332532) to "K"
    TrackerIds.SHIKIMORI -> Color(0xFF282A2F) to "SH"
    TrackerIds.BANGUMI -> Color(0xFFF09199) to "BGM"
    TrackerIds.KOMGA -> Color(0xFF005ED3) to "KM"
    TrackerIds.MANGA_UPDATES -> Color(0xFF1A1A1A) to "MU"
    TrackerIds.KAVITA -> Color(0xFF4AC694) to "KV"
    TrackerIds.SUWAYOMI -> Color(0xFF1976D2) to "SW"
    TrackerIds.HIKKA -> Color(0xFF1E1E2E) to "HK"
    TrackerIds.COMICK -> Color(0xFF3B82F6) to "CK"
    TrackerIds.MANGA_BAKA -> Color(0xFFE11D48) to "MB"
    TrackerIds.SIMKL -> Color(0xFF141414) to "SK"
    TrackerIds.JELLYFIN -> Color(0xFF00A4DC) to "JF"
    TrackerIds.TMDB -> Color(0xFF01B4E4) to "TMDB"
    TrackerIds.TRAKT -> Color(0xFFED1C24) to "TK"
    else -> Color(0xFF455A64) to fallbackName.take(2).uppercase(Locale.ROOT)
}

@Composable
private fun TrackerSearchDialog(
    tracker: DesktopTracker,
    entry: MediaEntry,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (TrackerSearchResult) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember(tracker.id) { mutableStateOf(entry.effectiveTitle) }
    var results by remember(tracker.id) { mutableStateOf<List<TrackerSearchResult>>(emptyList()) }
    var searching by remember(tracker.id) { mutableStateOf(false) }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            searching = true
            results = runCatching {
                tracker.search(entry.mediaType, q)
            }.getOrDefault(emptyList())
            searching = false
        }
    }

    LaunchedEffect(tracker.id) {
        if (tracker.isLoggedIn() && query.isNotBlank()) {
            runSearch()
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(520.dp).heightIn(max = 620.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringRes("action_bar_up_description", "Navigate up"),
                        )
                    }
                    TrackerLogoSquare(tracker = tracker, size = 32.dp, onClick = {})
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(stringRes("desktop_search_in_tracker", "Search on %s…", tracker.name))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { runSearch() }, enabled = !searching && query.isNotBlank()) {
                        Icon(Icons.Default.Search, contentDescription = stringRes("action_search", "Search"))
                    }
                }
                HorizontalDivider()

                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(min = 160.dp)) {
                    when {
                        searching -> Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }

                        results.isEmpty() -> Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringRes("desktop_no_results_in_tracker", "No results on %s", tracker.name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        else -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            results.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelect(item) }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemCoverBook(
                                        url = item.coverUrl,
                                        contentDescription = item.title,
                                        modifier = Modifier.width(44.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val countLabel = if (entry.mediaType == MediaType.ANIME) {
                                            stringRes("desktop_ep_short", "ep")
                                        } else {
                                            stringRes("desktop_ch_short", "ch")
                                        }
                                        Text(
                                            text = "${if (item.totalCount > 0) item.totalCount else "?"} $countLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditInfoDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var title by remember { mutableStateOf(entry.customTitle ?: entry.title) }
    var author by remember { mutableStateOf(entry.customAuthor ?: entry.author.orEmpty()) }
    var artist by remember { mutableStateOf(entry.customArtist ?: entry.artist.orEmpty()) }
    var description by remember { mutableStateOf(entry.customDescription ?: entry.description.orEmpty()) }
    var genres by remember { mutableStateOf((entry.customGenres ?: entry.genres).joinToString(", ")) }
    var loadingAutofill by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_edit_info", "Edit info")) },
        text = {
            Column(
                modifier = Modifier.width(500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringRes("show_title", "Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(stringRes("author", "Author / Studio")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text(stringRes("artist", "Artist")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = genres,
                    onValueChange = { genres = it },
                    label = { Text(stringRes("downloads_genres", "Genres")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringRes("description", "Description")) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                loadingAutofill = true
                                runCatching {
                                    appState.aniListService.searchMedia(entry.mediaType, title, 1).firstOrNull()
                                }.onSuccess { hit ->
                                    if (hit != null) {
                                        title = hit.title
                                        description = hit.description.orEmpty()
                                        genres = hit.genres.joinToString(", ")
                                        appState.showMessage(
                                            strings.getOrDefault("desktop_autofill_found", "AniList: match applied"),
                                        )
                                    } else {
                                        appState.showMessage(
                                            strings.getOrDefault("desktop_autofill_none", "AniList: no match found"),
                                        )
                                    }
                                }
                                loadingAutofill = false
                            }
                        },
                        enabled = !loadingAutofill,
                    ) { Text(if (loadingAutofill) "…" else "AniList") }
                    TextButton(
                        onClick = {
                            appState.db.clearCustomMetadata(entry.id)
                            onDismiss()
                        },
                    ) { Text(stringRes("action_reset", "Reset")) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedGenres = genres.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    appState.db.updateCustomMetadata(
                        entryId = entry.id,
                        title = title,
                        author = author,
                        artist = artist,
                        description = description,
                        genres = parsedGenres.ifEmpty { null },
                    )
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun EditNotesDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
    var notes by remember { mutableStateOf(entry.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_notes", "Notes")) },
        text = {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringRes("action_notes", "Notes")) },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier.width(460.dp),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    appState.db.updateEntryNotes(entry.id, notes)
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun PlayerPrefsDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
    var skipIntro by remember { mutableStateOf(entry.skipIntroLength.toString()) }
    var audioLang by remember { mutableStateOf(entry.audioLanguage) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_change_intro_length", "Intro length")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = skipIntro,
                    onValueChange = { skipIntro = it.filter { c -> c.isDigit() } },
                    label = { Text(stringRes("action_change_intro_length", "Intro length (s)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = audioLang,
                    onValueChange = { audioLang = it },
                    label = { Text(stringRes("action_audio_language", "Audio language")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    appState.db.updateEntryPlayerPrefs(
                        entryId = entry.id,
                        skipIntroLength = skipIntro.toIntOrNull() ?: 0,
                        audioLanguage = audioLang,
                    )
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun CoverBackgroundDialog(appState: DesktopAppState, entry: MediaEntry, onDismiss: () -> Unit) {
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
                                    appState.db.updateCustomCover(entry.id, f.toURI().toString())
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
                                    appState.db.updateCustomBackground(entry.id, f.toURI().toString())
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
                    if (!entry.customCoverPath.isNullOrBlank() || !entry.customBackgroundPath.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                appState.db.updateCustomCover(entry.id, null)
                                appState.db.updateCustomBackground(entry.id, null)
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

@Composable
private fun HosterPriorityEditorDialog(
    appState: DesktopAppState,
    sourceId: Long,
    onDismiss: () -> Unit,
) {
    val settings by appState.settingsStore.settings.collectAsState()
    var list by remember(sourceId) { mutableStateOf(settings.sourceHosterPriorities[sourceId].orEmpty()) }
    var newHoster by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_hoster_priority", "Hoster priority")) },
        text = {
            Column(
                modifier = Modifier.width(420.dp).heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newHoster,
                        onValueChange = { newHoster = it },
                        placeholder = { Text(stringRes("desktop_hoster_hint", "Mp4Upload, Mega…")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val clean = newHoster.trim()
                            if (clean.isNotEmpty() && list.none { it.equals(clean, ignoreCase = true) }) {
                                list = list + clean
                                newHoster = ""
                            }
                        },
                        enabled = newHoster.isNotBlank(),
                    ) { Text(stringRes("action_add", "Add")) }
                }
                if (list.isEmpty()) {
                    Text(
                        stringRes("desktop_no_hosters_configured", "No hosters configured"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    list.forEachIndexed { idx, name ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${idx + 1}. $name", modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val m = list.toMutableList()
                                            val tmp = m[idx - 1]
                                            m[idx - 1] = m[idx]
                                            m[idx] = tmp
                                            list = m
                                        }
                                    },
                                    enabled = idx > 0,
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowUp,
                                        contentDescription = stringRes("action_move_up", "Move up"),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < list.lastIndex) {
                                            val m = list.toMutableList()
                                            val tmp = m[idx + 1]
                                            m[idx + 1] = m[idx]
                                            m[idx] = tmp
                                            list = m
                                        }
                                    },
                                    enabled = idx < list.lastIndex,
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringRes("action_move_down", "Move down"),
                                    )
                                }
                                IconButton(onClick = { list = list.filterIndexed { i, _ -> i != idx } }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringRes("action_delete", "Delete"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            Button(
                onClick = {
                    appState.settingsStore.update {
                        val updated = if (list.isEmpty()) {
                            it.sourceHosterPriorities - sourceId
                        } else {
                            it.sourceHosterPriorities + (sourceId to list)
                        }
                        it.copy(sourceHosterPriorities = updated)
                    }
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
    )
}

@Composable
private fun DateOverrideDialog(onApply: (Long) -> Unit, onDismiss: () -> Unit) {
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
private fun CustomDownloadAmountDialog(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSettingsDialog(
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
private fun DetailTriStateChip(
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
