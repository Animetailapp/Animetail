package eu.kanade.tachiyomi.data.library.anime

data class AnimeUpdateNotification(
    val title: String,
    val message: String,
    val current: Int = 0,
    val total: Int = 0,
    val isComplete: Boolean = false,
    val isError: Boolean = false,
)

class AnimeLibraryUpdateNotifier(
    private val onNotify: (AnimeUpdateNotification) -> Unit = {},
) {
    fun showProgressNotification(titles: List<String>, progress: Int, total: Int) {
        onNotify(
            AnimeUpdateNotification(
                title = "Updating anime library",
                message = titles.joinToString(", "),
                current = progress,
                total = total,
            ),
        )
    }

    fun showUpdateNotifications(updates: List<Pair<String, Int>>) {
        val totalEpisodes = updates.sumOf { it.second }
        onNotify(
            AnimeUpdateNotification(
                title = "New episodes found",
                message = "$totalEpisodes episodes across ${updates.size} anime",
                isComplete = true,
            ),
        )
    }

    fun showUpdateErrorNotification(errorCount: Int) {
        onNotify(
            AnimeUpdateNotification(
                title = "Anime update errors",
                message = "$errorCount anime failed to update",
                isComplete = true,
                isError = true,
            ),
        )
    }
}
