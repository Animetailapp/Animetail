package eu.kanade.presentation.updates.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

private const val SEEN_COVER_ALPHA = 0.5f
private const val SUBTITLE_ALPHA = 0.8f
private val CardShape = RoundedCornerShape(12.dp)

/**
 * A 2:3 cover card for one update, with the entry title and the episode or chapter over a scrim.
 *
 * @param cover model Coil loads the cover from.
 * @param progress how far through a started episode, or null when there is nothing to show.
 * @param onClickTitle opens the entry; null in selection mode, where a tap on the text selects instead.
 * @param fetchTime when the update was found, drawn top left.
 * @param seen dims the cover and adds the [seenText] pill above the title; for a group, whether all of its items are seen.
 * @param progressText where a started update stands, e.g. "18 min left" or "Page 12", shown as a pill above the title.
 * @param extraCount items of the same entry folded into this card, shown as [extraCountText] when above 0.
 * @param downloadIndicator the download state of this update, drawn top right; null on group cards.
 */
@Composable
fun UpdateGridCard(
    cover: Any?,
    title: String,
    subtitle: String,
    fetchTime: String,
    seen: Boolean,
    seenText: String,
    progressText: String? = null,
    selected: Boolean,
    progress: Float?,
    bookmarked: Boolean,
    fillermarked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickTitle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    extraCount: Int = 0,
    extraCountText: String = "",
    downloadIndicator: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val longClick = {
        onLongClick()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .updateCardBorder(CardShape)
            .combinedClickable(onClick = onClick, onLongClick = longClick),
    ) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (seen) SEEN_COVER_ALPHA else 1f),
            contentScale = ContentScale.Crop,
        )
        UpdateCoverScrim(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.65f),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .combinedClickable(onClick = onClickTitle ?: onClick, onLongClick = longClick)
                .padding(
                    start = MaterialTheme.padding.small,
                    end = MaterialTheme.padding.small,
                    top = MaterialTheme.padding.small,
                    bottom = if (progress != null) MaterialTheme.padding.small + 10.dp else MaterialTheme.padding.small,
                ),
        ) {
            if (extraCount > 0 || seen || progressText != null) {
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (seen) UpdatePill(text = seenText, icon = Icons.Filled.Check)
                    if (extraCount > 0) UpdatePill(text = extraCountText)
                    if (progressText != null) UpdatePill(text = progressText)
                }
            }
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = SUBTITLE_ALPHA),
            )
        }

        if (progress != null) {
            UpdateProgressBar(
                progress = progress,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                height = 4.dp,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = MaterialTheme.padding.small, top = MaterialTheme.padding.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            UpdatePill(text = fetchTime, icon = Icons.Outlined.Schedule)
            if (bookmarked) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (fillermarked) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Label,
                    contentDescription = stringResource(AYMR.strings.action_filter_fillermarked),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        if (!selected && downloadIndicator != null) {
            UpdateDownloadIndicatorBadge(modifier = Modifier.align(Alignment.TopEnd), indicator = downloadIndicator)
        }

        if (selected) {
            UpdateSelectionOverlay()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), CardShape),
            )
            UpdateSelectedBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}
