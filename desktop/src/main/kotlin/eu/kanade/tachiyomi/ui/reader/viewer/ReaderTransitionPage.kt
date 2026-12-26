package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.ChapterItem
import eu.kanade.presentation.reader.ChapterTransitionCard

@Composable
fun ReaderTransitionPage(
    currentChapter: ChapterItem,
    prevChapter: ChapterItem?,
    nextChapter: ChapterItem?,
    onSelectChapter: (ChapterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChapterTransitionCard(
        currentChapter = currentChapter,
        prevChapter = prevChapter,
        nextChapter = nextChapter,
        onSelectChapter = onSelectChapter,
        modifier = modifier,
    )
}
