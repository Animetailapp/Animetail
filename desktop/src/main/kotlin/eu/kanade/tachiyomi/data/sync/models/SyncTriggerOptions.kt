package eu.kanade.tachiyomi.data.sync.models

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR

data class SyncTriggerOptions(
    val syncOnChapterRead: Boolean = false,
    val syncOnChapterOpen: Boolean = false,
    val syncOnAppStart: Boolean = false,
    val syncOnAppResume: Boolean = false,
    val syncOnEpisodeSeen: Boolean = false,
    val syncOnEpisodeOpen: Boolean = false,
    val syncOnLibraryUpdate: Boolean = true,
    val syncAfterLibraryUpdate: Boolean = false,
) {
    fun asBooleanArray() = booleanArrayOf(
        syncOnChapterRead,
        syncOnChapterOpen,
        syncOnAppStart,
        syncOnAppResume,
        syncOnEpisodeSeen,
        syncOnEpisodeOpen,
        syncOnLibraryUpdate,
        syncAfterLibraryUpdate,
    )

    fun anyEnabled() = syncOnChapterRead ||
        syncOnChapterOpen ||
        syncOnAppStart ||
        syncOnAppResume ||
        syncOnEpisodeSeen ||
        syncOnEpisodeOpen

    companion object {
        val mainOptions: List<Entry> = listOf(
            Entry(
                label = TLMR.strings.sync_on_chapter_read,
                getter = SyncTriggerOptions::syncOnChapterRead,
                setter = { options, enabled -> options.copy(syncOnChapterRead = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_chapter_open,
                getter = SyncTriggerOptions::syncOnChapterOpen,
                setter = { options, enabled -> options.copy(syncOnChapterOpen = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_app_start,
                getter = SyncTriggerOptions::syncOnAppStart,
                setter = { options, enabled -> options.copy(syncOnAppStart = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_app_resume,
                getter = SyncTriggerOptions::syncOnAppResume,
                setter = { options, enabled -> options.copy(syncOnAppResume = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_episode_seen,
                getter = SyncTriggerOptions::syncOnEpisodeSeen,
                setter = { options, enabled -> options.copy(syncOnEpisodeSeen = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_episode_open,
                getter = SyncTriggerOptions::syncOnEpisodeOpen,
                setter = { options, enabled -> options.copy(syncOnEpisodeOpen = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_on_library_update,
                getter = SyncTriggerOptions::syncOnLibraryUpdate,
                setter = { options, enabled -> options.copy(syncOnLibraryUpdate = enabled) },
            ),
            Entry(
                label = TLMR.strings.sync_after_library_update,
                getter = SyncTriggerOptions::syncAfterLibraryUpdate,
                setter = { options, enabled -> options.copy(syncAfterLibraryUpdate = enabled) },
            ),
        )

        fun fromBooleanArray(array: BooleanArray) = SyncTriggerOptions(
            syncOnChapterRead = array.getOrElse(0) { false },
            syncOnChapterOpen = array.getOrElse(1) { false },
            syncOnAppStart = array.getOrElse(2) { false },
            syncOnAppResume = array.getOrElse(3) { false },
            syncOnEpisodeSeen = array.getOrElse(4) { false },
            syncOnEpisodeOpen = array.getOrElse(5) { false },
            syncOnLibraryUpdate = array.getOrElse(6) { true },
            syncAfterLibraryUpdate = array.getOrElse(7) { false },
        )
    }

    data class Entry(
        val label: StringResource,
        val getter: (SyncTriggerOptions) -> Boolean,
        val setter: (SyncTriggerOptions, Boolean) -> SyncTriggerOptions,
        val enabled: (SyncTriggerOptions) -> Boolean = { true },
    )
}
