package eu.kanade.tachiyomi.data.library

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Limits a database flow to one value every [interval] while [jobs] has something running, since those jobs
 * write entry after entry and each write would load the whole library again. The last change is never lost: the
 * query waits for the collector, and it runs again right away once the jobs end.
 */
fun <T> Flow<T>.pacedDuring(jobs: StateFlow<LibraryJobState>, interval: Duration = 1.seconds): Flow<T> =
    transform { value ->
        emit(value)
        withTimeoutOrNull(interval) { jobs.first { it.isIdle } }
    }
