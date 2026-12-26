package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.animetail.desktop.core.TappingInvertMode
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.reader.MangaReaderScreen as AndroidParityMangaReaderScreen
import java.awt.image.BufferedImage
import java.io.File

@Composable
fun MangaReaderScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
    initialChapter: ChapterItem,
    allChapters: List<ChapterItem>,
    offlineChapterResolver: ((MediaEntry, ChapterItem) -> File?)? = null,
    onReadPresence: ((title: String, chapter: String, pageInfo: String, cover: String?) -> Unit)? = null,
) {
    AndroidParityMangaReaderScreen(
        appState = appState,
        entry = entry,
        initialChapter = initialChapter,
        allChapters = allChapters,
        offlineChapterResolver = offlineChapterResolver,
        onReadPresence = onReadPresence,
    )
}

internal fun resolveSmartFitContentScale(
    imageWidth: Int,
    imageHeight: Int,
    viewportWidth: Int,
    viewportHeight: Int,
): ContentScale = eu.kanade.tachiyomi.ui.reader.viewer.resolveSmartFitContentScale(
    imageWidth, imageHeight, viewportWidth, viewportHeight,
)

internal fun computeEdgeLuminanceColor(image: BufferedImage): Color =
    eu.kanade.tachiyomi.ui.reader.viewer.computeEdgeLuminanceColor(image)

internal fun applyTappingInvert(nx: Float, ny: Float, mode: TappingInvertMode): Pair<Float, Float> =
    eu.kanade.tachiyomi.ui.reader.viewer.applyTappingInvert(nx, ny, mode)

internal fun loadReaderScrollOffset(file: File, chapterId: Long): Pair<Int, Int>? =
    eu.kanade.tachiyomi.ui.reader.viewer.loadReaderScrollOffset(file, chapterId)

internal fun saveReaderScrollOffset(file: File, chapterId: Long, itemIndex: Int, pixelOffset: Int) =
    eu.kanade.tachiyomi.ui.reader.viewer.saveReaderScrollOffset(file, chapterId, itemIndex, pixelOffset)
