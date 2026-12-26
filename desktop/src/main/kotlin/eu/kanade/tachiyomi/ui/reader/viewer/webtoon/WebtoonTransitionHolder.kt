package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.ChapterItem
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderTransitionView

@Composable
fun WebtoonTransitionHolder(
    currentChapter: ChapterItem,
    prevChapter: ChapterItem?,
    nextChapter: ChapterItem?,
    onSelectChapter: (ChapterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    WebtoonBaseHolder(modifier = modifier) {
        ReaderTransitionView(
            currentChapter = currentChapter,
            prevChapter = prevChapter,
            nextChapter = nextChapter,
            onSelectChapter = onSelectChapter,
        )
    }
}
