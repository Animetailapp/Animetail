package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * The last [MAX_ISSUES] anime download failures, newest first, kept across restarts. The download
 * queue only shows a failure while the download is in it; this keeps it after the download is
 * retried or removed, and keeps each video that failed on the way, not only the last error.
 */
@Inject
@SingleIn(AppScope::class)
class AnimeDownloadIssueLog(
    context: Context,
    private val json: Json,
) {
    private val preferences = context.getSharedPreferences("download_issues_anime", Context.MODE_PRIVATE)

    private val _issues = MutableStateFlow(load())
    val issues: StateFlow<List<AnimeDownloadIssue>> = _issues.asStateFlow()

    /** Logs [failure] of [download], which then went on as [outcome] says. */
    fun add(download: AnimeDownload, failure: AnimeDownload.Failure, outcome: AnimeDownloadIssue.Outcome) {
        val issue = AnimeDownloadIssue(
            time = System.currentTimeMillis(),
            animeId = download.anime.id,
            animeTitle = download.anime.title,
            episodeName = download.episode.name,
            sourceName = download.source.name,
            failure = failure,
            outcome = outcome,
        )
        // Downloads fail on several threads at once; saving under the same lock keeps the stored
        // list the same as the one shown
        synchronized(this) {
            _issues.value = (listOf(issue) + _issues.value).take(MAX_ISSUES)
            save(_issues.value)
        }
    }

    fun clear() {
        synchronized(this) {
            _issues.value = emptyList()
            save(emptyList())
        }
    }

    private fun load(): List<AnimeDownloadIssue> {
        val stored = preferences.getString(KEY, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<AnimeDownloadIssue>>(stored)
        } catch (e: IllegalArgumentException) {
            // Also a SerializationException, e.g. after the format changed
            logcat(LogPriority.WARN, e) { "Dropping an unreadable download issue log" }
            emptyList()
        }
    }

    private fun save(issues: List<AnimeDownloadIssue>) {
        preferences.edit { putString(KEY, json.encodeToString(issues)) }
    }

    internal companion object {
        private const val KEY = "issues"
        const val MAX_ISSUES = 100
    }
}

/**
 * One failure in the [AnimeDownloadIssueLog].
 *
 * @property failure the error and the videos it's about: the one video that failed for
 * [Outcome.NEXT_VIDEO] and [Outcome.RETRIED], or all the videos that failed, as the queue showed
 * them, for [Outcome.FAILED].
 */
@Serializable
data class AnimeDownloadIssue(
    val time: Long,
    val animeId: Long,
    val animeTitle: String,
    val episodeName: String,
    val sourceName: String,
    val failure: AnimeDownload.Failure,
    val outcome: Outcome,
) {
    enum class Outcome {
        /** The video failed and the download moved on to the next one. */
        NEXT_VIDEO,

        /** The video failed and was the last one left, so it was retried. */
        RETRIED,

        /** The download gave up and stayed failed in the queue. */
        FAILED,
    }
}
