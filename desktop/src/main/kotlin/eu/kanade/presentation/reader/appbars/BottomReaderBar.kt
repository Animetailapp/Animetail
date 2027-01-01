package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SwapHoriz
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
import eu.kanade.tachiyomi.ui.reader.setting.ReaderBottomButton
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.FormatListBulleted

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
    enabledButtons: Set<String> = ReaderBottomButton.BUTTONS_DEFAULTS,
    cropEnabled: Boolean = false,
    doublePages: Boolean = false,
    onToggleChapters: (() -> Unit)? = null,
    onClickWebView: (() -> Unit)? = null,
    onClickShare: (() -> Unit)? = null,
    onClickReadingMode: (() -> Unit)? = null,
    onClickCropBorder: (() -> Unit)? = null,
    onClickPageLayout: (() -> Unit)? = null,
    onClickShiftPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.85f),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
            // Android ReaderBottomButton bar ("rot" omitted on desktop as windows do not rotate)
            val showAnyButton = (ReaderBottomButton.ViewChapters.isIn(enabledButtons) && onToggleChapters != null) ||
                (ReaderBottomButton.WebView.isIn(enabledButtons) && onClickWebView != null) ||
                (ReaderBottomButton.Share.isIn(enabledButtons) && onClickShare != null) ||
                (ReaderBottomButton.ReadingMode.isIn(enabledButtons) && onClickReadingMode != null) ||
                (ReaderBottomButton.Crop.isIn(enabledButtons) && onClickCropBorder != null) ||
                (ReaderBottomButton.PageLayout.isIn(enabledButtons) && onClickPageLayout != null) ||
                (doublePages && onClickShiftPage != null)
            if (showAnyButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ReaderBottomButton.ViewChapters.isIn(enabledButtons) && onToggleChapters != null) {
                        IconButton(onClick = onToggleChapters) {
                            Icon(
                                MaterialSymbols.AutoMirroredRounded.FormatListBulleted,
                                contentDescription = stringRes("action_view_chapters", "View chapters"),
                                tint = Color.White,
                            )
                        }
                    }
                    if (ReaderBottomButton.WebView.isIn(enabledButtons) && onClickWebView != null) {
                        IconButton(onClick = onClickWebView) {
                            Icon(
                                Icons.Outlined.Public,
                                contentDescription = stringRes("action_open_in_web_view", "Open in WebView"),
                                tint = Color.White,
                            )
                        }
                    }
                    if (ReaderBottomButton.Share.isIn(enabledButtons) && onClickShare != null) {
                        IconButton(onClick = onClickShare) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = stringRes("action_share", "Share"),
                                tint = Color.White,
                            )
                        }
                    }
                    if (ReaderBottomButton.ReadingMode.isIn(enabledButtons) && onClickReadingMode != null) {
                        IconButton(onClick = onClickReadingMode) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = stringRes("viewer", "Reading mode"),
                                tint = Color.White,
                            )
                        }
                    }
                    if (ReaderBottomButton.Crop.isIn(enabledButtons) && onClickCropBorder != null) {
                        IconButton(onClick = onClickCropBorder) {
                            Icon(
                                Icons.Default.Crop,
                                contentDescription = stringRes("pref_crop_borders", "Crop borders"),
                                tint = if (cropEnabled) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                    }
                    if (ReaderBottomButton.PageLayout.isIn(enabledButtons) && onClickPageLayout != null) {
                        IconButton(onClick = onClickPageLayout) {
                            Icon(
                                Icons.Default.AutoStories,
                                contentDescription = stringRes("page_layout", "Page layout"),
                                tint = Color.White,
                            )
                        }
                    }
                    if (doublePages && onClickShiftPage != null) {
                        IconButton(onClick = onClickShiftPage) {
                            Icon(
                                Icons.Outlined.SwapHoriz,
                                contentDescription = stringRes("shift_double_pages", "Shift double pages"),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}
