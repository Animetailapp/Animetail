package eu.kanade.tachiyomi.ui.reader.setting

import eu.kanade.presentation.reader.DesktopReaderOrientation

enum class ReaderOrientation(val flagValue: Int, val desktopOrientation: DesktopReaderOrientation) {
    DEFAULT(0x00000000, DesktopReaderOrientation.DEFAULT),
    FREE(0x00000008, DesktopReaderOrientation.FREE),
    PORTRAIT(0x00000010, DesktopReaderOrientation.PORTRAIT),
    LANDSCAPE(0x00000018, DesktopReaderOrientation.LANDSCAPE),
    ;

    companion object {
        fun fromPreference(value: Int?): ReaderOrientation =
            entries.firstOrNull { it.flagValue == value } ?: DEFAULT
    }
}
