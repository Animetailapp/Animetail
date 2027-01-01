package eu.kanade.presentation.home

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
import com.animetail.desktop.core.HomeMediaFilter
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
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
import eu.kanade.presentation.library.anime.SecretCategoryLock
import eu.kanade.presentation.updates.anime.UpcomingReleaseEntry
import eu.kanade.presentation.updates.anime.computeUpcomingReleases
import eu.kanade.presentation.updates.anime.formatUpcomingDayLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

@Composable
fun HomeFeedScreen(appState: DesktopAppState) {
    val strings = LocalStrings.current
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val trendingAnime by appState.trendingAnime.collectAsState()
    val trendingManga by appState.trendingManga.collectAsState()
    val trendingMovies by appState.trendingMovies.collectAsState()
    val trendingTv by appState.trendingTv.collectAsState()
    val isLoading by appState.homeLoading.collectAsState()

    var formatFilter by remember { mutableStateOf(HomeFormatFilter.ALL) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val history = remember(dbVersion) { appState.sqlDelight.getHistory(limit = 20, extrasStore = appState.extrasStore) }
    val library = remember(dbVersion) { appState.sqlDelight.getLibraryEntries(extrasStore = appState.extrasStore) }
    val secretUnlocked by SecretCategoryLock.unlocked.collectAsState()
    val secretAnimeCatIds = remember(dbVersion) {
        runCatching { appState.sqlDelight.getSecretCategoryIds(MediaType.ANIME) }.getOrDefault(emptySet())
    }
    val secretMangaCatIds = remember(dbVersion) {
        runCatching { appState.sqlDelight.getSecretCategoryIds(MediaType.MANGA) }.getOrDefault(emptySet())
    }
    val secretCategoryIds = remember(secretAnimeCatIds, secretMangaCatIds) {
        secretAnimeCatIds + secretMangaCatIds
    }
    LaunchedEffect(Unit) {
        SecretCategoryLock.onHomeTabShown("HOME")
    }
    val visibleLibrary = remember(library, secretUnlocked, secretCategoryIds) {
        library.filterNot { !secretUnlocked && SecretCategoryLock.isEntryLocked(it, secretCategoryIds) }
    }
    val libraryById = remember(visibleLibrary) { visibleLibrary.associateBy { it.mediaType to it.id } }

    val mediaTypeAllowed: (MediaType) -> Boolean = { type ->
        when (settings.homeMediaFilter) {
            HomeMediaFilter.ALL -> true
            HomeMediaFilter.VIDEO_ONLY -> type == MediaType.ANIME
            HomeMediaFilter.MANGA_ONLY -> type == MediaType.MANGA
        }
    }

    val filteredHistory =
        remember(history, libraryById, formatFilter, settings.homeMediaFilter, secretUnlocked, secretCategoryIds) {
            history.filter { h ->
                if (!mediaTypeAllowed(h.mediaType)) return@filter false
                val entry = libraryById[h.mediaType to h.entryId]
                    ?: appState.sqlDelight.getEntryById(h.entryId, h.mediaType, appState.extrasStore)
                val typeSecretIds = if (h.mediaType == MediaType.ANIME) secretAnimeCatIds else secretMangaCatIds
                if (!secretUnlocked && entry != null && SecretCategoryLock.isEntryLocked(entry, typeSecretIds)) {
                    return@filter false
                }
                h.matchesFormat(formatFilter, entry)
            }.distinctBy { it.mediaType to it.entryId }
        }
    val filteredLibrary = remember(visibleLibrary, formatFilter, settings.homeMediaFilter) {
        visibleLibrary.filter { mediaTypeAllowed(it.mediaType) && it.matchesFormat(formatFilter) }
    }

    val recentUpdates =
        remember(
            dbVersion,
            formatFilter,
            settings.homeMediaFilter,
            settings.itemsPerSection,
            secretUnlocked,
            secretCategoryIds,
        ) {
            val animeUpdates = if (formatFilter == HomeFormatFilter.MANGA || !mediaTypeAllowed(MediaType.ANIME)) {
                emptyList()
            } else {
                appState.sqlDelight.getRecentUpdates(MediaType.ANIME, settings.itemsPerSection, appState.extrasStore)
            }
            val mangaUpdates = if (
                formatFilter == HomeFormatFilter.ANIME ||
                formatFilter == HomeFormatFilter.MOVIES ||
                formatFilter == HomeFormatFilter.SERIES ||
                !mediaTypeAllowed(MediaType.MANGA)
            ) {
                emptyList()
            } else {
                appState.sqlDelight.getRecentUpdates(MediaType.MANGA, settings.itemsPerSection, appState.extrasStore)
            }
            (animeUpdates + mangaUpdates)
                .filter { u ->
                    val entry = libraryById[u.mediaType to u.entryId] ?: return@filter false
                    if (!secretUnlocked && SecretCategoryLock.isEntryLocked(entry, secretCategoryIds)) {
                        return@filter false
                    }
                    entry.matchesFormat(formatFilter)
                }
                .sortedByDescending { if (it.dateFetch > 0L) it.dateFetch else it.dateUpload }
                .take(settings.itemsPerSection)
        }

    val upcomingSoon = remember(dbVersion, filteredLibrary, settings.itemsPerSection) {
        val airingTimes = runCatching {
            appState.extrasStore.getAllAiringTimes()
                .associateBy { Triple(it.mediaType, it.sourceId, it.url) }
        }.getOrDefault(emptyMap())
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val until = today.plusDays(7)
        val nowMillis = System.currentTimeMillis()
        filteredLibrary
            .filter {
                it.status == MediaStatus.ONGOING ||
                    it.status == MediaStatus.UPCOMING ||
                    (airingTimes[Triple(it.mediaType, it.sourceId, it.url)]?.nextAiringTime ?: 0L) > 0L
            }
            .flatMap { entry ->
                val uploads = if (entry.mediaType == MediaType.ANIME) {
                    appState.sqlDelight.getEpisodeItems(entry.id).map { ep ->
                        ep.episodeNumber to (
                            ep.dateUploadOverride.takeIf { it > 0L } ?: ep.dateUpload.takeIf { it > 0L } ?: ep.dateFetch
                            )
                    }
                } else {
                    appState.sqlDelight.getChapterItems(entry.id).map { ch ->
                        ch.chapterNumber to (
                            ch.dateUploadOverride.takeIf { it > 0L } ?: ch.dateUpload.takeIf { it > 0L } ?: ch.dateFetch
                            )
                    }
                }
                val airing = airingTimes[Triple(entry.mediaType, entry.sourceId, entry.url)]
                val tracksTotal = appState.sqlDelight.getTracksByEntryId(entry.mediaType, entry.id)
                    .maxOfOrNull { it.totalCount.toInt() }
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
            libraryById[h.mediaType to h.entryId]
                ?: appState.sqlDelight.getEntryById(h.entryId, h.mediaType, appState.extrasStore)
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
                candidate.mediaType == anchor.mediaType &&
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
            appState.push(DesktopRoute.Browse(initialQuery = item.title, initialTab = 2))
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
                                val entry = libraryById[h.mediaType to h.entryId]
                                    ?: appState.sqlDelight.getEntryById(h.entryId, h.mediaType, appState.extrasStore)
                                ContinueCard(
                                    item = h,
                                    displayTitle = entry?.effectiveTitle ?: h.entryTitle,
                                    displayCoverUrl =
                                    (if (h.mediaType == MediaType.ANIME) entry?.effectiveBackgroundUrl else null)
                                        ?: entry?.effectiveCoverUrl
                                        ?: h.thumbnailUrl,
                                    onClick = {
                                        val target = entry ?: return@ContinueCard
                                        if (h.mediaType == MediaType.ANIME) {
                                            val eps = appState.sqlDelight.getEpisodeItems(target.id)
                                            val ep = eps.firstOrNull { it.id == h.itemId }
                                            if (ep != null) {
                                                appState.openPlayer(target, ep, eps)
                                            } else {
                                                appState.push(DesktopRoute.Detail(target))
                                            }
                                        } else {
                                            val chs = appState.sqlDelight.getChapterItems(target.id)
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

                if (settings.showBecauseYouWatched && becauseAnchor != null && becauseItems.isNotEmpty()) {
                    val isAnimeAnchor = becauseAnchor.mediaType == MediaType.ANIME
                    val bywKey = if (isAnimeAnchor) "because_you_watched" else "because_you_read"
                    val bywFallback = if (isAnimeAnchor) "Because you watched %s" else "Because you read %s"
                    item {
                        HomeSectionHeader(
                            stringRes(bywKey, bywFallback, becauseAnchor.effectiveTitle),
                        )
                        DesktopHorizontalCarousel {
                            items(becauseItems.distinctBy { it.key }, key = { "byw_${it.key}" }) { rec ->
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
                            items(recommendedItems.distinctBy { it.key }, key = { "rec_${it.key}" }) { rec ->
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

                if (settings.showHomeRecentUpdates && recentUpdates.isNotEmpty()) {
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
                                        val entry = libraryById[upd.mediaType to upd.entryId]
                                            ?: appState.sqlDelight.getEntryById(
                                                upd.entryId,
                                                upd.mediaType,
                                                appState.extrasStore,
                                            )
                                            ?: return@HomeUpdateCard
                                        if (upd.mediaType == MediaType.ANIME) {
                                            val eps = appState.sqlDelight.getEpisodeItems(entry.id)
                                            val ep = eps.firstOrNull { it.id == upd.itemId }
                                            if (ep != null) {
                                                appState.openPlayer(entry, ep, eps)
                                            } else {
                                                appState.push(DesktopRoute.Detail(entry))
                                            }
                                        } else {
                                            val chs = appState.sqlDelight.getChapterItems(entry.id)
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

                if (settings.showHomeUpcoming && upcomingSoon.isNotEmpty()) {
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
                            items(upcomingSoon, key = {
                                "air_${it.entry.mediaType}_${it.entry.id}_${it.releaseDate}"
                            }) { up ->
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
