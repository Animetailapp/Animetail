package eu.kanade.tachiyomi.data.library

import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager

/**
 * Desktop counterpart of Android `LibraryUpdateErrorLog` persisting library update failures.
 */
class LibraryUpdateErrorLog(private val extrasStore: DesktopExtrasStore) {
    fun record(
        entryId: Long,
        entryTitle: String,
        mediaType: MediaType,
        sourceId: Long,
        error: Throwable,
    ) {
        val fallback = LocaleManager.currentStrings.value.getOrDefault("unknown", "Unknown")
        val msg = error.message?.ifBlank { error::class.simpleName.orEmpty() } ?: fallback
        extrasStore.insertLibraryUpdateError(
            entryId = entryId,
            entryTitle = entryTitle,
            mediaType = mediaType,
            sourceId = sourceId,
            message = msg,
        )
    }
}
