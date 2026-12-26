package eu.kanade.tachiyomi.data.library

import com.animetail.desktop.extensions.LibraryUpdater

/**
 * Desktop counterpart of Android `LibraryJobCanceller.kt`.
 */
object LibraryJobCanceller {
    fun cancel(updater: LibraryUpdater) {
        updater.stop()
    }
}
