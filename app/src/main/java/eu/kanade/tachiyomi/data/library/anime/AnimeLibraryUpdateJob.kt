package eu.kanade.tachiyomi.data.library.anime

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.widget.Toast
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkQuery
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import aniyomi.util.nullIfBlank
import dev.zacsweers.metro.Inject
import eu.kanade.domain.sync.SyncPreferences
import eu.kanade.tachiyomi.animesource.UnmeteredSource
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.library.AutomaticJobTurns
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.library.LibraryUpdateError
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import eu.kanade.tachiyomi.data.library.LibraryUpdateKind
import eu.kanade.tachiyomi.data.library.LibraryUpdateProgress
import eu.kanade.tachiyomi.data.library.UpdatingEntries
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.data.track.TrackStatus
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import eu.kanade.tachiyomi.util.storage.getUriCompat
import eu.kanade.tachiyomi.util.system.createFileInCacheDir
import eu.kanade.tachiyomi.util.system.isConnectedToWifi
import eu.kanade.tachiyomi.util.system.isRunning
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import mihon.domain.items.episode.interactor.FilterEpisodesForDownload
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.AnimeFetchInterval
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.model.NoEpisodesException
import tachiyomi.domain.items.season.interactor.GetAnimeSeasonsByParentId
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.anime.model.AnimeGroupLibraryMode
import tachiyomi.domain.library.anime.model.AnimeLibraryGroup
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_ONLY_ON_WIFI
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_HAS_UNVIEWED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_VIEWED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_OUTSIDE_RELEASE_PERIOD
import tachiyomi.domain.library.service.isExpectedReleaseDay
import tachiyomi.domain.library.service.isNothingDue
import tachiyomi.domain.source.anime.model.AnimeSourceNotInstalledException
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.io.File
import java.time.Instant
import java.time.ZonedDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class AnimeLibraryUpdateJob(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var sourceManager: AnimeSourceManager

    @Inject private lateinit var libraryPreferences: LibraryPreferences

    @Inject private lateinit var downloadManager: AnimeDownloadManager

    @Inject private lateinit var getLibraryAnime: GetLibraryAnime

    @Inject private lateinit var getAnimeCategories: GetAnimeCategories

    @Inject private lateinit var getAnime: GetAnime

    @Inject private lateinit var getTracks: GetAnimeTracks

    @Inject private lateinit var animeFetchInterval: AnimeFetchInterval

    @Inject private lateinit var filterEpisodesForDownload: FilterEpisodesForDownload

    @Inject private lateinit var getAnimeSeasonsByParentId: GetAnimeSeasonsByParentId

    @Inject private lateinit var updateAnimeFromRemote: UpdateAnimeFromRemote

    @Inject private lateinit var notifier: AnimeLibraryUpdateNotifier

    @Inject private lateinit var libraryJobProgress: LibraryJobProgress

    @Inject private lateinit var jobTurns: AutomaticJobTurns

    @Inject private lateinit var updateErrorLog: LibraryUpdateErrorLog

    private var animeToUpdate: List<LibraryAnime> = mutableListOf()

    private val skippedUpdates = mutableListOf<Pair<Anime, String?>>()
    private var skippedByReleasePeriod = 0

    private var startedAt = 0L

    override suspend fun doWork(): Result {
        graph.inject(this)

        val automatic = tags.contains(WORK_NAME_AUTO)
        jobTurns.awaitAppLoaded(automatic)

        if (automatic) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                val restrictions = libraryPreferences.autoUpdateDeviceRestrictions.get()
                if ((DEVICE_ONLY_ON_WIFI in restrictions) && !context.isConnectedToWifi()) {
                    return Result.retry()
                }
            }
        }

        try {
            setForeground(getForegroundInfo())
        } catch (e: IllegalStateException) {
            logcat(LogPriority.ERROR, e) { "Not allowed to set foreground job" }
        }

        return jobTurns.run(automatic) { updateLibrary() }
    }

    private suspend fun updateLibrary(): Result {
        startedAt = System.currentTimeMillis()
        libraryPreferences.lastUpdatedTimestamp.set(Instant.now().toEpochMilli())

        val categoryId = inputData.getLong(KEY_CATEGORY, -1L)
        // SY -->
        val group = inputData.getInt(KEY_GROUP, AnimeLibraryGroup.BY_DEFAULT)
        val groupExtra = inputData.getString(KEY_GROUP_EXTRA)
        // SY <--

        // WorkManager can start the app just for this job, before the extensions are loaded
        sourceManager.isInitialized.first { it }
        addAnimeToQueue(categoryId, group, groupExtra)

        // Entries checked earlier today aren't due again, so a second manual update can find nothing
        // to check and end without a sign of having run.
        if (isNothingDue(animeToUpdate.size, skippedByReleasePeriod) && !tags.contains(WORK_NAME_AUTO) &&
            !libraryJobProgress.reportNothingDue(LibraryUpdateKind.ANIME)
        ) {
            withUIContext { context.toast(TLMR.strings.library_update_nothing_due, Toast.LENGTH_LONG) }
        }

        return withIOContext {
            try {
                updateEpisodeList()
                Result.success()
            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Assume success although cancelled
                    Result.success()
                } else {
                    logcat(LogPriority.ERROR, e)
                    Result.failure()
                }
            } finally {
                notifier.cancelProgressNotification()
                libraryJobProgress.finishUpdate(LibraryUpdateKind.ANIME)
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        return ForegroundInfo(
            Notifications.ID_LIBRARY_PROGRESS,
            notifier.progressNotificationBuilder.build(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    // A season isn't filed in categories itself, it's as secret as the anime it belongs to
    private fun categoriesOf(anime: Anime): Flow<List<Category>> {
        val ownCategories = getAnimeCategories.subscribe(anime.id)
        val parentId = anime.parentId ?: return ownCategories
        return combine(ownCategories, getAnimeCategories.subscribe(parentId), List<Category>::plus)
    }

    private suspend fun secretEntryIds(): Set<Long> {
        val rows = getLibraryAnime.await()
        val visibleIds = SecretCategoryFilter.withoutSecretEntries(
            allCategories = getAnimeCategories.await(),
            rows = rows,
            entryId = { it.id },
            categoryId = { it.category },
        ).mapTo(HashSet()) { it.id }
        return rows.mapTo(HashSet()) { it.id } - visibleIds
    }

    // A season has no library row of its own, it's as secret as the anime it belongs to
    private fun Anime.isSecret(secretIds: Set<Long>): Boolean = id in secretIds || parentId in secretIds

    /**
     * Adds list of anime to be updated.
     *
     * @param categoryId the ID of the category to update, or -1 if no category specified.
     */
    @Suppress("MagicNumber", "LongMethod", "CyclomaticComplexMethod", "ComplexCondition")
    private suspend fun addAnimeToQueue(categoryId: Long, group: Int, groupExtra: String?) {
        val libraryAnime = getLibraryAnime.await()

        // SY -->
        val groupAnimeLibraryUpdateType = libraryPreferences.groupAnimeLibraryUpdateType.get()
        // SY <--

        val listToUpdate = if (categoryId != -1L) {
            libraryAnime.filter { it.category == categoryId }
        } else if (
            group == AnimeLibraryGroup.BY_DEFAULT ||
            groupAnimeLibraryUpdateType == AnimeGroupLibraryMode.GLOBAL ||
            (
                groupAnimeLibraryUpdateType == AnimeGroupLibraryMode.ALL_BUT_UNGROUPED &&
                    group == AnimeLibraryGroup.UNGROUPED
                )
        ) {
            val categoriesToUpdate = libraryPreferences.animeUpdateCategories.get().map { it.toLong() }
            val includedAnime = if (categoriesToUpdate.isNotEmpty()) {
                libraryAnime.filter { it.category in categoriesToUpdate }
            } else {
                libraryAnime
            }

            val categoriesToExclude = libraryPreferences.animeUpdateCategoriesExclude.get().map { it.toLong() }
            val excludedAnimeIds = if (categoriesToExclude.isNotEmpty()) {
                libraryAnime.filter { it.category in categoriesToExclude }.map { it.anime.id }
            } else {
                emptyList()
            }

            includedAnime
                .filterNot { it.anime.id in excludedAnimeIds }
        } else {
            when (group) {
                AnimeLibraryGroup.BY_TRACK_STATUS -> {
                    val trackingExtra = groupExtra?.toIntOrNull() ?: -1
                    val tracks = runBlocking { getTracks.await() }.groupBy { it.animeId }

                    libraryAnime.filter { (anime) ->
                        val status = tracks[anime.id]?.firstNotNullOfOrNull { track ->
                            TrackStatus.parseTrackerStatus(track.trackerId, track.status)
                        } ?: TrackStatus.OTHER
                        status.int == trackingExtra.toLong()
                    }
                }

                AnimeLibraryGroup.BY_SOURCE -> {
                    val sourceExtra = groupExtra?.nullIfBlank()?.toIntOrNull()
                    val source = libraryAnime.map { it.anime.source }
                        .distinct()
                        .sorted()
                        .getOrNull(sourceExtra ?: -1)

                    if (source != null) libraryAnime.filter { it.anime.source == source } else emptyList()
                }

                AnimeLibraryGroup.BY_TAG -> {
                    val tagExtra = groupExtra?.nullIfBlank()?.toIntOrNull()
                    val tag = libraryAnime.map { it.anime.genre }
                        .distinct()
                        .getOrNull(tagExtra ?: -1)

                    if (tag != null) libraryAnime.filter { it.anime.genre == tag } else emptyList()
                }

                AnimeLibraryGroup.BY_STATUS -> {
                    val statusExtra = groupExtra?.toLongOrNull() ?: -1
                    libraryAnime.filter {
                        it.anime.status == statusExtra
                    }
                }

                AnimeLibraryGroup.UNGROUPED -> libraryAnime

                else -> libraryAnime
            }
            // SY <--
        }

        val includeSeasons = libraryPreferences.updateSeasonOnLibraryUpdate.get()
        val lastToUpdateWithSeasons = listToUpdate.flatMap { libAnime ->
            when (libAnime.anime.fetchType) {
                FetchType.Seasons -> {
                    if (includeSeasons) {
                        val seasons = getAnimeSeasonsByParentId.await(libAnime.anime.id)
                        seasons
                            .filter { s ->
                                s.anime.fetchType == FetchType.Episodes && !s.anime.favorite
                            }
                            .map { it.toLibraryAnime() }
                    } else {
                        emptyList()
                    }
                }

                FetchType.Episodes -> listOf(libAnime)
            }
        }

        val manual = !tags.contains(WORK_NAME_AUTO)
        val restrictions = libraryPreferences.entryUpdateRestrictions(
            manual = manual,
            checkEveryEntry = inputData.getBoolean(KEY_CHECK_EVERY_ENTRY, false),
        )
        val now = ZonedDateTime.now()
        val (_, fetchWindowUpperBound) = animeFetchInterval.getWindow(now)
        fun outsideReleasePeriod(entry: LibraryAnime): Boolean {
            if (entry.anime.nextUpdate <= fetchWindowUpperBound) return false
            return !manual ||
                !isExpectedReleaseDay(entry.latestUpload, entry.anime.fetchInterval, now.toLocalDate(), now.zone)
        }

        skippedByReleasePeriod = 0
        animeToUpdate = lastToUpdateWithSeasons
            // SY -->
            .distinctBy { it.anime.id }
            // SY <--
            .filter {
                when {
                    it.anime.updateStrategy != AnimeUpdateStrategy.ALWAYS_UPDATE -> {
                        skippedUpdates.add(
                            it.anime to context.stringResource(MR.strings.skipped_reason_not_always_update),
                        )
                        false
                    }

                    ENTRY_NON_COMPLETED in restrictions && it.anime.status.toInt() == SAnime.COMPLETED -> {
                        skippedUpdates.add(
                            it.anime to context.stringResource(MR.strings.skipped_reason_completed),
                        )
                        false
                    }

                    ENTRY_HAS_UNVIEWED in restrictions && it.unseenCount != 0L -> {
                        skippedUpdates.add(
                            it.anime to context.stringResource(MR.strings.skipped_reason_not_caught_up),
                        )
                        false
                    }

                    ENTRY_NON_VIEWED in restrictions && it.totalCount > 0L && !it.hasStarted -> {
                        skippedUpdates.add(
                            it.anime to context.stringResource(MR.strings.skipped_reason_not_started),
                        )
                        false
                    }

                    ENTRY_OUTSIDE_RELEASE_PERIOD in restrictions && outsideReleasePeriod(it) -> {
                        skippedByReleasePeriod++
                        skippedUpdates.add(
                            it.anime to context.stringResource(MR.strings.skipped_reason_not_in_release_period),
                        )
                        false
                    }

                    else -> true
                }
            }
            .sortedBy { it.anime.title }
        // Warn when excessively checking a single source
        val maxUpdatesFromSource = animeToUpdate
            .groupBy { it.anime.source + (0..4).random() }
            .filterKeys { sourceManager.get(it) !is UnmeteredSource }
            .maxOfOrNull { it.value.size } ?: 0
        if (maxUpdatesFromSource > ANIME_PER_SOURCE_QUEUE_WARNING_THRESHOLD) {
            notifier.showQueueSizeWarningNotificationIfNeeded(animeToUpdate)
        }

        if (skippedUpdates.isNotEmpty()) {
            logcat {
                skippedUpdates
                    .groupBy { it.second }
                    .map { (reason, entries) -> "$reason: [${entries.map { it.first.title }.sorted().joinToString()}]" }
                    .joinToString()
            }
        }
    }

    /**
     * Method that updates anime in [animeToUpdate]. It's called in a background thread, so it's safe
     * to do heavy operations or network calls here.
     * For each anime it calls [updateAnime] and updates the notification showing the current
     * progress.
     *
     * @return an observable delivering the progress of each update.
     */
    @Suppress("MagicNumber", "LongMethod")
    private suspend fun updateEpisodeList() {
        val semaphore = Semaphore(5)
        val progressCount = AtomicInteger(0)
        val newUpdates = CopyOnWriteArrayList<Pair<Anime, Array<Episode>>>()
        val failedUpdates = CopyOnWriteArrayList<Pair<Anime, String?>>()
        val checkedIds = ConcurrentHashMap.newKeySet<Long>()
        val currentlyUpdatingAnime = UpdatingEntries(::categoriesOf) { updatingAnime ->
            showProgress(updatingAnime, progressCount.get(), newUpdates, failedUpdates)
        }
        val hasDownloads = AtomicBoolean(false)
        val fetchWindow = animeFetchInterval.getWindow(ZonedDateTime.now())

        coroutineScope {
            animeToUpdate.groupBy { it.anime.source }.values
                .sortedByDescending { it.size }
                .map { animeInSource ->
                    async {
                        semaphore.withPermit {
                            animeInSource.forEach { libraryAnime ->
                                val anime = libraryAnime.anime
                                ensureActive()

                                // Don't continue to update if anime is not in library
                                if (anime.parentId == null && getAnime.await(anime.id)?.favorite != true) {
                                    return@forEach
                                }

                                withUpdateNotification(currentlyUpdatingAnime, progressCount, anime) {
                                    try {
                                        val newEpisodes = updateAnime(anime, fetchWindow)
                                            .sortedByDescending { it.sourceOrder }

                                        if (newEpisodes.isNotEmpty()) {
                                            val episodesToDownload = filterEpisodesForDownload.await(anime, newEpisodes)

                                            if (episodesToDownload.isNotEmpty()) {
                                                downloadEpisodes(anime, episodesToDownload)
                                                hasDownloads.set(true)
                                            }

                                            libraryPreferences.newAnimeUpdatesCount
                                                .getAndSet { it + newEpisodes.size }

                                            // Convert to the anime that contains new episodes
                                            newUpdates.add(anime to newEpisodes.toTypedArray())
                                        }
                                    } catch (e: Throwable) {
                                        val errorMessage = when (e) {
                                            is NoEpisodesException -> context.stringResource(
                                                AYMR.strings.no_episodes_error,
                                            )

                                            // failedUpdates will already have the source, don't need to copy it into the message
                                            is AnimeSourceNotInstalledException -> context.stringResource(
                                                MR.strings.loader_not_implemented_error,
                                            )

                                            else -> e.message
                                        }
                                        failedUpdates.add(anime to errorMessage)
                                    }
                                    checkedIds.add(anime.id)
                                }
                            }
                        }
                    }
                }
                .awaitAll()
        }

        notifier.cancelProgressNotification()
        libraryJobProgress.finishUpdate(LibraryUpdateKind.ANIME)

        if (newUpdates.isNotEmpty()) {
            // Entries in a secret category update quietly, their titles and covers would give them away
            val secretIds = secretEntryIds()
            newUpdates.filterNot { it.first.isSecret(secretIds) }
                .takeIf { it.isNotEmpty() }
                ?.let { notifier.showUpdateNotifications(it) }
            if (hasDownloads.get()) {
                downloadManager.startDownloads()
            }
        }

        // Neither the error list nor the notification's report may name entries in a secret category
        val visibleFailures = if (failedUpdates.isEmpty()) {
            emptyList()
        } else {
            val secretIds = secretEntryIds()
            failedUpdates.filterNot { it.first.isSecret(secretIds) }
        }
        recordErrors(checkedIds, visibleFailures)

        if (visibleFailures.isNotEmpty()) {
            val errorFile = writeErrorFile(visibleFailures)
            notifier.showUpdateErrorNotification(
                visibleFailures.size,
                errorFile.getUriCompat(context),
            )
        }

        // Scheduled updates skip the same entries every time, so only the ones the user starts tell
        if (
            skippedUpdates.isNotEmpty() &&
            !tags.contains(WORK_NAME_AUTO) &&
            libraryPreferences.notifySkippedUpdates.get()
        ) {
            showSkippedNotification()
        }
    }

    private fun recordErrors(checkedIds: Set<Long>, failedUpdates: List<Pair<Anime, String?>>) {
        val now = System.currentTimeMillis()
        val failures = failedUpdates
            .map { (anime, message) ->
                LibraryUpdateError(
                    entryId = anime.id,
                    parentId = anime.parentId,
                    type = LibraryUpdateError.EntryType.ANIME,
                    title = anime.title,
                    sourceId = anime.source,
                    sourceName = sourceManager.getOrStub(anime.source).name,
                    thumbnailUrl = anime.thumbnailUrl,
                    coverLastModified = anime.coverLastModified,
                    message = message ?: context.stringResource(MR.strings.unknown_error),
                    time = now,
                )
            }
        updateErrorLog.record(LibraryUpdateError.EntryType.ANIME, checkedIds, failures)
    }

    private suspend fun showSkippedNotification() {
        val secretIds = secretEntryIds()
        val visible = skippedUpdates.filterNot { it.first.isSecret(secretIds) }.takeIf { it.isNotEmpty() } ?: return
        writeSkippedFile(visible)?.let { file ->
            notifier.showSkippedNotification(visible.map { it.second }, file.getUriCompat(context))
        }
    }

    /** Writes the titles an update skipped, by reason, to the cache dir. */
    private fun writeSkippedFile(skipped: List<Pair<Anime, String?>>): File? = runCatching {
        context.createFileInCacheDir("animetail_update_skipped.txt").apply {
            bufferedWriter().use { out ->
                skipped.groupBy({ it.second }, { it.first.title }).forEach { (reason, titles) ->
                    out.write("! $reason\n")
                    titles.sorted().forEach { out.write("    - $it\n") }
                    out.write("\n")
                }
            }
        }
    }.getOrNull()

    private suspend fun downloadEpisodes(anime: Anime, episodes: List<Episode>) {
        // We don't want to start downloading while the library is updating, because websites
        // may don't like it and they could ban the user.
        downloadManager.downloadEpisodesByPriority(anime, episodes, autoStart = false, automatic = true)
    }

    /**
     * Updates the episodes for the given anime and adds them to the database.
     *
     * @param anime the anime to update.
     * @return a pair of the inserted and removed episodes.
     */
    private suspend fun updateAnime(anime: Anime, fetchWindow: Pair<Long, Long>): List<Episode> {
        val source = sourceManager.getOrStub(anime.source)

        val update = updateAnimeFromRemote.awaitEpisodesUpdate(
            source = source,
            anime = anime,
            fetchDetails = libraryPreferences.autoUpdateMetadata.get(),
            fetchEpisodes = true,
            fetchWindow = fetchWindow,
        )
            .getOrThrow()

        return if (update.anime.favorite) update.newEpisodes else emptyList()
    }

    private fun showProgress(
        updatingAnime: List<Anime>,
        completed: Int,
        newUpdates: Collection<*>,
        failedUpdates: Collection<*>,
    ) {
        notifier.showProgressNotification(updatingAnime, completed, animeToUpdate.size)
        libraryJobProgress.reportUpdate(
            LibraryUpdateKind.ANIME,
            LibraryUpdateProgress(
                completed = completed,
                total = animeToUpdate.size,
                updatingTitles = updatingAnime.map { it.title },
                withNewItems = newUpdates.size,
                failed = failedUpdates.size,
                startedAt = startedAt,
                reportedAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun withUpdateNotification(
        updatingAnime: UpdatingEntries<Anime>,
        completed: AtomicInteger,
        anime: Anime,
        block: suspend () -> Unit,
    ) = updatingAnime.during(anime) {
        block()
        currentCoroutineContext().ensureActive()
        completed.getAndIncrement()
    }

    /**
     * Writes basic file of update errors to cache dir.
     */
    private fun writeErrorFile(errors: List<Pair<Anime, String?>>): File {
        try {
            if (errors.isNotEmpty()) {
                val file = context.createFileInCacheDir("animetail_update_errors.txt")
                file.bufferedWriter().use { out ->
                    out.write(
                        context.stringResource(MR.strings.library_errors_help, ERROR_LOG_HELP_URL) + "\n\n",
                    )
                    // Error file format:
                    // ! Error
                    //   # Source
                    //     - Anime
                    errors.groupBy({ it.second }, { it.first }).forEach { (error, animes) ->
                        out.write("\n! ${error}\n")
                        animes.groupBy { it.source }.forEach { (srcId, animes) ->
                            val source = sourceManager.getOrStub(srcId)
                            out.write("  # $source\n")
                            animes.forEach {
                                out.write("    - ${it.title}\n")
                            }
                        }
                    }
                }
                return file
            }
        } catch (_: Exception) {}
        return File("")
    }

    companion object {
        private const val TAG = "AnimeLibraryUpdate"
        private const val WORK_NAME_AUTO = "AnimeLibraryUpdate-auto"
        private const val WORK_NAME_MANUAL = "AnimeLibraryUpdate-manual"

        private const val ERROR_LOG_HELP_URL = "https://aniyomi.org/docs/guides/troubleshooting/"

        private const val ANIME_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 60

        /**
         * Key for category to update.
         */
        private const val KEY_CATEGORY = "animeCategory"

        // SY -->

        /**
         * Key for group to update.
         */
        const val KEY_GROUP = "group"
        const val KEY_GROUP_EXTRA = "group_extra"

        private const val KEY_CHECK_EVERY_ENTRY = "check_every_entry"
        // SY <--

        fun cancelAllWorks(context: Context) {
            context.workManager.cancelAllWorkByTag(TAG)
        }

        fun setupTask(
            context: Context,
            prefInterval: Int? = null,
        ) {
            val preferences = context.appGraph.libraryPreferences
            val interval = prefInterval ?: preferences.autoUpdateInterval.get()
            if (interval > 0) {
                val restrictions = preferences.autoUpdateDeviceRestrictions.get()
                val networkType = if (DEVICE_NETWORK_NOT_METERED in restrictions) {
                    NetworkType.UNMETERED
                } else {
                    NetworkType.CONNECTED
                }
                val networkRequestBuilder = NetworkRequest.Builder()
                if (DEVICE_ONLY_ON_WIFI in restrictions) {
                    networkRequestBuilder.addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                }
                if (DEVICE_NETWORK_NOT_METERED in restrictions) {
                    networkRequestBuilder.addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                }
                val constraints = Constraints.Builder()
                    // 'networkRequest' only applies to Android 9+, otherwise 'networkType' is used
                    .setRequiredNetworkRequest(networkRequestBuilder.build(), networkType)
                    .setRequiresCharging(DEVICE_CHARGING in restrictions)
                    .setRequiresBatteryNotLow(true)
                    .build()

                val request = PeriodicWorkRequestBuilder<AnimeLibraryUpdateJob>(
                    interval.toLong(),
                    TimeUnit.HOURS,
                    10,
                    TimeUnit.MINUTES,
                )
                    .addTag(TAG)
                    .addTag(WORK_NAME_AUTO)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                    .build()

                context.workManager.enqueueUniquePeriodicWork(
                    WORK_NAME_AUTO,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            } else {
                context.workManager.cancelUniqueWork(WORK_NAME_AUTO)
            }
        }

        @Suppress("ReturnCount")
        fun startNow(
            context: Context,
            category: Category? = null,
            // SY -->
            group: Int = AnimeLibraryGroup.BY_DEFAULT,
            groupExtra: String? = null,
            // SY <--
            checkEveryEntry: Boolean = false,
        ): Boolean {
            val wm = context.workManager
            // Check if the AnimeLibraryUpdateJob is already running
            if (wm.isRunning(TAG)) {
                // Already running either as a scheduled or manual job
                return false
            }

            val inputData = workDataOf(
                KEY_CATEGORY to category?.id,
                // SY -->
                KEY_GROUP to group,
                KEY_GROUP_EXTRA to groupExtra,
                KEY_CHECK_EVERY_ENTRY to checkEveryEntry,
                // SY <--
            )

            val syncPreferences: SyncPreferences = context.appGraph.syncPreferences
            val syncEnabled = syncPreferences.isSyncEnabled()
            val syncBefore = syncEnabled && syncPreferences.syncOnLibraryUpdate().get()
            val syncAfter = syncEnabled && syncPreferences.syncAfterLibraryUpdate().get()
            if (syncBefore && SyncDataJob.isRunning(context)) return false

            val updateRequest = OneTimeWorkRequestBuilder<AnimeLibraryUpdateJob>()
                .addTag(TAG)
                .addTag(WORK_NAME_MANUAL)
                .setInputData(inputData)
                .build()
            // One unique chain, so cancelling the update also drops the syncs around it.
            var work = if (syncBefore) {
                wm.beginUniqueWork(WORK_NAME_MANUAL, ExistingWorkPolicy.KEEP, SyncDataJob.chainedRequest())
                    .then(updateRequest)
            } else {
                wm.beginUniqueWork(WORK_NAME_MANUAL, ExistingWorkPolicy.KEEP, updateRequest)
            }
            if (syncAfter) work = work.then(SyncDataJob.chainedRequest())
            work.enqueue()

            return true
        }

        fun stop(context: Context) {
            val wm = context.workManager
            // A manual update can wait behind a sync and have another one queued after it; cancelling
            // the unique work drops the whole chain.
            wm.cancelUniqueWork(WORK_NAME_MANUAL)
            val workQuery = WorkQuery.Builder.fromTags(listOf(TAG))
                .addStates(listOf(WorkInfo.State.RUNNING))
                .build()
            wm.getWorkInfos(workQuery).get()
                // Should only return one work but just in case
                .forEach {
                    wm.cancelWorkById(it.id)

                    // Re-enqueue cancelled scheduled work
                    if (it.tags.contains(WORK_NAME_AUTO)) {
                        setupTask(context)
                    }
                }
        }
    }
}
