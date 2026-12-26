package eu.kanade.tachiyomi.ui.reader.setting

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType

class ReaderPreferences(private val provider: () -> AppSettings) {

    fun defaultReaderMode(): ReaderMode = provider().readerMode
    fun defaultScaleType(): ReaderScaleType = provider().readerScaleType
    fun readerBackground(): ReaderBackground = provider().readerBackground
    fun cropBorders(): Boolean = provider().readerCropBorders
    fun splitTallImages(): Boolean = provider().readerSplitTallImages
    fun dualPageSplit(): Boolean = provider().readerDualPageSplit
    fun showPageNumber(): Boolean = provider().readerShowPageNumber
    fun pagePreloadAmount(): Int = provider().readerPagePreloadAmount
    fun detectWebtoons(): Boolean = provider().readerDetectWebtoons
    fun preserveReadingPosition(): Boolean = provider().readerPreserveReadingPosition
}
