package com.animetail.desktop.extensions

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.updateEntryExtras
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.library.LibraryJobState
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import eu.kanade.tachiyomi.data.library.UpdatingEntries
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import tachiyomi.domain.items.chapter.service.ChapterRecognition
import tachiyomi.domain.items.episode.service.EpisodeRecognition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.atomic.AtomicInteger
import eu.kanade.tachiyomi.data.library.isExpectedReleaseDay as androidIsExpectedReleaseDay
import eu.kanade.tachiyomi.data.library.isNothingDue as androidIsNothingDue

data class LibraryUpdateProgress(
    val isRunning: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val currentTitle: String = "",
    val errorsCount: Int = 0,
    val newItemsCount: Int = 0,
    val skippedCount: Int = 0,
    val startedAtMillis: Long = 0L,
)

data class RestrictionFilterResult(
    val eligible: List<MediaEntry>,
    val skipped: List<MediaEntry>,
    val skippedByReleasePeriod: List<MediaEntry> = emptyList(),
    val skippedByOtherRestrictions: List<MediaEntry> = emptyList(),
)

/**
 * Smart library update scheduling logic matching Android commits #668 and #669:
 * - Uses tracker `nextAiringTime` for anime when enabled and still in the future.
 * - Falls back to the median gap between recent release days anchored on the newest release
 *   (or `lastUpdatedAt` when available).
 */
object SmartUpdateSchedule {
    private const val SECONDS_TO_MILLIS_THRESHOLD = 10_000_000_000L
    private const val MILLIS_PER_DAY = 86_400_000L
    private const val MIN_INTERVAL_DAYS = 1
    private const val MAX_INTERVAL_DAYS = 28
    private const val DEFAULT_ONGOING_INTERVAL_DAYS = 7
    private const val RECENT_RELEASES = 5

    /** Normalizes epoch seconds (AniList convention) or milliseconds to epoch milliseconds. */
    fun normalizeEpochMillis(raw: Long): Long {
        if (raw <= 0L) return 0L
        return if (raw < SECONDS_TO_MILLIS_THRESHOLD) raw * 1000L else raw
    }

    /** Computes median gap in days between recent distinct upload dates, ignoring 1-day batches if possible. */
    fun estimateIntervalDays(
        uploadTimestampsMillis: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int? {
        val days: List<LocalDate> = uploadTimestampsMillis
            .asSequence()
            .filter { it > 0L }
            .map { Instant.ofEpochMilli(normalizeEpochMillis(it)).atZone(zoneId).toLocalDate() }
            .distinct()
            .sortedDescending()
            .take(RECENT_RELEASES + 1)
            .toList()
        if (days.size < 2) return null
        val gaps = days.zipWithNext { newer, older ->
            ChronoUnit.DAYS.between(older, newer).toInt()
        }.filter { it > 0 }
        if (gaps.isEmpty()) return null
        val regularGaps = gaps.filter { it > 1 }.ifEmpty { gaps }.sorted()
        return regularGaps[(regularGaps.size - 1) / 2].coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)
    }

    /**
     * Computes the next expected update check timestamp (in epoch millis), or `null` if unknown.
     *
     * Priority:
     * 1. For ANIME with [smartAiringEnabled] and a tracker airing time strictly newer than `lastUpdatedAt`
     *    (commit #669), return that exact airing time (whether upcoming or just aired).
     * 2. Anchor on `latestReleaseMillis` when `lastUpdatedAt <= 0` (commit #668), otherwise `lastUpdatedAt`,
     *    plus the estimated release interval (defaulting to 7 days for ongoing series without history).
     */
    fun computeNextExpectedUpdateMillis(
        entry: MediaEntry,
        uploadTimestampsMillis: List<Long>,
        trackerAiringTimeRaw: Long,
        smartAiringEnabled: Boolean,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val airingMillis = normalizeEpochMillis(trackerAiringTimeRaw)
        if (entry.mediaType == MediaType.ANIME && smartAiringEnabled && airingMillis > 0L) {
            if (airingMillis > nowMillis || airingMillis > entry.lastUpdatedAt) {
                return airingMillis
            }
        }

        val newestReleaseMillis = uploadTimestampsMillis
            .asSequence()
            .map(::normalizeEpochMillis)
            .filter { it > 0L }
            .maxOrNull() ?: 0L

        val anchorMillis = when {
            entry.lastUpdatedAt > 0L -> maxOf(entry.lastUpdatedAt, newestReleaseMillis)
            newestReleaseMillis > 0L -> newestReleaseMillis
            else -> return null
        }

        val intervalDays = estimateIntervalDays(uploadTimestampsMillis, zoneId)
            ?: if (entry.status == MediaStatus.ONGOING || entry.status == MediaStatus.UPCOMING) {
                DEFAULT_ONGOING_INTERVAL_DAYS
            } else {
                return null
            }

        return anchorMillis + intervalDays * MILLIS_PER_DAY
    }

