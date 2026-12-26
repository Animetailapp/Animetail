package tachiyomi.domain.category.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.category.anime.repository.AnimeCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.anime.model.AnimeLibraryGroup
import tachiyomi.domain.library.anime.model.AnimeLibrarySort
import tachiyomi.domain.library.model.plus
import tachiyomi.domain.library.service.LibraryPreferences
import kotlin.random.Random

@Inject
class SetSortModeForAnimeCategory(
    private val preferences: LibraryPreferences,
    private val categoryRepository: AnimeCategoryRepository,
) {

    suspend fun await(
        categoryId: Long?,
        type: AnimeLibrarySort.Type,
        direction: AnimeLibrarySort.Direction,
    ) {
        // SY -->
        if (preferences.groupAnimeLibraryBy.get() != AnimeLibraryGroup.BY_DEFAULT) {
            preferences.animeSortingMode.set(AnimeLibrarySort(type, direction))
            return
        }
        // SY <--
        val category = categoryId?.let { categoryRepository.getAnimeCategory(it) }
        val flags = (category?.flags ?: 0) + type + direction
        if (type == AnimeLibrarySort.Type.Random) {
            if (category != null && preferences.categorizedDisplaySettings.get()) {
                preferences.reshuffleAnimeCategory(category.id)
            } else {
                preferences.randomAnimeSortSeed.set(Random.nextInt())
                preferences.randomAnimeCategorySeeds.set(emptyMap())
            }
        }
        if (category != null && preferences.categorizedDisplaySettings.get()) {
            categoryRepository.updateAnimeCategoryFlags(categoryId = category.id, flags = flags)
        } else {
            preferences.animeSortingMode.set(AnimeLibrarySort(type, direction))
            categoryRepository.updateAllAnimeCategoryFlags(flags)
        }
    }

    suspend fun await(
        category: Category?,
        type: AnimeLibrarySort.Type,
        direction: AnimeLibrarySort.Direction,
    ) {
        await(category?.id, type, direction)
    }
}
