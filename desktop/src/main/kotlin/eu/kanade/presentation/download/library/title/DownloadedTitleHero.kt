package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadHeroArtwork
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.DownloadTexts
import eu.kanade.presentation.download.library.components.downloadDetailContent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadedTitleHero(
    details: DownloadedTitleDetails,
    anime: Boolean,
    toolbarInset: Dp,
    next: DownloadedItem?,
    finishedCount: Int,
    opening: Boolean,
    onOpen: (DownloadedItem) -> Unit,
    onCastAll: (() -> Unit)?,
    onDetails: () -> Unit,
    onDeleteFinished: (() -> Unit)?,
    onDeleteAll: (() -> Unit)?,
) {
    val ink = DownloadLibraryColors.ink(anime)
    val accent = DownloadLibraryColors.accent(anime)
    val surface = MaterialTheme.colorScheme.surface

    Box(Modifier.fillMaxWidth().background(ink), contentAlignment = Alignment.TopCenter) {
        DownloadHeroArtwork(
            cover = details.cover,
            backdrop = details.backdrop,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to ink.copy(alpha = 0.10f),
                    0.26f to ink.copy(alpha = 0.28f),
                    0.54f to ink.copy(alpha = 0.93f),
                    0.94f to ink,
                    1f to surface,
                ),
            ),
        )
        BoxWithConstraints(Modifier.downloadDetailContent().padding(top = toolbarInset, bottom = 14.dp)) {
            val artworkSpace = (maxWidth * 0.32f).coerceIn(76.dp, 152.dp)
            val coverWidth = (maxWidth * 0.24f).coerceIn(64.dp, 116.dp)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(artworkSpace))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (details.cover != null) {
                        AsyncImage(
                            model = details.cover,
                            contentDescription = null,
                            modifier = Modifier.width(coverWidth).height(coverWidth / 0.70f),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = details.title,
                            color = DownloadLibraryColors.foreground,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val muted = DownloadLibraryColors.foreground.copy(alpha = 0.80f)
                        if (details.sourceName.isNotBlank()) {
                            Text(details.sourceName, color = muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        val meta = listOfNotNull(
                            "${details.items.size}",
                            details.totalBytes.takeIf { it > 0L }?.let { DownloadTexts.formatFileSize(it) },
                        ).joinToString(" · ")
                        Text(meta, color = muted, style = MaterialTheme.typography.labelMedium)
                        if (details.items.isEmpty()) {
                            OutlinedButton(
                                onClick = onDetails,
                                modifier = Modifier.align(Alignment.Start).heightIn(min = 40.dp),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringRes("downloads_open_title", "Open title"),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                if (details.items.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$finishedCount / ${details.items.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                        LinearProgressIndicator(
                            progress = { finishedCount.toFloat() / details.items.size.toFloat() },
                            modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape),
                            color = accent,
                            trackColor = accent.copy(alpha = 0.18f),
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (next != null) {
                            Button(
                                onClick = { onOpen(next) },
                                enabled = !opening,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ink),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Icon(if (anime) Icons.Outlined.PlayArrow else Icons.Outlined.Book, null)
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    val actionText = if (next.started && !next.finished) {
                                        stringRes("action_continue", "Continue")
                                    } else if (anime) {
                                        stringRes("action_play", "Play")
                                    } else {
                                        stringRes("action_start", "Read")
                                    }
                                    Text(actionText, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = next.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (onCastAll != null) {
                            IconButton(
                                onClick = onCastAll,
                                enabled = !opening,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = accent.copy(alpha = 0.12f),
                                    contentColor = accent,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Cast,
                                    contentDescription = stringRes("downloads_cast_all", "Cast all"),
                                )
                            }
                        }
                        IconButton(
                            onClick = onDetails,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = accent.copy(alpha = 0.12f),
                                contentColor = accent,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = stringRes("downloads_open_title", "Open title"),
                            )
                        }
                        if (onDeleteAll != null) {
                            DownloadedTitleMoreMenu(opening, onDeleteFinished, onDeleteAll, accent)
                        }
                    }
                }
            }
        }
    }
}
