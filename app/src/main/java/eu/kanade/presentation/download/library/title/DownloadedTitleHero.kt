package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.download.library.components.DownloadHeroArtwork
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadDetailContent
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.util.system.localizedItemName
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitleHero(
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
    onKeepVideos: ((KeptVideo) -> Unit)?,
) {
    val ink = DownloadLibraryColors.ink(anime)
    val accent = DownloadLibraryColors.accent(anime)
    val texts = downloadedItemTexts(anime)
    val surface = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth().background(ink), contentAlignment = Alignment.TopCenter) {
        DownloadHeroArtwork(details.title, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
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
                    AsyncImage(
                        model = details.title.cover,
                        contentDescription = null,
                        modifier = Modifier.width(coverWidth).height(coverWidth / 0.70f),
                        contentScale = ContentScale.Fit,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            details.title.title,
                            color = DownloadLibraryColors.foreground,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val muted = DownloadLibraryColors.foreground.copy(alpha = 0.80f)
                        Text(details.title.sourceName, color = muted, style = MaterialTheme.typography.bodyMedium)
                        val count = downloadCountText(anime, details.title.count)
                        val size = details.title.bytes?.let { downloadSizeText(it) }
                        Text(
                            listOfNotNull(count, size).joinToString(" · "),
                            color = muted,
                            style = MaterialTheme.typography.labelMedium,
                        )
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
                                    stringResource(TLMR.strings.downloads_open_title),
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
                            stringResource(texts.finishedCount, finishedCount, details.items.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                        LinearProgressIndicator(
                            progress = { finishedCount.toFloat() / details.items.size },
                            modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                            color = accent,
                            trackColor = accent.copy(alpha = 0.18f),
                        )
                    }
                }
                if (details.items.isNotEmpty()) {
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
                                    val action = if (next.started && !next.finished) {
                                        AYMR.strings.action_continue
                                    } else {
                                        texts.openAction
                                    }
                                    Text(stringResource(action), fontWeight = FontWeight.SemiBold)
                                    Text(
                                        LocalContext.current.localizedItemName(next.name, anime),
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
                                Icon(Icons.Outlined.Cast, stringResource(TLMR.strings.downloads_cast_all))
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
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                stringResource(TLMR.strings.downloads_open_title),
                            )
                        }
                        if (onDeleteAll != null) {
                            DownloadedTitleMoreMenu(opening, onDeleteFinished, onDeleteAll, onKeepVideos, accent)
                        }
                    }
                }
            }
        }
    }
}
