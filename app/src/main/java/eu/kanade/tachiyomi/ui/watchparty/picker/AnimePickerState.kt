package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeFinder
import eu.kanade.tachiyomi.data.watchparty.episode.PartyLibrary
import eu.kanade.tachiyomi.data.watchparty.episode.PartyShelf
import eu.kanade.tachiyomi.data.watchparty.episode.ShelfFilter
import eu.kanade.tachiyomi.data.watchparty.episode.SourceSearch
import eu.kanade.tachiyomi.data.watchparty.episode.StoredAnime
import eu.kanade.tachiyomi.data.watchparty.episode.filtered
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun rememberAnimePickerState(
    library: PartyLibrary,
    finder: PartyEpisodeFinder,
    startsAt: PickerSource,
    query: String,
): AnimePickerState {
    val scope = rememberCoroutineScope()
    return remember { AnimePickerState(library, finder, scope, startsAt, query) }
}

internal class AnimePickerState(
    private val library: PartyLibrary,
    private val finder: PartyEpisodeFinder,
    private val scope: CoroutineScope,
    startsAt: PickerSource,
    startingQuery: String,
) {
    var source by mutableStateOf(startsAt)
        private set
    var query by mutableStateOf(startingQuery)
        private set
    private var searchedQuery: String? = null

    var filter by mutableStateOf(ShelfFilter())
        private set

    /** Null while there is nothing searched. */
    var search by mutableStateOf<SourceSearch?>(null)
        private set

    /** The only source to show results of, null for all. */
    var shownSourceId by mutableStateOf<Long?>(null)
        private set

    private var allRecent by mutableStateOf<List<PartyAnime>?>(null)
    var shelf by mutableStateOf<PartyShelf?>(null)
        private set
    private var searchJob: Job? = null

    /** Null while they are loading. */
    val recent: List<PartyAnime>? by derivedStateOf {
        allRecent?.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }

    /** Null while it's loading. */
    val stored: List<StoredAnime>? by derivedStateOf { shelf?.filtered(filter.copy(query = query)) }

    init {
        scope.launch { library.recent().collect { allRecent = it } }
        scope.launch { library.shelf().collect { shelf = it } }
        if (startsAt == PickerSource.Search) search()
    }

    fun show(source: PickerSource) {
        this.source = source
        if (query.trim() != searchedQuery) search()
    }

    fun write(text: String) {
        query = text
    }

    fun narrow(filter: ShelfFilter) {
        this.filter = filter
    }

    fun showOnly(sourceId: Long?) {
        shownSourceId = sourceId
    }

    /** The sources are only asked when the user finishes writing. */
    fun search() {
        val text = query.trim()
        if (source != PickerSource.Search || text.isEmpty()) return
        searchJob?.cancel()
        searchedQuery = text
        search = null
        shownSourceId = null
        searchJob = scope.launch { finder.searchEverywhere(text).collect { search = it } }
    }
}
