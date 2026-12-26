package eu.kanade.tachiyomi.ui.browse.manga.migration

object MangaMigrationFlags {
    const val CHAPTERS = 0b00001
    const val CATEGORIES = 0b00010
    const val TRACK = 0b00100
    const val CUSTOM_COVER = 0b01000
    const val NOTES = 0b10000
    const val EXTRA = 0b100000
    const val DELETE_DOWNLOADED = 0b1000000

    fun hasChapters(value: Int): Boolean = (value and CHAPTERS) != 0
    fun hasCategories(value: Int): Boolean = (value and CATEGORIES) != 0
    fun hasTracks(value: Int): Boolean = (value and TRACK) != 0
    fun hasCustomCover(value: Int): Boolean = (value and CUSTOM_COVER) != 0
    fun hasNotes(value: Int): Boolean = (value and NOTES) != 0
    fun hasExtra(value: Int): Boolean = (value and EXTRA) != 0
    fun hasDeleteDownloaded(value: Int): Boolean = (value and DELETE_DOWNLOADED) != 0
}
