package mihon.feature.upcoming.manga

import com.animetail.desktop.ui.screens.UpcomingReleaseEntry

/**
 * Desktop counterpart of Android `UpcomingMangaUIModel.kt`.
 */
sealed interface UpcomingMangaUIModel {
    data class Header(val label: String) : UpcomingMangaUIModel
    data class Item(val entry: UpcomingReleaseEntry) : UpcomingMangaUIModel
}
