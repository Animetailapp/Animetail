package eu.kanade.tachiyomi.data.library

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.LibraryUpdater

/**
 * Desktop counterpart of Android `MangaLibraryUpdateJob` delegating to [LibraryUpdater].
 */
object MangaLibraryUpdateJob {
    fun startNow(updater: LibraryUpdater, categoryId: Long? = null, isManual: Boolean = true) {
        if (categoryId != null) {
            updater.startCategoryUpdate(MediaType.MANGA, categoryId, isManual = isManual)
        } else {
            updater.startGlobalUpdate(MediaType.MANGA, isManual = isManual)
        }
    }

    fun startCheckEverything(updater: LibraryUpdater) {
        updater.startCheckEverythingUpdate(MediaType.MANGA)
    }

    fun stop(updater: LibraryUpdater) = updater.stop()
}
