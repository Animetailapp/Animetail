package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.HeroSource
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.track.AniListMediaItem
import com.animetail.desktop.track.TmdbMediaItem
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

private val COLOR_ALL = Color(0xFF6366F1)
private val COLOR_MOVIES = Color(0xFFEAB308)
private val COLOR_SERIES = Color(0xFFA855F7)
private val COLOR_ANIME = Color(0xFFEF4444)
private val COLOR_MANGA = Color(0xFFF97316)
private val COLOR_GOLD = Color(0xFFFFC107)

private enum class HomeFormatFilter(
    val color: Color,
    val icon: ImageVector,
) {
    ALL(COLOR_ALL, Icons.Default.Apps),
    MOVIES(COLOR_MOVIES, Icons.Default.Theaters),
    SERIES(COLOR_SERIES, Icons.Default.LiveTv),
    ANIME(COLOR_ANIME, Icons.Default.Movie),
    MANGA(COLOR_MANGA, Icons.AutoMirrored.Filled.MenuBook),
    ;

    fun localizedLabel(strings: DesktopStrings): String = when (this) {
        ALL -> strings.getOrDefault("all", "All")
        MOVIES -> strings.getOrDefault("label_movies", "Movies")
        SERIES -> strings.getOrDefault("label_series", "Series")
        ANIME -> strings.getOrDefault("label_anime", "Anime")
        MANGA -> strings.getOrDefault("label_manga", "Manga")
    }
}

private data class HeroFeedItem(
    val key: String,
    val title: String,
    val format: HomeFormatFilter,
    val coverUrl: String?,
    val backdropUrl: String?,
    val description: String?,
    val genres: List<String>,
    val ratingText: String?,
    val mediaType: MediaType,
    val libraryEntry: MediaEntry? = null,
)

private data class RecommendationCardItem(
    val key: String,
    val title: String,
    val coverUrl: String?,
    val mediaType: MediaType,
    val rating: Int? = null,
    val subtitle: String? = null,
    val badgeCount: Int = 0,
    val inLibrary: Boolean = false,
    val libraryEntry: MediaEntry? = null,
)

private val MOVIE_KEYWORDS = setOf("movie", "movies", "película", "pelicula", "películas", "film", "cinema")
private val SERIES_KEYWORDS = setOf("tv", "series", "serie", "drama", "show", "live action")

private fun MediaEntry.matchesFormat(filter: HomeFormatFilter): Boolean = when (filter) {
    HomeFormatFilter.ALL -> true

    HomeFormatFilter.ANIME -> mediaType == MediaType.ANIME

    HomeFormatFilter.MANGA -> mediaType == MediaType.MANGA

    HomeFormatFilter.MOVIES -> mediaType == MediaType.ANIME && (
        fetchType.contains("movie", ignoreCase = true) ||
            effectiveGenres.any { g -> MOVIE_KEYWORDS.any { k -> g.contains(k, ignoreCase = true) } } ||
            effectiveTitle.contains("movie", ignoreCase = true)
        )

    HomeFormatFilter.SERIES -> mediaType == MediaType.ANIME && (
        fetchType.contains("series", ignoreCase = true) ||
            fetchType.contains("tv", ignoreCase = true) ||
            effectiveGenres.any { g -> SERIES_KEYWORDS.any { k -> g.contains(k, ignoreCase = true) } }
        )
}

private fun HistoryItem.matchesFormat(filter: HomeFormatFilter, entry: MediaEntry?): Boolean {
    if (entry != null) return entry.matchesFormat(filter)
    return when (filter) {
        HomeFormatFilter.ALL -> true
        HomeFormatFilter.ANIME -> mediaType == MediaType.ANIME
        HomeFormatFilter.MANGA -> mediaType == MediaType.MANGA
        HomeFormatFilter.MOVIES, HomeFormatFilter.SERIES -> false
    }
}

private fun MediaEntry.isCompleted(): Boolean =
    status == MediaStatus.COMPLETED || (totalCount > 0 && unreadOrUnseenCount == 0)

