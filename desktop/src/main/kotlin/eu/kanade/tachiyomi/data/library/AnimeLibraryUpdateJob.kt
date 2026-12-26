package eu.kanade.tachiyomi.data.library

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.LibraryUpdater

/**
 * Desktop counterpart of Android `AnimeLibraryUpdateJob` delegating to [LibraryUpdater].
 */
object AnimeLibraryUpdateJob {
    fun startNow(updater: LibraryUpdater, categoryId: Long? = null, isManual: Boolean = true) {
        if (categoryId != null) {
            updater.startCategoryUpdate(MediaType.ANIME, categoryId, isManual = isManual)
        } else {
            updater.startGlobalUpdate(MediaType.ANIME, isManual = isManual)
        }
    }

    fun startCheckEverything(updater: LibraryUpdater) {
        updater.startCheckEverythingUpdate(MediaType.ANIME)
    }

    fun stop(updater: LibraryUpdater) = updater.stop()
}
