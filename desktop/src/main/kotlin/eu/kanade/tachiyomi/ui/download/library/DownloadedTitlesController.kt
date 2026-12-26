package eu.kanade.tachiyomi.ui.download.library

/**
 * Pure JVM controller coordinating downloaded titles selection, search, and tab switching.
 */
class DownloadedTitlesController(
    private val viewModel: DownloadedTitlesViewModel,
) {
    var searchQuery: String = ""
        private set

    var showingAnime: Boolean = true
        private set

    fun setQuery(query: String) {
        searchQuery = query
    }

    fun selectMediaTab(anime: Boolean) {
        showingAnime = anime
        viewModel.clearSelection()
    }

    fun refresh() = viewModel.refresh()

    fun toggleSelection(id: Long) = viewModel.toggleSelection(id)

    fun clearSelection() = viewModel.clearSelection()
}
