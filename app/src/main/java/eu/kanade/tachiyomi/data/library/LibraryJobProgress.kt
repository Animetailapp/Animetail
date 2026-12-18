package eu.kanade.tachiyomi.data.library

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Progress of the library jobs that run in the background (updates, syncs, backups and restores),
 * for the in-app progress banner. The jobs report here next to their notifications; the banner only
 * reads [state].
 */
@Inject
@SingleIn(AppScope::class)
class LibraryJobProgress {

    private val mutableState = MutableStateFlow(LibraryJobState())
    val state: StateFlow<LibraryJobState> = mutableState.asStateFlow()

    private val nothingDueEvents = MutableSharedFlow<LibraryUpdateKind>(extraBufferCapacity = 1)

    /** Manual updates that found no entry to check, for the library screen to say so. */
    val nothingDue: SharedFlow<LibraryUpdateKind> = nothingDueEvents.asSharedFlow()

    /** Returns `false` when no library screen is listening, so the job can tell the user itself. */
    fun reportNothingDue(kind: LibraryUpdateKind): Boolean {
        if (nothingDueEvents.subscriptionCount.value == 0) return false
        return nothingDueEvents.tryEmit(kind)
    }

    fun reportUpdate(kind: LibraryUpdateKind, progress: LibraryUpdateProgress) {
        mutableState.update { it.withUpdate(kind, progress.withEstimateFrom(it.updateOf(kind))) }
    }

    fun finishUpdate(kind: LibraryUpdateKind) {
        mutableState.update { it.withUpdate(kind, null) }
    }

    fun setSyncing(syncing: Boolean) {
        mutableState.update { it.copy(syncing = syncing) }
    }

    // The automatic and a manual backup can run at once; the banner stays until the last one ends.
    fun startBackup() {
        mutableState.update { it.copy(runningBackups = it.runningBackups + 1) }
    }

    fun finishBackup() {
        mutableState.update { it.copy(runningBackups = (it.runningBackups - 1).coerceAtLeast(0)) }
    }

    fun reportRestore(progress: RestoreProgress) {
        mutableState.update { it.copy(restore = progress) }
    }

    fun finishRestore() {
        mutableState.update { it.copy(restore = null) }
    }
}

/**
 * A backup being restored. A sync applies the remote data the same way, so it reports here too.
 * It has no titles: the entries may belong to a secret category that isn't restored yet.
 *
 * @property isSync the restore applies synced data rather than a backup file.
 */
data class RestoreProgress(
    val isSync: Boolean,
    val current: Int = 0,
    val total: Int = 0,
) {
    /** Share restored, or `null` while the restorer hasn't counted what it restores yet. */
    val fraction: Float? get() = if (total <= 0) null else (current.toFloat() / total).coerceIn(0f, 1f)
}

/** The jobs the banner names, the one shown first when several run at once first. */
enum class LibraryJobKind { RESTORE, BACKUP, UPDATE, SYNC }

enum class LibraryUpdateKind { ANIME, MANGA }

/**
 * @property completed entries already checked.
 * @property total entries this update checks.
 * @property updatingTitles entries being checked right now.
 * @property withNewItems checked entries that got new episodes or chapters.
 * @property failed checked entries whose update failed.
 * @property startedAt when the update started, in epoch milliseconds.
 * @property reportedAt when this progress was reported, in epoch milliseconds.
 * @property estimatedEndAt when the update should end, in epoch milliseconds; see [withEstimateFrom].
 * @property recentCompletions when the last entries finished, oldest first, starting from [startedAt].
 */
