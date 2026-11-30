package eu.kanade.tachiyomi.data.download.anime

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Runs [block] with an executor whose one thread is started for this call and ends after it.
 *
 * FFmpegKit's ffprobe keeps the file name given with `-o` in a thread-local variable that it never
 * resets, so every later `-o` run on the same thread fails because an output file was "already
 * specified". FFmpegKit runs async sessions on a pool that reuses its threads, so each ffprobe run
 * that writes to a file needs a thread of its own.
 */
internal suspend fun <T> withSingleUseExecutor(block: suspend (ExecutorService) -> T): T {
    val executor = Executors.newSingleThreadExecutor()
    try {
        return block(executor)
    } finally {
        executor.shutdown()
    }
}