    /**
     * Returns `true` when [entry] should be skipped because its next expected release/airing time
     * has not arrived yet. Never skips an entry that has never been checked (`lastUpdatedAt <= 0`).
     */
    fun shouldSkipOutsideInterval(
        entry: MediaEntry,
        uploadTimestampsMillis: List<Long>,
        trackerAiringTimeRaw: Long,
        smartAiringEnabled: Boolean,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val nextExpected = computeNextExpectedUpdateMillis(
            entry = entry,
            uploadTimestampsMillis = uploadTimestampsMillis,
            trackerAiringTimeRaw = trackerAiringTimeRaw,
            smartAiringEnabled = smartAiringEnabled,
            nowMillis = nowMillis,
            zoneId = zoneId,
        ) ?: return false

        // Always allow updating if the entry has never been updated and has no future tracker airing time
        val airingMillis = normalizeEpochMillis(trackerAiringTimeRaw)
        val hasFutureAiring = entry.mediaType == MediaType.ANIME && smartAiringEnabled && airingMillis > nowMillis
        if (entry.lastUpdatedAt <= 0L && !hasFutureAiring) return false

        return nowMillis < nextExpected
    }

    /**
     * Exact port of Android `ExpectedReleaseDay.kt`:
     * Whether [today] is a day an entry's next episode or chapter should come out, or the day after (`<= 1`).
     */
    fun isExpectedReleaseDay(
        latestUploadMillis: Long,
        intervalDays: Int,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean = androidIsExpectedReleaseDay(
        latestUpload = latestUploadMillis,
        interval = intervalDays,
        today = today,
        zone = zoneId,
    )

    /**
     * Exact port of Android `NothingDue.kt`:
     * True only when the release period is the sole reason the update queue is empty.
     */
    fun isNothingDue(queuedCount: Int, skippedByReleasePeriod: Int): Boolean =
        androidIsNothingDue(queuedCount, skippedByReleasePeriod)

    private const val UPDATE_STRATEGY_ONLY_FETCH_ONCE = 1

    /**
     * Returns IDs of unseen episodes whose positive `episodeNumber` (or recognized number from title via
     * [EpisodeRecognition]) matches another already-seen episode (`pref_mark_duplicate_seen_episode_seen` parity).
     */
    fun computeDuplicateSeenEpisodeIds(episodes: List<EpisodeItem>, animeTitle: String = ""): Set<Long> {
        fun effectiveNumber(ep: EpisodeItem): Double =
            if (ep.episodeNumber >= 0.0) {
                ep.episodeNumber
            } else {
                EpisodeRecognition.parseEpisodeNumber(animeTitle, ep.name, ep.episodeNumber).toDouble()
            }
        val seenNumbers = episodes
            .filter { it.seen }
            .map { effectiveNumber(it) }
            .filter { it >= 0.0 }
            .toHashSet()
        if (seenNumbers.isEmpty()) return emptySet()
        return episodes
            .filter { !it.seen && effectiveNumber(it).let { n -> n >= 0.0 && n in seenNumbers } }
            .mapTo(linkedSetOf()) { it.id }
    }

    /**
     * Returns IDs of unread chapters whose positive `chapterNumber` (or recognized number from title via
     * [ChapterRecognition]) matches another already-read chapter (`pref_mark_duplicate_read_chapter_read` parity).
     */
    fun computeDuplicateReadChapterIds(chapters: List<ChapterItem>, mangaTitle: String = ""): Set<Long> {
        fun effectiveNumber(ch: ChapterItem): Double =
            if (ch.chapterNumber >= 0.0) {
                ch.chapterNumber
            } else {
                ChapterRecognition.parseChapterNumber(mangaTitle, ch.name, ch.chapterNumber).toDouble()
            }
        val readNumbers = chapters
            .filter { it.read }
            .map { effectiveNumber(it) }
            .filter { it >= 0.0 }
            .toHashSet()
        if (readNumbers.isEmpty()) return emptySet()
        return chapters
            .filter { !it.read && effectiveNumber(it).let { n -> n >= 0.0 && n in readNumbers } }
            .mapTo(linkedSetOf()) { it.id }
    }

    /** Returns true when an entry's `updateStrategy` is `ONLY_FETCH_ONCE` and it already has items fetched. */
    fun shouldSkipOnlyFetchOnce(updateStrategy: Int, totalItemCount: Int): Boolean =
        updateStrategy == UPDATE_STRATEGY_ONLY_FETCH_ONCE && totalItemCount > 0

    /**
     * Orders entries for library update: when [groupByCategoryOrSource] is true, groups entries by
     * primary category then source ID so related updates run cleanly together.
     */
    fun orderEntriesForUpdate(
        entries: List<MediaEntry>,
        groupByCategoryOrSource: Boolean,
    ): List<MediaEntry> {
        if (!groupByCategoryOrSource) return entries
        return entries.sortedWith(
            compareBy<MediaEntry>(
                { it.categoryIds.minOrNull() ?: Long.MAX_VALUE },
                { it.sourceId },
                { it.effectiveTitle.lowercase() },
            ),
        )
    }
}

class LibraryUpdater(
    private val scope: CoroutineScope,
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore,
    private val extensionManager: ExtensionManager,
    private val settingsProvider: (() -> AppSettings)? = null,
    private val onUpdateFinished: ((newItemsCount: Int) -> Unit)? = null,
    private val onNewItems: ((MediaEntry, List<EpisodeItem>, List<ChapterItem>) -> Unit)? = null,
) {
    /** Optional callback invoked when scheduled/manual restrictions skip entries and `notifySkippedUpdates` is on. */
    @Volatile
    var onSkippedEntries: ((skippedCount: Int) -> Unit)? = null

    /** Optional callback invoked when a manual update skips every entry solely due to release period (`NothingDue.kt`). */
    @Volatile
    var onNothingDue: ((MediaType?) -> Unit)? = null

    private val _progress = MutableStateFlow(LibraryUpdateProgress())
    val progress: StateFlow<LibraryUpdateProgress> = _progress.asStateFlow()

    val jobProgress: LibraryJobProgress = LibraryJobProgress()
    val updatingEntries: UpdatingEntries = UpdatingEntries()
    private val errorLog: LibraryUpdateErrorLog = LibraryUpdateErrorLog(extrasStore)

    @Volatile
    private var activeJob: Job? = null

    fun filterWithSkippedCount(
        entries: List<MediaEntry>,
        nowMillis: Long = System.currentTimeMillis(),
        isManual: Boolean = false,
    ): RestrictionFilterResult {
        val s = settingsProvider?.invoke() ?: return RestrictionFilterResult(entries, emptyList())
        val included = s.libraryUpdateIncludedCategories
        val excluded = s.libraryUpdateExcludedCategories
        val respectReleaseInterval =
            s.libraryUpdateSkipOutsideInterval && !(isManual && s.manualUpdateIgnoresReleasePeriod)
        val airingTimes = if (s.libraryUpdateSmartAiring || respectReleaseInterval) {
            runCatching {
                extrasStore.getAllAiringTimes().associateBy { Triple(it.mediaType, it.sourceId, it.url) }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val updateStrategies = runCatching { sqlDelight.getAllEntryUpdateStrategies() }.getOrDefault(emptyMap())
        val eligible = mutableListOf<MediaEntry>()
        val skipped = mutableListOf<MediaEntry>()
        val skippedByRelease = mutableListOf<MediaEntry>()
        val skippedByOther = mutableListOf<MediaEntry>()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        for (entry in entries) {
            val strategy = updateStrategies[entry.mediaType to entry.id] ?: 0
            val skipOther = when {
                SmartUpdateSchedule.shouldSkipOnlyFetchOnce(strategy, entry.totalCount) -> true

                included.isNotEmpty() && entry.categoryIds.none { it in included } -> true

                excluded.isNotEmpty() && entry.categoryIds.any { it in excluded } -> true

                s.libraryUpdateOnlyOngoing &&
                    entry.status != MediaStatus.ONGOING &&
                    entry.status != MediaStatus.UPCOMING -> true

                s.libraryUpdateSkipCompleted &&
                    (entry.status == MediaStatus.COMPLETED || entry.status == MediaStatus.PUBLISHING_FINISHED) -> true

                s.libraryUpdateSkipNotStarted &&
                    entry.totalCount > 0 &&
                    entry.unreadOrUnseenCount >= entry.totalCount -> true

                s.libraryUpdateSkipWithUnread && entry.unreadOrUnseenCount > 0 -> true

                else -> false
            }
            if (skipOther) {
                skipped += entry
                skippedByOther += entry
                continue
            }

            if (respectReleaseInterval) {
                val uploadTimestamps = if (entry.mediaType == MediaType.ANIME) {
                    sqlDelight.getEpisodeItems(entry.id).map { ep ->
                        ep.dateUploadOverride.takeIf { it > 0L } ?: ep.dateUpload.takeIf { it > 0L } ?: ep.dateFetch
                    }
                } else {
                    sqlDelight.getChapterItems(entry.id).map { ch ->
                        ch.dateUploadOverride.takeIf { it > 0L } ?: ch.dateUpload.takeIf { it > 0L } ?: ch.dateFetch
                    }
                }
                val airingRaw = airingTimes[Triple(entry.mediaType, entry.sourceId, entry.url)]?.nextAiringTime ?: 0L
                val newestRelease = uploadTimestamps
                    .asSequence()
                    .map(SmartUpdateSchedule::normalizeEpochMillis)
                    .maxOrNull() ?: 0L
                val intervalDays = SmartUpdateSchedule.estimateIntervalDays(uploadTimestamps, zone) ?: 0
                val isExpectedDay = isManual &&
                    SmartUpdateSchedule.isExpectedReleaseDay(newestRelease, intervalDays, today, zone)
                val skipBySchedule = !isExpectedDay && SmartUpdateSchedule.shouldSkipOutsideInterval(
                    entry = entry,
                    uploadTimestampsMillis = uploadTimestamps,
                    trackerAiringTimeRaw = airingRaw,
                    smartAiringEnabled = s.libraryUpdateSmartAiring,
                    nowMillis = nowMillis,
                    zoneId = zone,
                )
                if (skipBySchedule) {
                    skipped += entry
                    skippedByRelease += entry
                    continue
                }
            }
            eligible += entry
        }
        return RestrictionFilterResult(
            eligible = eligible,
            skipped = skipped,
            skippedByReleasePeriod = skippedByRelease,
            skippedByOtherRestrictions = skippedByOther,
        )
    }

    fun applyRestrictions(
        entries: List<MediaEntry>,
        nowMillis: Long = System.currentTimeMillis(),
        isManual: Boolean = false,
    ): List<MediaEntry> = filterWithSkippedCount(entries, nowMillis = nowMillis, isManual = isManual).eligible

    fun startGlobalUpdate(mediaType: MediaType? = null, isManual: Boolean = true) {
        val s = settingsProvider?.invoke()
        val allEntries = sqlDelight.getLibraryEntries(mediaType, extrasStore)
        val result = filterWithSkippedCount(allEntries, isManual = isManual)
        val shouldGroup = when (mediaType) {
            MediaType.ANIME -> s?.animeLibraryGroupUpdates == true
            MediaType.MANGA -> s?.mangaLibraryGroupUpdates == true
            null -> (s?.animeLibraryGroupUpdates == true) || (s?.mangaLibraryGroupUpdates == true)
        }
        val ordered = SmartUpdateSchedule.orderEntriesForUpdate(result.eligible, shouldGroup)
        if (isManual && SmartUpdateSchedule.isNothingDue(ordered.size, result.skippedByReleasePeriod.size)) {
            jobProgress.emitNothingDue(mediaType)
            onNothingDue?.invoke(mediaType)
        } else {
            jobProgress.clearNothingDue()
        }
        launchUpdate(
            ordered,
            mediaType = mediaType,
            skippedCount = result.skipped.size,
            skippedByReleasePeriod = result.skippedByReleasePeriod.size,
        )
    }

    fun startCategoryUpdate(mediaType: MediaType, categoryId: Long, isManual: Boolean = true) {
        val s = settingsProvider?.invoke()
        val categoryEntries = sqlDelight.getLibraryEntries(mediaType, extrasStore).filter { entry ->
            if (categoryId == 0L) {
                entry.categoryIds.isEmpty()
            } else {
                categoryId in entry.categoryIds
            }
        }
        val result = filterWithSkippedCount(categoryEntries, isManual = isManual)
        val shouldGroup = if (mediaType == MediaType.ANIME) {
            s?.animeLibraryGroupUpdates == true
        } else {
            s?.mangaLibraryGroupUpdates == true
        }
        val ordered = SmartUpdateSchedule.orderEntriesForUpdate(result.eligible, shouldGroup)
        if (isManual && SmartUpdateSchedule.isNothingDue(ordered.size, result.skippedByReleasePeriod.size)) {
            jobProgress.emitNothingDue(mediaType)
            onNothingDue?.invoke(mediaType)
        } else {
            jobProgress.clearNothingDue()
        }
        launchUpdate(
            ordered,
            mediaType = mediaType,
            skippedCount = result.skipped.size,
            skippedByReleasePeriod = result.skippedByReleasePeriod.size,
        )
    }

    /** Manual override matching Android `library_menu_check_every_entry`: checks all entries ignoring release interval. */
    fun startCheckEverythingUpdate(mediaType: MediaType? = null) {
        val s = settingsProvider?.invoke()
        val allEntries = sqlDelight.getLibraryEntries(mediaType, extrasStore)
        val included = s?.libraryUpdateIncludedCategories.orEmpty()
        val excluded = s?.libraryUpdateExcludedCategories.orEmpty()
        val eligible = allEntries.filter { entry ->
            if (included.isNotEmpty() && entry.categoryIds.none { it in included }) return@filter false
            if (excluded.isNotEmpty() && entry.categoryIds.any { it in excluded }) return@filter false
            if (s?.libraryUpdateOnlyOngoing == true &&
                entry.status != MediaStatus.ONGOING &&
                entry.status != MediaStatus.UPCOMING
            ) {
                return@filter false
            }
            if (s?.libraryUpdateSkipCompleted == true &&
                (entry.status == MediaStatus.COMPLETED || entry.status == MediaStatus.PUBLISHING_FINISHED)
            ) {
                return@filter false
            }
            true
        }
        val shouldGroup = when (mediaType) {
            MediaType.ANIME -> s?.animeLibraryGroupUpdates == true
            MediaType.MANGA -> s?.mangaLibraryGroupUpdates == true
            null -> (s?.animeLibraryGroupUpdates == true) || (s?.mangaLibraryGroupUpdates == true)
        }
        jobProgress.clearNothingDue()
        launchUpdate(
            SmartUpdateSchedule.orderEntriesForUpdate(eligible, shouldGroup),
            mediaType = mediaType,
            skippedCount = allEntries.size - eligible.size,
        )
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        updatingEntries.clear()
        _progress.value = _progress.value.copy(isRunning = false, currentTitle = "")
        jobProgress.update(jobProgress.state.value.copy(isRunning = false, currentTitle = ""))
    }

    private fun launchUpdate(
        entries: List<MediaEntry>,
        mediaType: MediaType? = null,
        skippedCount: Int = 0,
        skippedByReleasePeriod: Int = 0,
    ) {
        if (activeJob?.isActive == true) return
        val s = settingsProvider?.invoke()
        if (skippedCount > 0 && s?.notifySkippedUpdates == true) {
            onSkippedEntries?.invoke(skippedCount)
        }
        if (entries.isEmpty()) {
            _progress.value = LibraryUpdateProgress(
                isRunning = false,
                current = 0,
                total = 0,
                skippedCount = skippedCount,
            )
            jobProgress.update(
                LibraryJobState(
                    isRunning = false,
                    mediaType = mediaType,
                    current = 0,
                    total = 0,
                    skippedByReleasePeriod = skippedByReleasePeriod,
                ),
            )
            return
        }
        val startedAt = System.currentTimeMillis()
        activeJob = scope.launch(Dispatchers.IO) {
            val semaphore = Semaphore(MAX_CONCURRENCY)
            val completed = AtomicInteger(0)
            val errors = AtomicInteger(0)
            val addedItems = AtomicInteger(0)
            val total = entries.size

            _progress.value = LibraryUpdateProgress(
                isRunning = true,
                current = 0,
                total = total,
                currentTitle = entries.first().effectiveTitle,
                skippedCount = skippedCount,
                startedAtMillis = startedAt,
            )
            jobProgress.update(
                LibraryJobState(
                    isRunning = true,
                    mediaType = mediaType,
                    current = 0,
                    total = total,
                    currentTitle = entries.first().effectiveTitle,
                    skippedByReleasePeriod = skippedByReleasePeriod,
                ),
            )

            try {
                coroutineScope {
                    entries.map { entry ->
                        async {
                            semaphore.withPermit {
                                updateSingleEntry(entry, errors, addedItems)
                                val done = completed.incrementAndGet()
                                _progress.value = LibraryUpdateProgress(
                                    isRunning = true,
                                    current = done,
                                    total = total,
                                    currentTitle = entry.effectiveTitle,
                                    errorsCount = errors.get(),
                                    newItemsCount = addedItems.get(),
                                    skippedCount = skippedCount,
                                    startedAtMillis = startedAt,
                                )
                                jobProgress.update(
                                    LibraryJobState(
                                        isRunning = true,
                                        mediaType = mediaType,
                                        current = done,
                                        total = total,
                                        currentTitle = entry.effectiveTitle,
                                        skippedByReleasePeriod = skippedByReleasePeriod,
                                        errorsCount = errors.get(),
                                    ),
                                )
                            }
                        }
                    }.awaitAll()
                }
            } catch (_: CancellationException) {
                // Stopped by caller
            } finally {
                updatingEntries.clear()
                sqlDelight.triggerRefresh()
                val newTotal = addedItems.get()
                _progress.value = LibraryUpdateProgress(
                    isRunning = false,
                    current = completed.get(),
                    total = total,
                    currentTitle = "",
                    errorsCount = errors.get(),
                    newItemsCount = newTotal,
                    skippedCount = skippedCount,
                    startedAtMillis = startedAt,
                )
                jobProgress.update(
                    LibraryJobState(
                        isRunning = false,
                        mediaType = mediaType,
                        current = completed.get(),
                        total = total,
                        currentTitle = "",
                        skippedByReleasePeriod = skippedByReleasePeriod,
                        errorsCount = errors.get(),
                    ),
                )
                onUpdateFinished?.invoke(newTotal)
            }
        }
    }

    private suspend fun updateSingleEntry(
        entry: MediaEntry,
        errors: AtomicInteger,
        addedItems: AtomicInteger,
        depth: Int = 0,
    ) {
        updatingEntries.add(entry.id)
        try {
            val s = settingsProvider?.invoke()
            val shouldRefreshMeta = s?.libraryAutoRefreshMetadata ?: true
            val refreshedDetails = if (shouldRefreshMeta) {
                runCatching { extensionManager.refreshEntryDetails(entry) }
                    .getOrDefault(entry)
                    .copy(lastUpdatedAt = System.currentTimeMillis())
            } else {
                entry.copy(lastUpdatedAt = System.currentTimeMillis())
            }
            sqlDelight.upsertEntry(refreshedDetails)
            sqlDelight.updateEntryExtras(refreshedDetails, extrasStore) {
                it.copy(lastUpdatedAt = refreshedDetails.lastUpdatedAt)
            }

            if (entry.mediaType == MediaType.ANIME) {
                val existingUrls = sqlDelight.getEpisodeItems(entry.id).mapTo(hashSetOf()) { it.url }
                val fetched = extensionManager.fetchEpisodes(refreshedDetails)
                if (fetched.isNotEmpty()) {
                    val newEpisodes = fetched.filter { it.url !in existingUrls }
                    sqlDelight.upsertEpisodesByAnimeId(entry.id, fetched)
                    if (s?.markDuplicateSeenEpisodeSeen == true) {
                        val allEps = sqlDelight.getEpisodeItems(entry.id)
                        SmartUpdateSchedule.computeDuplicateSeenEpisodeIds(
                            allEps,
                            entry.effectiveTitle,
                        ).forEach { dupId ->
                            sqlDelight.updateEpisodeById(dupId, seen = true)
                        }
                    }
                    if (newEpisodes.isNotEmpty()) {
                        addedItems.addAndGet(newEpisodes.size)
                        onNewItems?.invoke(refreshedDetails, newEpisodes, emptyList())
                    }
                }
                // Update child season entries when enabled (limit recursion depth to prevent cycles)
                val shouldUpdateSeasons = (s?.updateSeasonsOnUpdate == true) ||
                    (shouldRefreshMeta && s?.updateSeasonsOnRefresh == true)
                if (shouldUpdateSeasons && depth == 0 &&
                    refreshedDetails.fetchType.equals("SEASONS", ignoreCase = true)
                ) {
                    val children = sqlDelight.getLibraryEntries(MediaType.ANIME, extrasStore).filter {
                        it.parentId ==
                            entry.id
                    }
                    children.forEach { child ->
                        updateSingleEntry(child, errors, addedItems, depth = 1)
                    }
                }
            } else {
                val existingUrls = sqlDelight.getChapterItems(entry.id).mapTo(hashSetOf()) { it.url }
                val fetched = extensionManager.fetchChapters(refreshedDetails)
                if (fetched.isNotEmpty()) {
                    val newChapters = fetched.filter { it.url !in existingUrls }
                    sqlDelight.upsertChaptersByMangaId(entry.id, fetched)
                    if (s?.markDuplicateReadChapterRead == true) {
                        val allChs = sqlDelight.getChapterItems(entry.id)
                        SmartUpdateSchedule.computeDuplicateReadChapterIds(
                            allChs,
                            entry.effectiveTitle,
                        ).forEach { dupId ->
                            sqlDelight.updateChapterById(dupId, read = true)
                        }
                    }
                    if (newChapters.isNotEmpty()) {
                        addedItems.addAndGet(newChapters.size)
                        onNewItems?.invoke(refreshedDetails, emptyList(), newChapters)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors.incrementAndGet()
            errorLog.record(
                entryId = entry.id,
                entryTitle = entry.effectiveTitle,
                mediaType = entry.mediaType,
                sourceId = entry.sourceId,
                error = e,
            )
        } finally {
            updatingEntries.remove(entry.id)
        }
    }

    companion object {
        private const val MAX_CONCURRENCY = 3
    }
}
