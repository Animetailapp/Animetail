package eu.kanade.tachiyomi.ui.reader.setting

import com.animetail.desktop.core.ReaderMode

enum class ReadingMode(val flagValue: Int, val desktopMode: ReaderMode) {
    DEFAULT(0x00000000, ReaderMode.SINGLE_LTR),
    LEFT_TO_RIGHT(0x00000001, ReaderMode.SINGLE_LTR),
    RIGHT_TO_LEFT(0x00000002, ReaderMode.SINGLE_RTL),
    VERTICAL(0x00000003, ReaderMode.CONTINUOUS_VERTICAL),
    WEBTOON(0x00000004, ReaderMode.WEBTOON),
    CONTINUOUS_VERTICAL(0x00000005, ReaderMode.CONTINUOUS_VERTICAL),
    DOUBLE_PAGE(0x00000006, ReaderMode.DOUBLE_PAGE),
    ;

    companion object {
        fun fromPreference(value: Int?): ReadingMode =
            entries.firstOrNull { it.flagValue == value } ?: DEFAULT

        fun fromDesktopMode(mode: ReaderMode): ReadingMode =
            entries.firstOrNull { it.desktopMode == mode } ?: LEFT_TO_RIGHT
    }
}
