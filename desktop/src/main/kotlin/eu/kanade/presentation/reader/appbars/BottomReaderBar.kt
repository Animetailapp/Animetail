package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.reader.components.ChapterNavigator

@Composable
fun BottomReaderBar(
    currentPage: Int,
    totalPages: Int,
    pageIndicatorLabel: String,
    isRtl: Boolean,
    hasPrevChapter: Boolean,
    hasNextChapter: Boolean,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPageChange: (Int) -> Unit,
    onOpenPageActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.85f),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChapterNavigator(
                currentPage = currentPage,
                totalPages = totalPages,
                pageIndicatorLabel = pageIndicatorLabel,
                isRtl = isRtl,
                hasPrevChapter = hasPrevChapter,
                hasNextChapter = hasNextChapter,
                onPrevChapter = onPrevChapter,
                onNextChapter = onNextChapter,
                onPageChange = onPageChange,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenPageActions) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringRes("pref_reader_actions", "Page actions"),
                    tint = Color.White,
                )
            }
            Text(
                "A/D · Ctrl+Scroll · +/- · F · M · Esc",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}
