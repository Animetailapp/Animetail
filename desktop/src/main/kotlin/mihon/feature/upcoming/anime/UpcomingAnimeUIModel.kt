package mihon.feature.upcoming.anime

import eu.kanade.presentation.updates.anime.UpcomingReleaseEntry

/**
 * Desktop counterpart of Android `UpcomingAnimeUIModel.kt`.
 */
sealed interface UpcomingAnimeUIModel {
    data class Header(val label: String) : UpcomingAnimeUIModel
    data class Item(val entry: UpcomingReleaseEntry) : UpcomingAnimeUIModel
}
