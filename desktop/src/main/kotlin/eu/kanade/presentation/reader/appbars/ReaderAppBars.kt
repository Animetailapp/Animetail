package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.reader.ReadingModeSelectButton
import java.util.Locale

@Composable
fun TopReaderBar(
    title: String,
    chapterName: String,
    bookmarked: Boolean,
    modeMenuExpanded: Boolean,
    selectedMode: ReaderMode,
    isVerticalMode: Boolean,
    autoScrollActive: Boolean,
    autoScrollSpeed: Float,
    showAutoScrollBar: Boolean,
    chaptersPanelOpen: Boolean,
    zoom: Float,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onModeMenuExpandedChange: (Boolean) -> Unit,
    onSelectMode: (ReaderMode) -> Unit,
    onToggleAutoScroll: () -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    onToggleChaptersPanel: () -> Unit,
    onOpenDisplayDialog: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = readerOverlayScrimColor(0.85f),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringRes("action_close", "Back"),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    chapterName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = stringRes("action_bookmark", "Bookmark"),
                    tint = if (bookmarked) MaterialTheme.colorScheme.primary else Color.White,
                )
            }
            ReadingModeSelectButton(
                expanded = modeMenuExpanded,
                selectedMode = selectedMode,
                onExpandedChange = onModeMenuExpandedChange,
                onSelectMode = onSelectMode,
            )
            if (isVerticalMode) {
                IconButton(onClick = onToggleAutoScroll) {
                    Icon(
                        if (autoScrollActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringRes("desktop_auto_scroll_speed", "Auto-scroll"),
                        tint = if (autoScrollActive) MaterialTheme.colorScheme.primary else Color.White,
                    )
                }
                if (autoScrollActive && showAutoScrollBar) {
                    Slider(
                        value = autoScrollSpeed,
                        onValueChange = onAutoScrollSpeedChange,
                        valueRange = 0.5f..10f,
                        modifier = Modifier.width(96.dp),
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", autoScrollSpeed),
                        color = Color.White,
                        fontSize = 11.sp,
                    )
                }
            }
            IconButton(onClick = onToggleChaptersPanel) {
                Icon(
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = stringRes("chapters", "Chapters"),
                    tint = if (chaptersPanelOpen) MaterialTheme.colorScheme.primary else Color.White,
                )
            }
            IconButton(onClick = onOpenDisplayDialog) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = stringRes("pref_reader_summary", "Display"),
                    tint = Color.White,
                )
            }
            IconButton(onClick = onZoomOut) {
                Icon(Icons.Default.ZoomOut, contentDescription = "-", tint = Color.White)
            }
            Text(
                "${(zoom * 100).toInt()}%",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onZoomReset),
            )
            IconButton(onClick = onZoomIn) {
                Icon(Icons.Default.ZoomIn, contentDescription = "+", tint = Color.White)
            }
        }
    }
}
