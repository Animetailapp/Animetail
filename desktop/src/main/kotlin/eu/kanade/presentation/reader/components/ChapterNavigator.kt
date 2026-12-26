package eu.kanade.presentation.reader.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.stringRes

@Composable
fun ChapterNavigator(
    currentPage: Int,
    totalPages: Int,
    pageIndicatorLabel: String,
    isRtl: Boolean,
    hasPrevChapter: Boolean,
    hasNextChapter: Boolean,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(onClick = onPrevChapter, enabled = hasPrevChapter) {
            Icon(
                Icons.Default.SkipPrevious,
                contentDescription = stringRes("action_previous_chapter", "Previous"),
                tint = Color.White,
            )
        }
        Text(pageIndicatorLabel, color = Color.White, fontSize = 12.sp)
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Slider(
                value = currentPage.toFloat().coerceIn(0f, (totalPages - 1).coerceAtLeast(1).toFloat()),
                onValueChange = { onPageChange(it.toInt()) },
                valueRange = 0f..(totalPages - 1).coerceAtLeast(1).toFloat(),
                modifier = Modifier.weight(1f),
            )
        }
        IconButton(onClick = onNextChapter, enabled = hasNextChapter) {
            Icon(
                Icons.Default.SkipNext,
                contentDescription = stringRes("action_next_chapter", "Next"),
                tint = Color.White,
            )
        }
    }
}
