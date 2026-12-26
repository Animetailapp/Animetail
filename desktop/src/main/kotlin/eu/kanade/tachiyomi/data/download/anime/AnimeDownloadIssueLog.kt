package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The last [MAX_ISSUES] anime download failures, newest first, kept across restarts on disk.
 */
class AnimeDownloadIssueLog(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private val _issues = MutableStateFlow(load())
    val issues: StateFlow<List<AnimeDownloadIssue>> = _issues.asStateFlow()

    fun add(
        animeId: Long,
        animeTitle: String,
        episodeName: String,
        sourceName: String,
        error: String,
        failedVideos: List<String>,
        outcome: AnimeDownloadIssue.Outcome,
    ) {
        val issue = AnimeDownloadIssue(
            time = System.currentTimeMillis(),
            animeId = animeId,
            animeTitle = animeTitle,
            episodeName = episodeName,
            sourceName = sourceName,
            error = error,
            failedVideos = failedVideos,
            outcome = outcome,
        )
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
        if (!file.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<AnimeDownloadIssue>>(file.readText())
        }.getOrDefault(emptyList())
    }

    private fun save(issues: List<AnimeDownloadIssue>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(issues))
            if (!tmp.renameTo(file)) {
                file.writeText(json.encodeToString(issues))
                tmp.delete()
            }
        }
    }

    companion object {
        const val MAX_ISSUES = 100
    }
}

@Serializable
data class AnimeDownloadIssue(
    val time: Long,
    val animeId: Long,
    val animeTitle: String,
    val episodeName: String,
    val sourceName: String,
    val error: String,
    val failedVideos: List<String> = emptyList(),
    val outcome: Outcome,
) {
    enum class Outcome {
        NEXT_VIDEO,
        RETRIED,
        FAILED,
    }
}
