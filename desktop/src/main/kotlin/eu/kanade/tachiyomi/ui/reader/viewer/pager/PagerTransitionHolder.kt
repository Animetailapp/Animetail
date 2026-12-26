package eu.kanade.tachiyomi.ui.reader.viewer.pager

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.ChapterItem
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderTransitionView

@Composable
fun PagerTransitionHolder(
    currentChapter: ChapterItem,
    prevChapter: ChapterItem?,
    nextChapter: ChapterItem?,
    onSelectChapter: (ChapterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderTransitionView(
        currentChapter = currentChapter,
        prevChapter = prevChapter,
        nextChapter = nextChapter,
        onSelectChapter = onSelectChapter,
        modifier = modifier,
    )
}
