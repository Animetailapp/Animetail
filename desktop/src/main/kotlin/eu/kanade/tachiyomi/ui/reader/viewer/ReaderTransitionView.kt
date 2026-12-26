package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.ChapterItem

@Composable
fun ReaderTransitionView(
    currentChapter: ChapterItem,
    prevChapter: ChapterItem?,
    nextChapter: ChapterItem?,
    onSelectChapter: (ChapterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderTransitionPage(
        currentChapter = currentChapter,
        prevChapter = prevChapter,
        nextChapter = nextChapter,
        onSelectChapter = onSelectChapter,
        modifier = modifier,
    )
}
