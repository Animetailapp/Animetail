package eu.kanade.tachiyomi.ui.libraryupdateerror

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class LibraryUpdateErrorsViewModel(
    private val errorLog: LibraryUpdateErrorLog,
    getLibraryAnime: GetLibraryAnime,
    getAnimeCategories: GetAnimeCategories,
    getLibraryManga: GetLibraryManga,
    getMangaCategories: GetMangaCategories,
) : ViewModel() {

    private val listedAnime = combine(getAnimeCategories.subscribe(), getLibraryAnime.subscribe()) { categories, rows ->
        ListedEntries.of(categories, rows, entryId = { it.id }, categoryId = { it.category })
    }

    private val listedManga = combine(getMangaCategories.subscribe(), getLibraryManga.subscribe()) { categories, rows ->
        ListedEntries.of(categories, rows, entryId = { it.id }, categoryId = { it.category })
    }

    /** Null until the secret categories are known: nothing is shown before they can be left out. */
    val groups: StateFlow<List<LibraryUpdateErrorGroup>?> =
        combine(errorLog.errors, listedAnime, listedManga) { errors, anime, manga ->
            groupUpdateErrors(listedErrors(errors, anime, manga))
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun clear() = errorLog.clear()
}
