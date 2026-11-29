package eu.kanade.tachiyomi.util.system

import android.content.Context
import android.os.Process
import android.util.Log
import logcat.LogPriority
import logcat.LogcatLogger
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * [LogcatLogger] that appends the app's own log messages to a size-capped file in app storage.
 *
 * The system logcat ring buffer is shared with every other process and is easily flushed by
 * system spam, so app logs written there are often gone by the time a user exports them. This file
 * survives that and process death, and is included in "Share crash logs" (see CrashLogUtil).
 *
 * Writes happen on a dedicated thread. When [QUEUE_CAPACITY] messages are pending, new messages
 * are dropped (and the drop is recorded in the file) instead of blocking the caller.
 */
class FileLogcatLogger(
    private val file: File,
    private val minPriority: LogPriority,
    private val maxFileBytes: Long = MAX_FILE_BYTES,
) : LogcatLogger {

    private class Entry(
        val timeMillis: Long,
        val priority: LogPriority,
        val threadName: String,
        val tag: String,
        val message: String,
    )

    private val queue = LinkedBlockingQueue<Entry>(QUEUE_CAPACITY)
    private val dropped = AtomicInteger()
    private val pid = Process.myPid()

    init {
        thread(name = "FileLogcatLogger", isDaemon = true) { writeLoop() }
    }

    override fun isLoggable(priority: LogPriority, tag: String): Boolean =
        priority.priorityInt >= minPriority.priorityInt

    @Deprecated("Superseded by isLoggable(priority, tag) in logcat")
    override fun isLoggable(priority: LogPriority): Boolean = priority.priorityInt >= minPriority.priorityInt

    override fun log(priority: LogPriority, tag: String, message: String) {
        // mpv messages end with a line break of their own
        val text = message.trimEnd('\r', '\n')
        val entry = Entry(System.currentTimeMillis(), priority, Thread.currentThread().name, tag, text)
        if (!queue.offer(entry)) dropped.incrementAndGet()
    }

    private fun writeLoop() {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
        val logFile = RotatingLogFile(file, maxFileBytes)
        while (true) {
            val entry = queue.take()
            try {
                val droppedCount = dropped.getAndSet(0)
                if (droppedCount > 0) logFile.append("--- $droppedCount log messages dropped (queue full)\n")
                logFile.append(
                    "${dateFormat.format(Date(entry.timeMillis))} $pid ${entry.threadName} " +
                        "${entry.priority.name.first()}/${entry.tag}: ${entry.message}\n",
                )
                if (queue.isEmpty()) logFile.flush()
            } catch (e: IOException) {
                runCatching { logFile.close() }
                Log.w(TAG, "Failed to write app log file ${file.absolutePath}", e)
            }
        }
    }

    companion object {
        private const val TAG = "FileLogcatLogger"
        private const val QUEUE_CAPACITY = 10_000

        /** Each log file is capped at this size. */
        private const val MAX_FILE_BYTES = 2L * 1024 * 1024

        /**
         * How many full files are kept besides the current one. With verbose logging, player
         * output can fill a file in minutes, and a failure is often only looked at later.
         */
        internal const val ROTATED_FILES = 4

        /**
         * How much of the log goes into a shared crash log: enough for the recent history while
         * keeping the file under common upload limits (e.g. 10 MB on Discord).
         */
        private const val SHARED_BYTES = 5L * 1024 * 1024

        fun currentFile(context: Context): File = File(context.filesDir, "logs/app.log")

        /** The [n]th most recent full file: app.log.1 is the newest. */
        private fun rotatedFile(current: File, n: Int): File = File("${current.path}.$n")

        /** Log files from oldest to newest. */
        fun logFiles(context: Context): List<File> = logFiles(currentFile(context))

        internal fun logFiles(current: File): List<File> {
            val rotated = (ROTATED_FILES downTo 1).map { rotatedFile(current, it) }
            return (rotated + current).filter(File::exists)
        }

        /** Makes [current] the newest rotated file, dropping the oldest one. */
        internal fun rotate(current: File) {
            rotatedFile(current, ROTATED_FILES).delete()
            for (n in ROTATED_FILES - 1 downTo 1) {
                val older = rotatedFile(current, n)
                if (older.exists() && !older.renameTo(rotatedFile(current, n + 1))) older.delete()
            }
            if (!current.renameTo(rotatedFile(current, 1))) current.delete()
        }

        /**
         * Empties the log. The current file is truncated rather than deleted: the writer keeps it
         * open in append mode, so its next write lands at the new end.
         */
        fun clear(context: Context) {
            val current = currentFile(context)
            (1..ROTATED_FILES).forEach { rotatedFile(current, it).delete() }
            if (current.exists()) RandomAccessFile(current, "rw").use { it.setLength(0) }
        }

        /** Writes the newest part of the log to [out], see [copyNewest]. */
        fun copyForSharing(context: Context, out: OutputStream) {
            copyNewest(logFiles(context), SHARED_BYTES, out)
        }

        /**
         * Writes the last [maxBytes] of [files] (oldest first) to [out], starting at a line
         * boundary. The writer thread may rotate the files meanwhile: each is opened before any
         * is read, which keeps reading it valid after a rename or delete, and one already
         * rotated away before it was opened is skipped.
         */
        internal fun copyNewest(files: List<File>, maxBytes: Long, out: OutputStream) {
            val inputs = files.mapNotNull { file ->
                try {
                    FileInputStream(file)
                } catch (_: FileNotFoundException) {
                    null
                }
            }
            try {
                val sizes = inputs.map { it.channel.size() }
                var remaining = maxBytes
                val starts = LongArray(inputs.size)
                for (i in inputs.indices.reversed()) {
                    starts[i] = (sizes[i] - remaining).coerceAtLeast(0)
                    remaining = (remaining - sizes[i]).coerceAtLeast(0)
                }
                inputs.forEachIndexed { i, input ->
                    if (starts[i] >= sizes[i]) return@forEachIndexed
                    // From the byte before the cut, so that a cut right after a line break keeps
                    // the next line whole
                    input.channel.position((starts[i] - 1).coerceAtLeast(0))
                    val buffered = input.buffered()
                    if (starts[i] > 0) {
                        // Skip to the end of the line the cut falls into
                        while (true) {
                            val byte = buffered.read()
                            if (byte == -1 || byte == '\n'.code) break
                        }
                    }
                    buffered.copyTo(out)
                }
            } finally {
                inputs.forEach { runCatching { it.close() } }
            }
        }
    }
}

/**
 * The current log file, rotated as soon as it holds more than [maxBytes] rather than when the
 * writer is idle, so a burst of messages can't grow it past the cap. Used by the writer thread only.
 */
internal class RotatingLogFile(
    private val file: File,
    private val maxBytes: Long,
) : Closeable {

    private var out: OutputStream? = null

    /** Bytes in [file], counted as they are written. */
    private var length = 0L

    fun append(text: String) {
        val stream = out ?: open()
        val bytes = text.encodeToByteArray()
        stream.write(bytes)
        length += bytes.size
        if (length > maxBytes) {
            stream.flush()
            // The file may have been emptied by someone else meanwhile, so go by its real size
            length = file.length()
            if (length > maxBytes) {
                close()
                FileLogcatLogger.rotate(file)
            }
        }
    }

    fun flush() {
        out?.flush()
    }

    override fun close() {
        val stream = out ?: return
        out = null
        stream.close()
    }

    private fun open(): OutputStream {
        file.parentFile?.mkdirs()
        length = file.length()
        return FileOutputStream(file, true).buffered().also { out = it }
    }
}
