package eu.kanade.tachiyomi.data.library.manga

data class MangaUpdateNotification(
    val title: String,
    val message: String,
    val current: Int = 0,
    val total: Int = 0,
    val isComplete: Boolean = false,
    val isError: Boolean = false,
)

class MangaLibraryUpdateNotifier(
    private val onNotify: (MangaUpdateNotification) -> Unit = {},
) {
    fun showProgressNotification(titles: List<String>, progress: Int, total: Int) {
        onNotify(
            MangaUpdateNotification(
                title = "Updating manga library",
                message = titles.joinToString(", "),
                current = progress,
                total = total,
            ),
        )
    }

    fun showUpdateNotifications(updates: List<Pair<String, Int>>) {
        val totalChapters = updates.sumOf { it.second }
        onNotify(
            MangaUpdateNotification(
                title = "New chapters found",
                message = "$totalChapters chapters across ${updates.size} manga",
                isComplete = true,
            ),
        )
    }

    fun showUpdateErrorNotification(errorCount: Int) {
        onNotify(
            MangaUpdateNotification(
                title = "Manga update errors",
                message = "$errorCount manga failed to update",
                isComplete = true,
                isError = true,
            ),
        )
    }
}