data class LibraryUpdateProgress(
    val completed: Int,
    val total: Int,
    val updatingTitles: List<String>,
    val withNewItems: Int = 0,
    val failed: Int = 0,
    val startedAt: Long = 0L,
    val reportedAt: Long = startedAt,
    val estimatedEndAt: Long? = null,
    val recentCompletions: List<Long> = emptyList(),
) {
    val fraction: Float get() = if (total == 0) 0f else (completed.toFloat() / total).coerceIn(0f, 1f)

    private val left: Int get() = (total - completed).coerceAtLeast(0)

    /** Time between the recent entries finishing, or `null` before the first one. */
    private val recentPace: Long?
        get() = recentCompletions.takeIf { it.size > 1 }?.let { (it.last() - it.first()) / (it.size - 1) }

    /** Time left until [estimatedEndAt], or `null` until the first entry is checked. */
    fun remainingMillis(now: Long): Long? = estimatedEndAt?.let { (it - now).coerceAtLeast(0) }

    /**
     * Whether the estimated end passed with entries still left: the slow ones are taking longer
     * than the pace said, and the next entry to finish gives a new estimate.
     */
    fun isOverdue(now: Long): Boolean = estimatedEndAt?.let { now >= it && left > 0 } ?: false

    /**
     * This progress with an end estimate that doesn't jump around. Sources are checked several at a
     * time and the last ones left are usually the slowest, so the pace comes from the latest entries
     * rather than the whole run. The job also reports when an entry starts and entries finish in
     * bursts, so the estimate only moves when an entry is done, and only moves later when it was
     * clearly too early.
     */
    fun withEstimateFrom(previous: LibraryUpdateProgress?): LibraryUpdateProgress {
        val sameRun = previous?.takeIf { it.startedAt == startedAt }
        if (completed == 0) return copy(estimatedEndAt = null, recentCompletions = listOf(startedAt))
        if (sameRun != null && completed <= sameRun.completed) {
            return copy(estimatedEndAt = sameRun.estimatedEndAt, recentCompletions = sameRun.recentCompletions)
        }

        val finishedNow = completed - (sameRun?.completed ?: 0)
        val times = (sameRun?.recentCompletions ?: listOf(startedAt)) + List(finishedNow) { reportedAt }
        val withTimes = copy(recentCompletions = times.takeLast(PACE_WINDOW + 1))
        val fresh = reportedAt + (withTimes.recentPace ?: 0L) * left
        val current = sameRun?.estimatedEndAt
        val end = when {
            current == null || fresh <= current -> fresh
            fresh - current > laterTolerance(current - reportedAt) -> fresh
            else -> current
        }
        return withTimes.copy(estimatedEndAt = end)
    }

    private fun laterTolerance(remaining: Long): Long =
        maxOf(MIN_LATER_TOLERANCE_MS, remaining.coerceAtLeast(0) * LATER_TOLERANCE_PERCENT / 100)

    private companion object {
        const val PACE_WINDOW = 10
        const val MIN_LATER_TOLERANCE_MS = 10_000L
        const val LATER_TOLERANCE_PERCENT = 20
    }
}

data class LibraryJobState(
    val animeUpdate: LibraryUpdateProgress? = null,
    val mangaUpdate: LibraryUpdateProgress? = null,
    val syncing: Boolean = false,
    val runningBackups: Int = 0,
    val restore: RestoreProgress? = null,
) {
    val backingUp: Boolean get() = runningBackups > 0

    val isUpdating: Boolean get() = animeUpdate != null || mangaUpdate != null

    /** Whether the banner can stop what runs; backups and restores of a file aren't cancelled from it. */
    val isCancellable: Boolean get() = isUpdating || syncing

    val isIdle: Boolean get() = running.isEmpty()

    /** The running jobs, in the order of [LibraryJobKind]. */
    val running: List<LibraryJobKind>
        get() = LibraryJobKind.entries.filter {
            when (it) {
                LibraryJobKind.RESTORE -> restore != null

                LibraryJobKind.BACKUP -> backingUp

                LibraryJobKind.UPDATE -> isUpdating

                // A sync applies its data as a restore, which already shows as "syncing".
                LibraryJobKind.SYNC -> syncing && restore?.isSync != true
            }
        }

    /** Share done of [kind], or `null` when that job doesn't report one. */
    fun fractionOf(kind: LibraryJobKind): Float? = when (kind) {
        LibraryJobKind.RESTORE -> restore?.fraction
        LibraryJobKind.UPDATE -> updateFraction.takeIf { isUpdating }
        LibraryJobKind.BACKUP, LibraryJobKind.SYNC -> null
    }

    /** Share of every running update that is done, as one value in 0..1. */
    val updateFraction: Float
        get() {
            val updates = listOfNotNull(animeUpdate, mangaUpdate)
            val total = updates.sumOf { it.total }
            if (total == 0) return 0f
            return (updates.sumOf { it.completed }.toFloat() / total).coerceIn(0f, 1f)
        }

    fun updateOf(kind: LibraryUpdateKind): LibraryUpdateProgress? = when (kind) {
        LibraryUpdateKind.ANIME -> animeUpdate
        LibraryUpdateKind.MANGA -> mangaUpdate
    }

    fun withUpdate(kind: LibraryUpdateKind, progress: LibraryUpdateProgress?): LibraryJobState = when (kind) {
        LibraryUpdateKind.ANIME -> copy(animeUpdate = progress)
        LibraryUpdateKind.MANGA -> copy(mangaUpdate = progress)
    }
}
