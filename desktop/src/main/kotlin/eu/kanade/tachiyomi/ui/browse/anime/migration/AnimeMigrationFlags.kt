package eu.kanade.tachiyomi.ui.browse.anime.migration

object AnimeMigrationFlags {
    const val EPISODES = 0b00001
    const val CATEGORIES = 0b00010
    const val CUSTOM_BACKGROUND = 0b00100
    const val CUSTOM_COVER = 0b01000
    const val DELETE_DOWNLOADED = 0b10000
    const val NOTES = 0b100000

    fun hasEpisodes(value: Int): Boolean = (value and EPISODES) != 0
    fun hasCategories(value: Int): Boolean = (value and CATEGORIES) != 0
    fun hasCustomBackground(value: Int): Boolean = (value and CUSTOM_BACKGROUND) != 0
    fun hasCustomCover(value: Int): Boolean = (value and CUSTOM_COVER) != 0
    fun hasDeleteDownloaded(value: Int): Boolean = (value and DELETE_DOWNLOADED) != 0
    fun hasNotes(value: Int): Boolean = (value and NOTES) != 0
}
