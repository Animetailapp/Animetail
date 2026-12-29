package eu.kanade.tachiyomi.data.library

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.AutomaticJobsMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * Keeps the updates, syncs and backups that start on their own from competing with the app while it
 * opens, and with each other. The ones the user starts never wait.
 */
@Inject
@SingleIn(AppScope::class)
class AutomaticJobTurns(
    private val libraryPreferences: LibraryPreferences,
) {
    private val turn = Mutex()
    private val runningManualJobs = MutableStateFlow(0)

    /**
     * Suspends an [automatic] job until the app has loaded: while it does, its main thread is too busy
     * to answer at once. A device that never gets there only holds the job for [MAX_LOAD_TIME].
     */
    suspend fun awaitAppLoaded(automatic: Boolean, mainThreadLag: suspend () -> Duration = ::measureMainThreadLag) {
        if (!automatic || !libraryPreferences.delayJobsOnAppStart.get()) return
        withTimeoutOrNull(MAX_LOAD_TIME) {
            var quickAnswers = 0
            while (quickAnswers < QUICK_ANSWERS_WHEN_LOADED) {
                delay(CHECK_INTERVAL)
                quickAnswers = if (mainThreadLag() < QUICK_ANSWER) quickAnswers + 1 else 0
            }
        }
    }

    /** Runs [job] at once, or after the jobs already running when it's [automatic]. */
    suspend fun <T> run(automatic: Boolean, job: suspend () -> T): T = when {
        !automatic -> runManual(job)

        libraryPreferences.automaticJobsMode.get() == AutomaticJobsMode.QUEUED -> turn.withLock {
            runningManualJobs.first { it == 0 }
            job()
        }

        else -> job()
    }

    private suspend fun <T> runManual(job: suspend () -> T): T {
        runningManualJobs.update { it + 1 }
        return try {
            job()
        } finally {
            runningManualJobs.update { it - 1 }
        }
    }

    private companion object {
        const val QUICK_ANSWERS_WHEN_LOADED = 4
        val CHECK_INTERVAL = 250.milliseconds
        val QUICK_ANSWER = 50.milliseconds
        val MAX_LOAD_TIME = 10.seconds

        suspend fun measureMainThreadLag(): Duration = measureTime { withContext(Dispatchers.Main) {} }
    }
}
