package eu.kanade.tachiyomi.data.library

import android.content.Context
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob

/** Stops the library jobs the progress banner can cancel: anime and manga updates and syncs. */
object LibraryJobCanceller {

    /** Blocks while WorkManager looks up the running jobs, so call it off the main thread. */
    fun cancelUpdatesAndSync(context: Context) {
        AnimeLibraryUpdateJob.stop(context)
        MangaLibraryUpdateJob.stop(context)
        SyncDataJob.stop(context)
    }
}
