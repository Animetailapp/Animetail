package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration

class DownloadStalledException(timeout: Duration) : IOException("No download progress for $timeout")

/**
 * Runs [block] and fails it with [DownloadStalledException] if it doesn't report progress, by
 * calling the function it receives, for [timeout]. That function can be called from any thread.
 */
internal suspend fun <T> withProgressTimeout(
    timeout: Duration,
    block: suspend (onProgress: () -> Unit) -> T,
): T = coroutineScope {
    val progress = Channel<Unit>(Channel.CONFLATED)
    val watchdog = launch {
        while (true) {
            withTimeoutOrNull(timeout) { progress.receive() } ?: throw DownloadStalledException(timeout)
        }
    }
    try {
        block { progress.trySend(Unit) }
    } finally {
        watchdog.cancel()
    }
}

class LinkTimeoutException(timeout: Duration) : IOException("No video link after $timeout")

/**
 * Runs [block], which gets a video's links from its source, and fails it with
 * [LinkTimeoutException] after [timeout]. An extractor that never answers would otherwise hold
 * the download's slot forever, and the downloads queued behind it would never start.
 */
internal suspend fun <T> withLinkTimeout(timeout: Duration, block: suspend () -> T): T {
    return try {
        withTimeout(timeout) { block() }
    } catch (_: TimeoutCancellationException) {
        throw LinkTimeoutException(timeout)
    }
}
