package eu.kanade.tachiyomi.data.library.manga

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
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import aniyomi.util.nullIfBlank
import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.entries.manga.model.toSManga
import eu.kanade.domain.items.chapter.interactor.SyncChaptersWithSource
import eu.kanade.domain.items.chapter.model.toSChapter
import eu.kanade.domain.sync.SyncPreferences
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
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
import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.UpdateStrategy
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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import mihon.domain.items.chapter.interactor.FilterChaptersForDownload
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.MangaFetchInterval
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.NoChaptersException
import tachiyomi.domain.library.manga.LibraryManga
import tachiyomi.domain.library.manga.model.MangaGroupLibraryMode
import tachiyomi.domain.library.manga.model.MangaLibraryGroup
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
import tachiyomi.domain.source.manga.model.SourceNotInstalledException
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Clock

class MangaLibraryUpdateJob(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var sourceManager: MangaSourceManager

    @Inject private lateinit var libraryPreferences: LibraryPreferences

    @Inject private lateinit var downloadManager: MangaDownloadManager

    @Inject private lateinit var coverCache: MangaCoverCache

    @Inject private lateinit var getLibraryManga: GetLibraryManga

    @Inject private lateinit var getMangaCategories: GetMangaCategories

    @Inject private lateinit var getManga: GetManga

    @Inject private lateinit var updateManga: UpdateManga

    @Inject private lateinit var syncChaptersWithSource: SyncChaptersWithSource

    @Inject private lateinit var getTracks: GetMangaTracks

    @Inject private lateinit var mangaFetchInterval: MangaFetchInterval

    @Inject private lateinit var filterChaptersForDownload: FilterChaptersForDownload

    @Inject private lateinit var getChaptersByMangaId: GetChaptersByMangaId

    @Inject private lateinit var notifier: MangaLibraryUpdateNotifier

    @Inject private lateinit var libraryJobProgress: LibraryJobProgress

    @Inject private lateinit var jobTurns: AutomaticJobTurns

    @Inject private lateinit var updateErrorLog: LibraryUpdateErrorLog

    private var mangaToUpdate: List<LibraryManga> = mutableListOf()

    private val skippedUpdates = mutableListOf<Pair<Manga, String?>>()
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

            // Find a running manual worker. If exists, try again later
            if (context.workManager.isRunning(WORK_NAME_MANUAL)) {
                return Result.retry()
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
        libraryPreferences.lastUpdatedTimestamp.set(Clock.System.now().toEpochMilliseconds())

        val categoryId = inputData.getLong(KEY_CATEGORY, -1L)
        // SY -->
        val group = inputData.getInt(KEY_GROUP, MangaLibraryGroup.BY_DEFAULT)
        val groupExtra = inputData.getString(KEY_GROUP_EXTRA)
        // SY <--
        addMangaToQueue(categoryId, group, groupExtra)
        // Entries checked earlier today aren't due again, so a second manual update can find nothing
        // to check and end without a sign of having run.
        if (isNothingDue(mangaToUpdate.size, skippedByReleasePeriod) && !tags.contains(WORK_NAME_AUTO) &&
            !libraryJobProgress.reportNothingDue(LibraryUpdateKind.MANGA)
        ) {
            withUIContext { context.toast(TLMR.strings.library_update_nothing_due, Toast.LENGTH_LONG) }
        }

        return withIOContext {
            try {
                updateChapterList()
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
                libraryJobProgress.finishUpdate(LibraryUpdateKind.MANGA)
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

    private fun categoriesOf(manga: Manga): Flow<List<Category>> = getMangaCategories.subscribe(manga.id)

    private suspend fun secretEntryIds(): Set<Long> {
        val rows = getLibraryManga.await()
        val visibleIds = SecretCategoryFilter.withoutSecretEntries(
            allCategories = getMangaCategories.await(),
            rows = rows,
            entryId = { it.id },
            categoryId = { it.category },
        ).mapTo(HashSet()) { it.id }
        return rows.mapTo(HashSet()) { it.id } - visibleIds
    }

    /**
     * Adds list of manga to be updated.
     *
     * @param categoryId the ID of the category to update, or -1 if no category specified.
     */
    @Suppress("MagicNumber", "LongMethod", "CyclomaticComplexMethod", "ComplexCondition")
    private suspend fun addMangaToQueue(categoryId: Long, group: Int, groupExtra: String?) {
        val libraryManga = getLibraryManga.await()

        // SY -->
        val groupMangaLibraryUpdateType = libraryPreferences.groupMangaLibraryUpdateType.get()
        // SY <--

        val listToUpdate = if (categoryId != -1L) {
            libraryManga.filter { it.category == categoryId }
        } else if (
            group == MangaLibraryGroup.BY_DEFAULT ||
            groupMangaLibraryUpdateType == MangaGroupLibraryMode.GLOBAL ||
            (
                groupMangaLibraryUpdateType == MangaGroupLibraryMode.ALL_BUT_UNGROUPED &&
                    group == MangaLibraryGroup.UNGROUPED
                )
        ) {
            val categoriesToUpdate = libraryPreferences.updateCategories.get().map { it.toLong() }
            val includedManga = if (categoriesToUpdate.isNotEmpty()) {
                libraryManga.filter { it.category in categoriesToUpdate }
            } else {
                libraryManga
            }

            val categoriesToExclude = libraryPreferences.updateCategoriesExclude.get().map { it.toLong() }
            val excludedMangaIds = if (categoriesToExclude.isNotEmpty()) {
                libraryManga.filter { it.category in categoriesToExclude }.map { it.manga.id }
            } else {
                emptyList()
            }

            includedManga
                .filterNot { it.manga.id in excludedMangaIds }
        } else {
            when (group) {
                MangaLibraryGroup.BY_TRACK_STATUS -> {
                    val trackingExtra = groupExtra?.toIntOrNull() ?: -1
                    val tracks = runBlocking { getTracks.await() }.groupBy { it.mangaId }

                    libraryManga.filter { (manga) ->
                        val status = tracks[manga.id]?.firstNotNullOfOrNull { track ->
                            TrackStatus.parseTrackerStatus(track.trackerId, track.status)
                        } ?: TrackStatus.OTHER
                        status.int == trackingExtra.toLong()
                    }
                }

                MangaLibraryGroup.BY_SOURCE -> {
                    val sourceExtra = groupExtra?.nullIfBlank()?.toIntOrNull()
                    val source = libraryManga.map { it.manga.source }
                        .distinct()
                        .sorted()
                        .getOrNull(sourceExtra ?: -1)

                    if (source != null) libraryManga.filter { it.manga.source == source } else emptyList()
                }

                MangaLibraryGroup.BY_TAG -> {
                    val tagExtra = groupExtra?.nullIfBlank()?.toIntOrNull()
                    val tag = libraryManga.map { it.manga.genre }
                        .distinct()
                        .getOrNull(tagExtra ?: -1)
                    if (tag != null) libraryManga.filter { it.manga.genre == tag } else emptyList()
                }

                MangaLibraryGroup.BY_STATUS -> {
                    val statusExtra = groupExtra?.toLongOrNull() ?: -1
                    libraryManga.filter {
                        it.manga.status == statusExtra
                    }
                }

                MangaLibraryGroup.UNGROUPED -> libraryManga

                else -> libraryManga
            }
            // SY <--
        }

        val manual = !tags.contains(WORK_NAME_AUTO)
        val restrictions = libraryPreferences.entryUpdateRestrictions(
            manual = manual,
            checkEveryEntry = inputData.getBoolean(KEY_CHECK_EVERY_ENTRY, false),
        )
        val timeZone = TimeZone.currentSystemDefault()
        val (_, fetchWindowUpperBound) = mangaFetchInterval.getWindow(
            Clock.System.now().toLocalDateTime(timeZone).date,
            timeZone,
        )
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun outsideReleasePeriod(entry: LibraryManga): Boolean {
            if (entry.manga.nextUpdate <= fetchWindowUpperBound) return false
            return !manual || !isExpectedReleaseDay(entry.latestUpload, entry.manga.fetchInterval, today, zone)
        }

        skippedByReleasePeriod = 0
        mangaToUpdate = listToUpdate
            // SY -->
            .distinctBy { it.manga.id }
            // SY <--
            .filter {
                when {
                    it.manga.updateStrategy != UpdateStrategy.ALWAYS_UPDATE -> {
                        skippedUpdates.add(
                            it.manga to context.stringResource(MR.strings.skipped_reason_not_always_update),
                        )
                        false
                    }

                    ENTRY_NON_COMPLETED in restrictions && it.manga.status.toInt() == SManga.COMPLETED -> {
                        skippedUpdates.add(
                            it.manga to context.stringResource(MR.strings.skipped_reason_completed),
                        )
                        false
                    }

                    ENTRY_HAS_UNVIEWED in restrictions && it.unreadCount != 0L -> {
                        skippedUpdates.add(
                            it.manga to context.stringResource(MR.strings.skipped_reason_not_caught_up),
                        )
                        false
                    }

                    ENTRY_NON_VIEWED in restrictions && it.totalChapters > 0L && !it.hasStarted -> {
                        skippedUpdates.add(
                            it.manga to context.stringResource(MR.strings.skipped_reason_not_started),
                        )
                        false
                    }

                    ENTRY_OUTSIDE_RELEASE_PERIOD in restrictions && outsideReleasePeriod(it) -> {
                        skippedByReleasePeriod++
                        skippedUpdates.add(
                            it.manga to context.stringResource(MR.strings.skipped_reason_not_in_release_period),
                        )
                        false
                    }

                    else -> true
                }
            }
            .sortedBy { it.manga.title }

        // Warn when excessively checking a single source
        val maxUpdatesFromSource = mangaToUpdate
            .groupBy { it.manga.source }
            .filterKeys { sourceManager.get(it) !is UnmeteredSource }
            .maxOfOrNull { it.value.size } ?: 0
        if (maxUpdatesFromSource > MANGA_PER_SOURCE_QUEUE_WARNING_THRESHOLD) {
            notifier.showQueueSizeWarningNotificationIfNeeded(mangaToUpdate)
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
     * Method that updates manga in [mangaToUpdate]. It's called in a background thread, so it's safe
     * to do heavy operations or network calls here.
     * For each manga it calls [updateManga] and updates the notification showing the current
     * progress.
     *
     * @return an observable delivering the progress of each update.
     */
    @Suppress("MagicNumber", "LongMethod")
    private suspend fun updateChapterList() {
        val semaphore = Semaphore(5)
        val progressCount = AtomicInteger(0)
        val newUpdates = CopyOnWriteArrayList<Pair<Manga, Array<Chapter>>>()
        val failedUpdates = CopyOnWriteArrayList<Pair<Manga, String?>>()
        val checkedIds = ConcurrentHashMap.newKeySet<Long>()
        val currentlyUpdatingManga = UpdatingEntries(::categoriesOf) { updatingManga ->
            showProgress(updatingManga, progressCount.get(), newUpdates, failedUpdates)
        }
        val hasDownloads = AtomicBoolean(false)
        val timeZone = TimeZone.currentSystemDefault()
        val fetchWindow = mangaFetchInterval.getWindow(Clock.System.now().toLocalDateTime(timeZone).date, timeZone)

        coroutineScope {
            mangaToUpdate.groupBy { it.manga.source }.values
                .sortedByDescending { it.size }
                .map { mangaInSource ->
                    async {
                        semaphore.withPermit {
                            mangaInSource.forEach { libraryManga ->
                                val manga = libraryManga.manga
                                ensureActive()

                                // Don't continue to update if manga is not in library
                                if (getManga.await(manga.id)?.favorite != true) {
                                    return@forEach
                                }

                                withUpdateNotification(currentlyUpdatingManga, progressCount, manga) {
                                    try {
                                        val newChapters = updateManga(manga, fetchWindow)
                                            .sortedByDescending { it.sourceOrder }

                                        if (newChapters.isNotEmpty()) {
                                            val chaptersToDownload = filterChaptersForDownload.await(manga, newChapters)
                                            if (chaptersToDownload.isNotEmpty()) {
                                                downloadChapters(manga, chaptersToDownload)
                                                hasDownloads.set(true)
                                            }
                                            libraryPreferences.newMangaUpdatesCount
                                                .getAndSet { it + newChapters.size }

                                            // Convert to the manga that contains new chapters
                                            newUpdates.add(manga to newChapters.toTypedArray())
                                        }
                                    } catch (e: Throwable) {
                                        val errorMessage = when (e) {
                                            is NoChaptersException -> context.stringResource(
                                                MR.strings.no_chapters_error,
                                            )

                                            // failedUpdates will already have the source, don't need to copy it into the message
                                            is SourceNotInstalledException -> context.stringResource(
                                                MR.strings.loader_not_implemented_error,
                                            )

                                            else -> e.message
                                        }
                                        failedUpdates.add(manga to errorMessage)
                                    }
                                    checkedIds.add(manga.id)
                                }
                            }
                        }
                    }
                }
                .awaitAll()
        }

        notifier.cancelProgressNotification()
        libraryJobProgress.finishUpdate(LibraryUpdateKind.MANGA)

        if (newUpdates.isNotEmpty()) {
            // Entries in a secret category update quietly, their titles and covers would give them away
            val secretIds = secretEntryIds()
            newUpdates.filterNot { it.first.id in secretIds }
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
            failedUpdates.filterNot { it.first.id in secretIds }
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

    private suspend fun recordErrors(checkedIds: Set<Long>, failedUpdates: List<Pair<Manga, String?>>) {
        val now = System.currentTimeMillis()
        val failures = failedUpdates
            .map { (manga, message) ->
                LibraryUpdateError(
                    entryId = manga.id,
                    type = LibraryUpdateError.EntryType.MANGA,
                    title = manga.title,
                    sourceId = manga.source,
                    sourceName = sourceManager.getOrStub(manga.source).name,
                    thumbnailUrl = manga.thumbnailUrl,
                    coverLastModified = manga.coverLastModified,
                    message = message ?: context.stringResource(MR.strings.unknown_error),
                    time = now,
                )
            }
        updateErrorLog.record(LibraryUpdateError.EntryType.MANGA, checkedIds, failures)
    }

    private suspend fun showSkippedNotification() {
        val secretIds = secretEntryIds()
        val visible = skippedUpdates.filterNot { it.first.id in secretIds }.takeIf { it.isNotEmpty() } ?: return
        writeSkippedFile(visible)?.let { file ->
            notifier.showSkippedNotification(visible.map { it.second }, file.getUriCompat(context))
        }
    }

    /** Writes the titles an update skipped, by reason, to the cache dir. */
    private fun writeSkippedFile(skipped: List<Pair<Manga, String?>>): File? = runCatching {
        context.createFileInCacheDir("animetail_manga_update_skipped.txt").apply {
            bufferedWriter().use { out ->
                skipped.groupBy({ it.second }, { it.first.title }).forEach { (reason, titles) ->
                    out.write("! $reason\n")
                    titles.sorted().forEach { out.write("    - $it\n") }
                    out.write("\n")
                }
            }
        }
    }.getOrNull()

    private suspend fun downloadChapters(manga: Manga, chapters: List<Chapter>) {
        // We don't want to start downloading while the library is updating, because websites
        // may don't like it and they could ban the user.
        downloadManager.downloadChapters(manga, chapters, false)
    }

    /**
     * Updates the chapters    for the given manga and adds them to the database.
     *
     * @param manga the manga to update.
     * @return a pair of the inserted and removed chapters.
     */
    private suspend fun updateManga(manga: Manga, fetchWindow: Pair<Long, Long>): List<Chapter> {
        val source = sourceManager.getOrStub(manga.source)
        val currentChapters = getChaptersByMangaId.await(manga.id).map { it.toSChapter() }

        val mangaUpdate = source.getMangaUpdate(
            manga = manga.toSManga(),
            chapters = currentChapters,
            fetchDetails = libraryPreferences.autoUpdateMetadata.get(),
            fetchChapters = true,
        )

        updateManga.awaitUpdateFromSource(manga, mangaUpdate.manga, manualFetch = false, coverCache)

        // Get manga from database to account for if it was removed during the update and
        // to get latest data so it doesn't get overwritten later on
        val dbManga = getManga.await(manga.id)?.takeIf { it.favorite } ?: return emptyList()

        return syncChaptersWithSource.await(mangaUpdate.chapters, dbManga, source, false, fetchWindow)
    }

    private fun showProgress(
        updatingManga: List<Manga>,
        completed: Int,
        newUpdates: Collection<*>,
        failedUpdates: Collection<*>,
    ) {
        notifier.showProgressNotification(updatingManga, completed, mangaToUpdate.size)
        libraryJobProgress.reportUpdate(
            LibraryUpdateKind.MANGA,
            LibraryUpdateProgress(
                completed = completed,
                total = mangaToUpdate.size,
                updatingTitles = updatingManga.map { it.title },
                withNewItems = newUpdates.size,
                failed = failedUpdates.size,
                startedAt = startedAt,
                reportedAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun withUpdateNotification(
        updatingManga: UpdatingEntries<Manga>,
        completed: AtomicInteger,
        manga: Manga,
        block: suspend () -> Unit,
    ) = updatingManga.during(manga) {
        block()
        currentCoroutineContext().ensureActive()
        completed.getAndIncrement()
    }

    /**
     * Writes basic file of update errors to cache dir.
     */
    private suspend fun writeErrorFile(errors: List<Pair<Manga, String?>>): File {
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
                    //     - Manga
                    errors.groupBy({ it.second }, { it.first }).forEach { (error, mangas) ->
                        out.write("\n! ${error}\n")
                        mangas.groupBy { it.source }.forEach { (srcId, mangas) ->
                            val source = sourceManager.getOrStub(srcId)
                            out.write("  # $source\n")
                            mangas.forEach { manga ->
                                out.write("    - ${manga.title}\n")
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
        private const val TAG = "LibraryUpdate"
        private const val WORK_NAME_AUTO = "LibraryUpdate-auto"
        private const val WORK_NAME_MANUAL = "LibraryUpdate-manual"

        private const val ERROR_LOG_HELP_URL = "https://aniyomi.org/help/guides/troubleshooting"
        private const val MANGA_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 60

        /**
         * Key for category to update.
         */
        private const val KEY_CATEGORY = "category"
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
                val networkRequest = NetworkRequest.Builder().apply {
                    removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    if (DEVICE_ONLY_ON_WIFI in restrictions) {
                        addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    }
                    if (DEVICE_NETWORK_NOT_METERED in restrictions) {
                        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    }
                }
                    .build()
                val constraints = Constraints.Builder()
                    // 'networkRequest' only applies to Android 9+, otherwise 'networkType' is used
                    .setRequiredNetworkRequest(networkRequest, networkType)
                    .setRequiresCharging(DEVICE_CHARGING in restrictions)
                    .setRequiresBatteryNotLow(true)
                    .build()

                val request = PeriodicWorkRequestBuilder<MangaLibraryUpdateJob>(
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
            group: Int = MangaLibraryGroup.BY_DEFAULT,
            groupExtra: String? = null,
            // SY <--
            checkEveryEntry: Boolean = false,
        ): Boolean {
            val wm = context.workManager
            // Check if the MangaLibraryUpdateJob is already running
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

            val updateRequest = OneTimeWorkRequestBuilder<MangaLibraryUpdateJob>()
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
            val workManager = context.workManager
            // A manual update can wait behind a sync and have another one queued after it; cancelling
            // the unique work drops the whole chain.
            workManager.cancelUniqueWork(WORK_NAME_MANUAL)
            val workQuery = WorkQuery.Builder.fromTags(listOf(TAG))
                .addStates(listOf(WorkInfo.State.RUNNING))
                .build()
            workManager.getWorkInfos(workQuery).get()
                // Should only return one work but just in case
                .forEach {
                    workManager.cancelWorkById(it.id)

                    // Re-enqueue cancelled scheduled work
                    if (it.tags.contains(WORK_NAME_AUTO)) {
                        setupTask(context)
                    }
                }
        }
    }
}