private fun AniListMediaItem.toHeroItem(): HeroFeedItem = HeroFeedItem(
    key = "al_${mediaType}_$id",
    title = title,
    format = if (mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA,
    coverUrl = coverUrl,
    backdropUrl = bannerUrl ?: coverUrl,
    description = description,
    genres = genres,
    ratingText = averageScore?.takeIf { it > 0 }?.let { "$it%" },
    mediaType = mediaType,
)

private fun TmdbMediaItem.toHeroItem(strings: DesktopStrings): HeroFeedItem {
    val isMovie = mediaType == "movie"
    val score = voteAverage?.takeIf { it > 0.0 }?.let { "${String.format(Locale.US, "%.1f", it)}/10" }
    val year = releaseDate?.take(4)?.takeIf { it.length == 4 }
    val kindLabel = if (isMovie) {
        strings.getOrDefault("label_movies", "Movie")
    } else {
        strings.getOrDefault("label_series", "Series")
    }
    return HeroFeedItem(
        key = "tmdb_${mediaType}_$id",
        title = title,
        format = if (isMovie) HomeFormatFilter.MOVIES else HomeFormatFilter.SERIES,
        coverUrl = coverUrl,
        backdropUrl = backdropUrl ?: coverUrl,
        description = overview,
        genres = listOfNotNull(kindLabel, year),
        ratingText = score,
        mediaType = MediaType.ANIME,
    )
}

private fun MediaEntry.toHeroItem(): HeroFeedItem = HeroFeedItem(
    key = "lib_$id",
    title = effectiveTitle,
    format = if (mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA,
    coverUrl = effectiveCoverUrl,
    backdropUrl = effectiveBackgroundUrl ?: effectiveCoverUrl,
    description = effectiveDescription,
    genres = effectiveGenres,
    ratingText = null,
    mediaType = mediaType,
    libraryEntry = this,
)

private fun MediaEntry.toRecItem(strings: DesktopStrings): RecommendationCardItem = RecommendationCardItem(
    key = "lib_$id",
    title = effectiveTitle,
    coverUrl = effectiveCoverUrl,
    mediaType = mediaType,
    badgeCount = unreadOrUnseenCount,
    subtitle = effectiveGenres.take(2).joinToString(" · ").ifBlank {
        MediaStatus.label(status).ifBlank { strings.getOrDefault("unknown", "Unknown") }
    },
    inLibrary = true,
    libraryEntry = this,
)

private fun AniListMediaItem.toRecItem(): RecommendationCardItem = RecommendationCardItem(
    key = "al_${mediaType}_$id",
    title = title,
    coverUrl = coverUrl,
    mediaType = mediaType,
    rating = averageScore,
    subtitle = genres.take(2).joinToString(" · "),
)

private fun TmdbMediaItem.toRecItem(strings: DesktopStrings): RecommendationCardItem = RecommendationCardItem(
    key = "tmdb_${mediaType}_$id",
    title = title,
    coverUrl = coverUrl,
    mediaType = MediaType.ANIME,
    rating = voteAverage?.takeIf { it > 0.0 }?.let { (it * 10).toInt().coerceIn(0, 100) },
    subtitle = listOfNotNull(
        if (mediaType == "movie") {
            strings.getOrDefault("label_movies", "Movie")
        } else {
            strings.getOrDefault("label_series", "Series")
        },
        releaseDate?.take(4)?.takeIf { it.length == 4 },
    ).joinToString(" · "),
)

@Composable
fun HomeFeedScreen(appState: DesktopAppState) {
    val strings = LocalStrings.current
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val trendingAnime by appState.trendingAnime.collectAsState()
    val trendingManga by appState.trendingManga.collectAsState()
    val trendingMovies by appState.trendingMovies.collectAsState()
    val trendingTv by appState.trendingTv.collectAsState()
    val isLoading by appState.homeLoading.collectAsState()

    var formatFilter by remember { mutableStateOf(HomeFormatFilter.ALL) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val history = remember(dbVersion) { appState.db.getHistory(20) }
    val library = remember(dbVersion) { appState.db.getLibraryEntries() }
    val libraryById = remember(library) { library.associateBy { it.id } }

    val filteredHistory = remember(history, libraryById, formatFilter) {
        history.filter { h ->
            h.matchesFormat(formatFilter, libraryById[h.entryId] ?: appState.db.getEntryById(h.entryId))
        }
    }
    val filteredLibrary = remember(library, formatFilter) {
        library.filter { it.matchesFormat(formatFilter) }
    }

    val recentUpdates = remember(dbVersion, formatFilter, settings.itemsPerSection) {
        val animeUpdates = if (formatFilter == HomeFormatFilter.MANGA) {
            emptyList()
        } else {
            appState.db.getRecentUpdates(MediaType.ANIME, settings.itemsPerSection)
        }
        val mangaUpdates = if (formatFilter == HomeFormatFilter.ANIME ||
            formatFilter == HomeFormatFilter.MOVIES ||
            formatFilter == HomeFormatFilter.SERIES
        ) {
            emptyList()
        } else {
            appState.db.getRecentUpdates(MediaType.MANGA, settings.itemsPerSection)
        }
        (animeUpdates + mangaUpdates)
            .filter { u ->
                val entry = libraryById[u.entryId]
                entry == null || entry.matchesFormat(formatFilter)
            }
            .sortedByDescending { if (it.dateFetch > 0L) it.dateFetch else it.dateUpload }
            .take(settings.itemsPerSection)
    }

    val upcomingSoon = remember(dbVersion, filteredLibrary, settings.itemsPerSection) {
        val airingTimes = runCatching { appState.db.getAllAiringTimes() }.getOrDefault(emptyMap())
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val until = today.plusDays(7)
        val nowMillis = System.currentTimeMillis()
        filteredLibrary
            .filter {
                it.status == MediaStatus.ONGOING ||
                    it.status == MediaStatus.UPCOMING ||
                    (airingTimes[it.id]?.nextAiringTime ?: 0L) > 0L
            }
            .flatMap { entry ->
                val uploads = if (entry.mediaType == MediaType.ANIME) {
                    appState.db.getEpisodes(entry.id).map { ep ->
                        ep.episodeNumber to (
                            ep.dateUploadOverride.takeIf { it > 0L } ?: ep.dateUpload.takeIf { it > 0L } ?: ep.dateFetch
                            )
                    }
                } else {
                    appState.db.getChapters(entry.id).map { ch ->
                        ch.chapterNumber to (
                            ch.dateUploadOverride.takeIf { it > 0L } ?: ch.dateUpload.takeIf { it > 0L } ?: ch.dateFetch
                            )
                    }
                }
                val airing = airingTimes[entry.id]
                val tracksTotal = appState.db.getTracks(entry.id).maxOfOrNull { it.totalCount.toInt() }
                computeUpcomingReleases(
                    entry = entry,
                    releases = uploads,
                    total = tracksTotal?.takeIf { it > 0 },
                    today = today,
                    until = until,
                    zoneId = zone,
                    nowMillis = nowMillis,
                    trackerAiringTimeRaw = airing?.nextAiringTime ?: 0L,
                    trackerNextEpisode = airing?.nextAiringEpisode ?: 0,
                )
            }
            .distinctBy { it.entry.id }
            .sortedWith(
                compareBy<UpcomingReleaseEntry>(
                    { it.releaseDate },
                    { it.airingTimeMillis ?: Long.MAX_VALUE },
                    { it.entry.effectiveTitle.lowercase(Locale.ROOT) },
                ),
            )
            .take(settings.itemsPerSection)
    }

    val visibleMovies = remember(trendingMovies, formatFilter, settings.enableTmdb, settings.itemsPerSection) {
        if (!settings.enableTmdb || (formatFilter != HomeFormatFilter.ALL && formatFilter != HomeFormatFilter.MOVIES)) {
            emptyList()
        } else {
            trendingMovies.take(settings.itemsPerSection)
        }
    }
    val visibleTv = remember(trendingTv, formatFilter, settings.enableTmdb, settings.itemsPerSection) {
        if (!settings.enableTmdb || (formatFilter != HomeFormatFilter.ALL && formatFilter != HomeFormatFilter.SERIES)) {
            emptyList()
        } else {
            trendingTv.take(settings.itemsPerSection)
        }
    }
    val visibleAnime = remember(trendingAnime, formatFilter, settings.enableAnilist, settings.itemsPerSection) {
        if (
            !settings.enableAnilist ||
            (formatFilter != HomeFormatFilter.ALL && formatFilter != HomeFormatFilter.ANIME)
        ) {
            emptyList()
        } else {
            trendingAnime.take(settings.itemsPerSection)
        }
    }
    val visibleManga = remember(trendingManga, formatFilter, settings.enableAnilist, settings.itemsPerSection) {
        if (
            !settings.enableAnilist ||
            (formatFilter != HomeFormatFilter.ALL && formatFilter != HomeFormatFilter.MANGA)
        ) {
            emptyList()
        } else {
            trendingManga.take(settings.itemsPerSection)
        }
    }

    val heroItems = remember(
        visibleMovies,
        visibleTv,
        visibleAnime,
        visibleManga,
        filteredLibrary,
        settings.heroSource,
        strings,
    ) {
        val libHero = filteredLibrary
            .sortedByDescending { maxOf(it.lastReadAt, it.dateAdded) }
            .filter { !it.effectiveBackgroundUrl.isNullOrBlank() || !it.effectiveCoverUrl.isNullOrBlank() }
            .take(6)
            .map { it.toHeroItem() }
        val trackerHero = buildList {
            val m = visibleMovies.take(3).map { it.toHeroItem(strings) }
            val s = visibleTv.take(3).map { it.toHeroItem(strings) }
            val a = visibleAnime.take(4).map { it.toHeroItem() }
            val mg = visibleManga.take(2).map { it.toHeroItem() }
            val maxLen = maxOf(m.size, s.size, a.size, mg.size)
            for (i in 0 until maxLen) {
                if (i < a.size) add(a[i])
                if (i < m.size) add(m[i])
                if (i < s.size) add(s[i])
                if (i < mg.size) add(mg[i])
            }
        }
        val raw = when (settings.heroSource) {
            HeroSource.LIBRARY_ONLY -> libHero

            HeroSource.TRACKERS_ONLY -> trackerHero

            HeroSource.BOTH -> buildList {
                val maxLen = maxOf(trackerHero.size, libHero.size)
                for (i in 0 until maxLen) {
                    if (i < trackerHero.size) add(trackerHero[i])
                    if (i < libHero.size) add(libHero[i])
                }
            }
        }
        raw.distinctBy { it.title.trim().lowercase(Locale.ROOT) }.take(10)
    }

    val becauseAnchor = remember(filteredHistory, filteredLibrary) {
        val fromHistory = filteredHistory.firstOrNull()?.let { h ->
            libraryById[h.entryId] ?: appState.db.getEntryById(h.entryId)
        }?.takeIf { it.effectiveGenres.isNotEmpty() }
        fromHistory ?: filteredLibrary
            .sortedByDescending { maxOf(it.lastReadAt, it.dateAdded) }
            .firstOrNull { it.effectiveGenres.isNotEmpty() }
    }

    val becauseItems = remember(
        becauseAnchor,
        filteredLibrary,
        visibleAnime,
        visibleManga,
        settings.hideCompletedInRecommended,
        settings.itemsPerSection,
        strings,
    ) {
        val anchor = becauseAnchor ?: return@remember emptyList()
        val anchorGenres = anchor.effectiveGenres
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (anchorGenres.isEmpty()) return@remember emptyList()
        val anchorTitleLower = anchor.effectiveTitle.trim().lowercase(Locale.ROOT)

        val libMatches = filteredLibrary
            .filter { candidate ->
                candidate.id != anchor.id &&
                    (!settings.hideCompletedInRecommended || !candidate.isCompleted()) &&
                    candidate.effectiveGenres.any { g -> g.trim().lowercase(Locale.ROOT) in anchorGenres }
            }
            .map { it.toRecItem(strings) }

        val trackerPool = when (anchor.mediaType) {
            MediaType.ANIME -> visibleAnime
            MediaType.MANGA -> visibleManga
        }
        val trackerMatches = trackerPool
            .filter { item ->
                item.title.trim().lowercase(Locale.ROOT) != anchorTitleLower &&
                    item.genres.any { g -> g.trim().lowercase(Locale.ROOT) in anchorGenres }
            }
            .map { it.toRecItem() }

        (libMatches + trackerMatches)
            .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
            .take(settings.itemsPerSection)
    }

    val recommendedItems = remember(
        filteredLibrary,
        visibleMovies,
        visibleTv,
        visibleAnime,
        visibleManga,
        settings.hideCompletedInRecommended,
        settings.itemsPerSection,
        formatFilter,
        strings,
    ) {
        val libPool = filteredLibrary
            .filter { !settings.hideCompletedInRecommended || !it.isCompleted() }
            .map { it.toRecItem(strings) }
        val pool = (
            libPool +
                visibleMovies.map { it.toRecItem(strings) } +
                visibleTv.map { it.toRecItem(strings) } +
                visibleAnime.map { it.toRecItem() } +
                visibleManga.map { it.toRecItem() }
            )
            .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
        val seed = (pool.size * 31L) + formatFilter.ordinal + (if (settings.hideCompletedInRecommended) 7L else 0L)
        pool.shuffled(Random(seed)).take(settings.itemsPerSection)
    }

    val openRecItem: (RecommendationCardItem) -> Unit = { item ->
        if (item.libraryEntry != null) {
            appState.push(DesktopRoute.Detail(item.libraryEntry))
        } else {
            appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 1))
        }
    }

    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        HomeTopBar(
            onSearch = { appState.navigateRoot(DesktopRoute.Browse(initialTab = 2)) },
            onNotifications = { appState.navigateRoot(DesktopRoute.Updates) },
            onSettings = { showSettingsDialog = true },
            onRefresh = { appState.refreshHomeTrends() },
        )
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(HomeFormatFilter.entries, key = { it.name }) { f ->
                            val isSelected = formatFilter == f
                            FilterChip(
                                selected = isSelected,
                                onClick = { formatFilter = f },
                                shape = RoundedCornerShape(20.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = f.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        f.localizedLabel(strings),
                                        fontWeight = if (isSelected) FontWeight.SemiBold else null,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = f.color,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                if (settings.showFeatured) {
                    if (heroItems.isNotEmpty()) {
                        item {
                            HeroCarousel(
                                items = heroItems,
                                autoScroll = settings.autoScrollHero,
                                onOpen = { item ->
                                    if (item.libraryEntry != null) {
                                        appState.push(DesktopRoute.Detail(item.libraryEntry))
                                    } else {
                                        appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
                                    }
                                },
                            )
                        }
                    } else if (isLoading) {
                        item { LoadingState(stringRes("loading", "Loading...")) }
                    }
                }

                if (settings.showContinue && filteredHistory.isNotEmpty()) {
                    item {
                        HomeSectionHeader(
                            stringRes("label_continue_watching_reading", "Continue watching & reading"),
                        )
                        DesktopHorizontalCarousel(scrollStepPx = 460f) {
                            items(filteredHistory, key = { "${it.mediaType}_${it.id}" }) { h ->
                                val entry = libraryById[h.entryId] ?: appState.db.getEntryById(h.entryId)
                                ContinueCard(
                                    item = h,
                                    displayTitle = entry?.effectiveTitle ?: h.entryTitle,
                                    displayCoverUrl = entry?.effectiveCoverUrl ?: h.thumbnailUrl,
                                    onClick = {
                                        val target = entry ?: return@ContinueCard
                                        if (h.mediaType == MediaType.ANIME) {
                                            val eps = appState.db.getEpisodes(target.id)
                                            val ep = eps.firstOrNull { it.id == h.itemId }
                                            if (ep != null) {
                                                appState.openPlayer(target, ep, eps)
                                            } else {
                                                appState.push(DesktopRoute.Detail(target))
                                            }
                                        } else {
                                            val chs = appState.db.getChapters(target.id)
                                            val ch = chs.firstOrNull { it.id == h.itemId }
                                            if (ch != null) {
                                                appState.push(DesktopRoute.Reader(target, ch, chs))
                                            } else {
                                                appState.push(DesktopRoute.Detail(target))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.showUpdatesTab && recentUpdates.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_recent_updates", "Updates")) {
                            OutlinedButton(onClick = { appState.navigateRoot(DesktopRoute.Updates) }) {
                                Text(stringRes("label_recent_updates", "Updates"))
                            }
                        }
                        DesktopHorizontalCarousel(scrollStepPx = 420f) {
                            items(recentUpdates, key = { "upd_${it.mediaType}_${it.itemId}" }) { upd ->
                                HomeUpdateCard(
                                    item = upd,
                                    onClick = {
                                        val entry = libraryById[upd.entryId] ?: appState.db.getEntryById(upd.entryId)
                                            ?: return@HomeUpdateCard
                                        if (upd.mediaType == MediaType.ANIME) {
                                            val eps = appState.db.getEpisodes(entry.id)
                                            val ep = eps.firstOrNull { it.id == upd.itemId }
                                            if (ep != null) {
                                                appState.openPlayer(entry, ep, eps)
                                            } else {
                                                appState.push(DesktopRoute.Detail(entry))
                                            }
                                        } else {
                                            val chs = appState.db.getChapters(entry.id)
                                            val ch = chs.firstOrNull { it.id == upd.itemId }
                                            if (ch != null) {
                                                appState.push(DesktopRoute.Reader(entry, ch, chs))
                                            } else {
                                                appState.push(DesktopRoute.Detail(entry))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.showUpdatesTab && upcomingSoon.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_upcoming", "Upcoming")) {
                            OutlinedButton(onClick = { appState.navigateRoot(DesktopRoute.Updates) }) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringRes("upcoming_guide", "Upcoming Guide"))
                            }
                        }
                        DesktopHorizontalCarousel(scrollStepPx = 420f) {
                            items(upcomingSoon, key = { "air_${it.entry.id}_${it.releaseDate}" }) { up ->
                                HomeUpcomingCard(
                                    item = up,
                                    strings = strings,
                                    settings = settings,
                                    onClick = { appState.push(DesktopRoute.Detail(up.entry)) },
                                )
                            }
                        }
                    }
                }

                if (settings.showBecauseYouWatched && becauseAnchor != null && becauseItems.isNotEmpty()) {
                    val bywKey = if (becauseAnchor.mediaType == MediaType.ANIME) {
                        "because_you_watched"
                    } else {
                        "because_you_read"
                    }
                    item {
                        HomeSectionHeader(
                            stringRes(bywKey, "Because you watched %s", becauseAnchor.effectiveTitle),
                        )
                        DesktopHorizontalCarousel {
                            items(becauseItems, key = { "byw_${it.key}" }) { rec ->
                                HomePosterCard(
                                    title = rec.title,
                                    coverUrl = rec.coverUrl,
                                    mediaType = rec.mediaType,
                                    ratingText = rec.rating?.takeIf { it > 0 }?.let { "$it%" },
                                    subtitle = rec.subtitle,
                                    onClick = { openRecItem(rec) },
                                )
                            }
                        }
                    }
                }

                if (settings.showRecommended && recommendedItems.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_recommended_for_you", "Recommended for you")) {
                            OutlinedButton(onClick = { appState.navigateRoot(DesktopRoute.Library(MediaType.ANIME)) }) {
                                Text(stringRes("label_library", "Library"))
                            }
                        }
                        DesktopHorizontalCarousel {
                            items(recommendedItems, key = { "rec_${it.key}" }) { rec ->
                                HomePosterCard(
                                    title = rec.title,
                                    coverUrl = rec.coverUrl,
                                    mediaType = rec.mediaType,
                                    ratingText = rec.rating?.takeIf { it > 0 }?.let { "$it%" },
                                    subtitle = rec.subtitle,
                                    onClick = { openRecItem(rec) },
                                )
                            }
                        }
                    }
                }

                if (settings.showPopularMovies && visibleMovies.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_popular_movies", "Popular movies"))
                        DesktopHorizontalCarousel {
                            items(visibleMovies, key = { "tmdb_m_${it.id}" }) { item ->
                                HomePosterCard(
                                    title = item.title,
                                    coverUrl = item.coverUrl,
                                    mediaType = MediaType.ANIME,
                                    formatOverride = HomeFormatFilter.MOVIES,
                                    ratingText = item.voteAverage?.takeIf { it > 0.0 }?.let {
                                        String.format(Locale.US, "%.1f", it)
                                    },
                                    subtitle = item.releaseDate?.take(4),
                                    onClick = {
                                        appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.showPopularSeries && visibleTv.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_popular_series", "Popular series"))
                        DesktopHorizontalCarousel {
                            items(visibleTv, key = { "tmdb_tv_${it.id}" }) { item ->
                                HomePosterCard(
                                    title = item.title,
                                    coverUrl = item.coverUrl,
                                    mediaType = MediaType.ANIME,
                                    formatOverride = HomeFormatFilter.SERIES,
                                    ratingText = item.voteAverage?.takeIf { it > 0.0 }?.let {
                                        String.format(Locale.US, "%.1f", it)
                                    },
                                    subtitle = item.releaseDate?.take(4),
                                    onClick = {
                                        appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.showPopularAnime && visibleAnime.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_popular_anime", "Popular anime"))
                        DesktopHorizontalCarousel {
                            items(visibleAnime, key = { "al_a_${it.id}" }) { item ->
                                HomePosterCard(
                                    title = item.title,
                                    coverUrl = item.coverUrl,
                                    mediaType = MediaType.ANIME,
                                    ratingText = item.averageScore?.takeIf { it > 0 }?.let { "$it%" },
                                    subtitle = item.genres.take(2).joinToString(" · "),
                                    onClick = {
                                        appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.showPopularManga && visibleManga.isNotEmpty()) {
                    item {
                        HomeSectionHeader(stringRes("label_popular_manga", "Popular manga"))
                        DesktopHorizontalCarousel {
                            items(visibleManga, key = { "al_m_${it.id}" }) { item ->
                                HomePosterCard(
                                    title = item.title,
                                    coverUrl = item.coverUrl,
                                    mediaType = MediaType.MANGA,
                                    ratingText = item.averageScore?.takeIf { it > 0 }?.let { "$it%" },
                                    subtitle = item.genres.take(2).joinToString(" · "),
                                    onClick = {
                                        appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
                                    },
                                )
                            }
                        }
                    }
                }
            }
            DesktopVerticalScrollbar(listState)
        }
    }

    if (showSettingsDialog) {
        HomeFeedSettingsDialog(
            settings = settings,
            onUpdate = { transform -> appState.settingsStore.update(transform) },
            onDismiss = { showSettingsDialog = false },
        )
    }
}

@Composable
private fun HomeUpdateCard(
    item: UpdateEntryItem,
    onClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val format = if (item.mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val ts = if (item.dateFetch > 0L) item.dateFetch else item.dateUpload
    val relTime = if (ts > 0L) strings.formatRelativeDate(ts) else ""

    Card(
        modifier = Modifier
            .width(196.dp)
            .hoverable(interaction)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isHovered) 1.5.dp else 1.dp,
            color = if (isHovered) format.color else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 8.dp else 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.entryTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.entryTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (relTime.isNotBlank()) {
                    Text(
                        text = relTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!item.completed) format.color else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeUpcomingCard(
    item: UpcomingReleaseEntry,
    strings: DesktopStrings,
    settings: AppSettings,
    onClick: () -> Unit,
) {
    val format = if (item.entry.mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val dayLabel = formatUpcomingDayLabel(item.releaseDate, strings, settings)
    val badgeText = when {
        settings.showNextEpisodeAiringTime &&
            item.airingTimeMillis != null &&
            item.airingTimeMillis > System.currentTimeMillis() -> {
            val rel = strings.formatRelativeDateTime(item.airingTimeMillis, settings.dateFormat, true)
            val clock = strings.formatTime(item.airingTimeMillis, timeFormat = settings.timeFormat)
            if (clock.isNotBlank()) "$rel · $clock" else rel
        }
        else -> dayLabel
    }

    Card(
        modifier = Modifier
            .width(196.dp)
            .hoverable(interaction)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isHovered) 1.5.dp else 1.dp,
            color = if (isHovered) format.color else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 8.dp else 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val cover = item.entry.effectiveCoverUrl
                if (!cover.isNullOrBlank()) {
                    AsyncImage(
                        model = cover,
                        contentDescription = item.entry.effectiveTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.entry.effectiveTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.episodeNumber != null && item.episodeNumber > 0) {
                    val epLabel = if (item.entry.mediaType == MediaType.ANIME) {
                        strings.getOrDefault("desktop_episodes_short", "Ep %s", item.episodeNumber.toString())
                    } else {
                        strings.getOrDefault("desktop_chapters_short", "Ch %s", item.episodeNumber.toString())
                    }
                    Text(
                        text = epLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeFeedSettingsDialog(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringRes("action_filter", "Filter"),
        stringRes("show_featured", "Featured"),
        stringRes("action_display", "Display"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${stringRes("label_home", "Home")} · ${stringRes("action_settings", "Settings")}",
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
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier.height(320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            Text(
                                text = stringRes("pref_library_columns", "Items per section"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(6, 12, 24).forEach { count ->
                                    FilterChip(
                                        selected = settings.itemsPerSection == count,
                                        onClick = { onUpdate { it.copy(itemsPerSection = count) } },
                                        label = { Text("$count") },
                                    )
                                }
                            }
                            SettingsToggleRow(
                                label = stringRes(
                                    "hide_completed_recommended",
                                    "Hide completed items in recommendations",
                                ),
                                checked = settings.hideCompletedInRecommended,
                                onCheckedChange = { v -> onUpdate { it.copy(hideCompletedInRecommended = v) } },
                            )
                            SettingsToggleRow(
                                label = stringRes("home_enable_tmdb", "Enable TMDB (Movies & Series)"),
                                checked = settings.enableTmdb,
                                onCheckedChange = { v -> onUpdate { it.copy(enableTmdb = v) } },
                            )
                            if (settings.enableTmdb && settings.tmdbApiKey.isBlank()) {
                                Text(
                                    text = "${stringRes("pref_category_tracking", "Tracking")} · TMDB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SettingsToggleRow(
                                label = stringRes("home_enable_anilist", "Enable AniList (Anime & Manga)"),
                                checked = settings.enableAnilist,
                                onCheckedChange = { v -> onUpdate { it.copy(enableAnilist = v) } },
                            )
                        }

                        1 -> {
                            SettingsToggleRow(
                                label = stringRes("show_featured", "Auto-scroll Featured Carousel"),
                                checked = settings.autoScrollHero,
                                onCheckedChange = { v -> onUpdate { it.copy(autoScrollHero = v) } },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringRes("show_featured", "Featured Carousel"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            HeroSource.entries.forEach { src ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onUpdate { it.copy(heroSource = src) } }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = settings.heroSource == src,
                                        onClick = { onUpdate { it.copy(heroSource = src) } },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(src.localizedLabel(), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        2 -> {
                            SectionCheckboxRow(
                                stringRes("show_featured", "Featured Carousel"),
                                settings.showFeatured,
                            ) { v ->
                                onUpdate { it.copy(showFeatured = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_continue_watching_reading", "Continue watching & reading"),
                                settings.showContinue,
                            ) { v ->
                                onUpdate { it.copy(showContinue = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("because_you_watched", "Because you watched %s", "…"),
                                settings.showBecauseYouWatched,
                            ) { v ->
                                onUpdate { it.copy(showBecauseYouWatched = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_recommended", "Recommended for You"),
                                settings.showRecommended,
                            ) { v ->
                                onUpdate { it.copy(showRecommended = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_popular_movies", "Popular movies"),
                                settings.showPopularMovies,
                            ) { v ->
                                onUpdate { it.copy(showPopularMovies = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_popular_series", "Popular series"),
                                settings.showPopularSeries,
                            ) { v ->
                                onUpdate { it.copy(showPopularSeries = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_popular_anime", "Popular Anime"),
                                settings.showPopularAnime,
                            ) { v ->
                                onUpdate { it.copy(showPopularAnime = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_popular_manga", "Popular Manga"),
                                settings.showPopularManga,
                            ) { v ->
                                onUpdate { it.copy(showPopularManga = v) }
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
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SectionCheckboxRow(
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
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        title = {
            Text(
                text = stringRes("label_home", "Home"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(Icons.Default.Search, contentDescription = stringRes("action_search", "Search"))
            }
            IconButton(onClick = onNotifications) {
                Icon(Icons.Default.Notifications, contentDescription = stringRes("label_recent_updates", "Updates"))
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Tune, contentDescription = stringRes("action_settings", "Settings"))
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringRes("action_webview_refresh", "Refresh"))
            }
        },
    )
}

@Composable
private fun HomeSectionHeader(
    title: String,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

@Composable
private fun MediaFormatBadge(
    format: HomeFormatFilter,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    Surface(
        modifier = modifier,
        color = format.color,
        contentColor = Color.White,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(format.icon, contentDescription = null, modifier = Modifier.size(11.dp))
            Text(
                text = format.localizedLabel(strings).uppercase(strings.locale),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DesktopHorizontalCarousel(
    scrollStepPx: Float = 420f,
    content: LazyListScope.() -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val canScrollBackward by remember { derivedStateOf { rowState.canScrollBackward } }
    val canScrollForward by remember { derivedStateOf { rowState.canScrollForward } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interaction),
    ) {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        AnimatedVisibility(
            visible = canScrollBackward && isHovered,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                IconButton(
                    onClick = { scope.launch { rowState.animateScrollBy(-scrollStepPx) } },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = tr("desktop_scroll_left"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = canScrollForward && isHovered,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                IconButton(
                    onClick = { scope.launch { rowState.animateScrollBy(scrollStepPx) } },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = tr("desktop_scroll_right"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePosterCard(
    title: String,
    coverUrl: String?,
    mediaType: MediaType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    formatOverride: HomeFormatFilter? = null,
    ratingText: String? = null,
    subtitle: String? = null,
) {
    val format = formatOverride ?: if (mediaType == MediaType.ANIME) {
        HomeFormatFilter.ANIME
    } else {
        HomeFormatFilter.MANGA
    }
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    Column(
        modifier = modifier
            .width(124.dp)
            .hoverable(interaction)
            .clickable(onClick = onClick),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = if (isHovered) 8.dp else 4.dp,
            border = if (isHovered) BorderStroke(1.5.dp, format.color) else null,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = format.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                MediaFormatBadge(
                    format = format,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                )
                if (!ratingText.isNullOrBlank()) {
                    Surface(
                        color = Color(0xCC1A1A1A),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = COLOR_GOLD,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = ratingText,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroCarousel(
    items: List<HeroFeedItem>,
    autoScroll: Boolean,
    onOpen: (HeroFeedItem) -> Unit,
) {
    var index by remember(items.size) { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val current = items[safeIndex]
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val heroFormat = current.format

    if (autoScroll && items.size > 1 && !isHovered) {
        LaunchedEffect(safeIndex, items.size, isHovered) {
            delay(4500)
            index = (safeIndex + 1) % items.size
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(280.dp)
            .hoverable(interaction),
        shape = RoundedCornerShape(18.dp),
        border = if (isHovered) BorderStroke(1.dp, heroFormat.color.copy(alpha = 0.6f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 12.dp else 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bgUrl = current.backdropUrl ?: current.coverUrl
            if (!bgUrl.isNullOrBlank()) {
                AsyncImage(
                    model = bgUrl,
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.94f),
                        ),
                    ),
                ),
            )

            if (items.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.indices.forEach { i ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (i == safeIndex) 14.dp else 6.dp, height = 6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (i == safeIndex) COLOR_GOLD else Color.White.copy(alpha = 0.45f),
                                    )
                                    .clickable { index = i },
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MediaFormatBadge(format = heroFormat)
                    Surface(
                        color = COLOR_GOLD,
                        contentColor = Color.Black,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringRes("label_featured", "FEATURED"),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    if (!current.ratingText.isNullOrBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = COLOR_GOLD,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = current.ratingText,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!current.description.isNullOrBlank()) {
                    Text(
                        text = current.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = { onOpen(current) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = heroFormat.color,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (current.mediaType == MediaType.MANGA) {
                            Icons.AutoMirrored.Filled.MenuBook
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            current.libraryEntry == null -> stringRes("action_open_in_browser", "Open")
                            else -> tr("desktop_resume")
                        },
                    )
                }
            }

            if (items.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (isHovered) 0.65f else 0.35f),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp),
                ) {
                    IconButton(
                        onClick = { index = (safeIndex - 1 + items.size) % items.size },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = tr("desktop_scroll_left"),
                            tint = Color.White,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (isHovered) 0.65f else 0.35f),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
                ) {
                    IconButton(
                        onClick = { index = (safeIndex + 1) % items.size },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = tr("desktop_scroll_right"),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: HistoryItem,
    displayTitle: String,
    displayCoverUrl: String?,
    onClick: () -> Unit,
) {
    val format = if (item.mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA
    val fraction = if (item.mediaType == MediaType.ANIME && item.progressTotal > 0) {
        (item.progressCurrent.toFloat() / item.progressTotal.toFloat()).coerceIn(0f, 1f)
    } else if (item.completed) {
        1f
    } else {
        0f
    }
    val strings = LocalStrings.current
    val remainingLabel = when {
        item.mediaType == MediaType.ANIME && item.progressTotal > 0 ->
            "${formatDuration(item.progressCurrent)} / ${formatDuration(item.progressTotal)}"

        item.mediaType == MediaType.MANGA ->
            if (item.completed) {
                strings.getOrDefault("completed", "Completed")
            } else {
                strings.getOrDefault("chapter_progress", "Page: %1\$d", (item.progressCurrent + 1).toInt())
            }

        else ->
            if (item.completed) {
                strings.getOrDefault("completed", "Completed")
            } else {
                strings.getOrDefault("desktop_resume", "Resume")
            }
    }

    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()

    Card(
        modifier = Modifier
            .width(224.dp)
            .hoverable(interaction)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = if (isHovered) BorderStroke(1.5.dp, format.color) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 10.dp else 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!displayCoverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = displayCoverUrl,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.55f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )
                MediaFormatBadge(
                    format = format,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.mediaType == MediaType.ANIME) {
                            Icons.Default.PlayArrow
                        } else {
                            Icons.AutoMirrored.Filled.MenuBook
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                ) {
                    Text(
                        text = remainingLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (fraction > 0f) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = format.color,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.BottomCenter),
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
