package eu.kanade.tachiyomi.ui.player

/**
 * Pure JVM external player launch command builder matching Android's `ExternalIntents`.
 */
object ExternalIntents {
    fun buildCommand(
        playerExecutable: String,
        streamUrl: String,
        title: String? = null,
        headers: Map<String, String> = emptyMap(),
        startSeconds: Long = 0L,
    ): List<String> = buildList {
        add(playerExecutable)
        val exeLower = playerExecutable.lowercase()
        if (exeLower.contains("mpv")) {
            if (!title.isNullOrBlank()) add("--force-media-title=$title")
            if (startSeconds > 0L) add("--start=$startSeconds")
            if (headers.isNotEmpty()) {
                val formatted = headers.entries.joinToString(",") { "${it.key}: ${it.value}" }
                add("--http-header-fields=$formatted")
            }
        } else if (exeLower.contains("vlc")) {
            if (!title.isNullOrBlank()) add("--meta-title=$title")
            if (startSeconds > 0L) add("--start-time=$startSeconds")
        }
        add(streamUrl)
    }
}
