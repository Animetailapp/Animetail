package mihon.feature.upcoming.manga

import eu.kanade.presentation.updates.anime.UpcomingReleaseEntry

/**
 * Desktop counterpart of Android `UpcomingMangaUIModel.kt`.
 */
sealed interface UpcomingMangaUIModel {
    data class Header(val label: String) : UpcomingMangaUIModel
    data class Item(val entry: UpcomingReleaseEntry) : UpcomingMangaUIModel
}
