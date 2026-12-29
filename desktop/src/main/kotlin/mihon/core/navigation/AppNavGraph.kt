package mihon.core.navigation

import androidx.navigation3.runtime.NavKey
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute

/**
 * Desktop navigation resolver mapping Android Navigation 3 [NavKey] routes from [AppRoutes]
 * onto live [DesktopRoute] destinations.
 */
object AppNavGraph {
    fun resolve(key: NavKey, appState: DesktopAppState): DesktopRoute? = when (key) {
        HomeRoute -> DesktopRoute.Home

        CategoryRoute -> DesktopRoute.CategoriesManager

        DownloadQueueRoute -> DesktopRoute.DownloadQueue

        is DownloadedTitlesRoute -> DesktopRoute.DownloadsLibrary

        is DownloadedTitleRoute -> DesktopRoute.DownloadsLibrary

        LibraryUpdateErrorsRoute -> DesktopRoute.LibraryUpdateErrors

        StatsRoute -> DesktopRoute.Stats

        StorageRoute -> DesktopRoute.Storage

        OnboardingRoute -> DesktopRoute.More

        SupportUsRoute -> DesktopRoute.More

        is MangaRoute -> appState.sqlDelight.getEntryById(key.mangaId, MediaType.MANGA, appState.extrasStore)
            ?.let(DesktopRoute::Detail)

        is AnimeRoute -> appState.sqlDelight.getEntryById(key.animeId, MediaType.ANIME, appState.extrasStore)
            ?.let(DesktopRoute::Detail)

        is DeepLinkMangaRoute -> {
            val id = key.query.toLongOrNull()
            id?.let { appState.sqlDelight.getEntryById(it, MediaType.MANGA, appState.extrasStore) }
                ?.let(DesktopRoute::Detail)
        }

        is DeepLinkAnimeRoute -> {
            val id = key.query.toLongOrNull()
            id?.let { appState.sqlDelight.getEntryById(it, MediaType.ANIME, appState.extrasStore) }
                ?.let(DesktopRoute::Detail)
        }

        else -> null
    }

    fun navigate(key: NavKey, appState: DesktopAppState): Boolean {
        val destination = resolve(key, appState) ?: return false
        appState.push(destination)
        return true
    }
}
