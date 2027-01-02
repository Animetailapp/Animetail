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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

private val HeroShape = RoundedCornerShape(20.dp)
private val WideShape = RoundedCornerShape(16.dp)
private val HeroHeight = 210.dp

// Room under the text for the progress bar so it never touches the episode line.
private val ProgressBarClearance = 10.dp
private const val WIDE_ASPECT_RATIO = 4f / 3f
private const val WIDE_SCREEN_ASPECT_RATIO = 16f / 9f
private val WideScreenMaxHeight = 280.dp

/** Size of the large card of a day or of one of the two cards under it. */
enum class UpdateFeatureSize { HERO, WIDE }

/**
 * Large card for the first updates of a day: the cover fills the card, with the entry title and the
 * episode or chapter at the bottom left. A seen update dims the cover and adds the [seenText] pill.
 *
 * @param cover model Coil loads the cover from.
 * @param subtitle episode or chapter name.
 * @param fetchTime when the update was found, e.g. "2 h ago", drawn top left.
 * @param seen dims the cover and adds the [seenText] pill; for a group, whether all of its items are seen.
 * @param seenText label of the seen pill.
 * @param progressText where a started update stands, e.g. "18 min left" or "Page 12", shown as a pill above the title.
 * @param extraCount items of the same entry folded into this card, shown as [extraCountText] when above 0.
 * @param progress how far through a started episode, or null when there is nothing to show.
 * @param onClickTitle opens the entry; null in selection mode, where a tap on the title selects instead.
 * @param downloadIndicator the download state of this update, drawn top right; null on group cards.
 */
@Composable
fun UpdateFeatureCard(
    size: UpdateFeatureSize,
    cover: Any?,
    title: String,
    subtitle: String,
    fetchTime: String,
    seen: Boolean,
    seenText: String,
    progressText: String? = null,
    selected: Boolean,
    progress: Float?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickTitle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    extraCount: Int = 0,
    extraCountText: String = "",
    downloadIndicator: (@Composable () -> Unit)? = null,
) {
    val hero = size == UpdateFeatureSize.HERO
    val shape = if (hero) HeroShape else WideShape
    val haptic = LocalHapticFeedback.current
    val longClick = {
        onLongClick()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (hero &&
                    !heroBesideWideCards()
                ) {
                    Modifier.height(HeroHeight)
                } else {
                    Modifier.aspectRatio(WIDE_ASPECT_RATIO)
                },
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .updateCardBorder(shape)
            .combinedClickable(onClick = onClick, onLongClick = longClick),
    ) {
        UpdateFeatureBackground(cover = cover, seen = seen)

        UpdatePill(
            text = fetchTime,
            icon = Icons.Outlined.Schedule,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = MaterialTheme.padding.small, top = MaterialTheme.padding.small),
        )
        if (!selected && downloadIndicator != null) {
            UpdateDownloadIndicatorBadge(modifier = Modifier.align(Alignment.TopEnd), indicator = downloadIndicator)
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = if (hero) MaterialTheme.padding.medium else MaterialTheme.padding.small,
                    end = MaterialTheme.padding.small,
                    bottom = (if (hero) MaterialTheme.padding.medium else MaterialTheme.padding.small) +
                        if (progress != null) ProgressBarClearance else 0.dp,
                ),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onClickTitle ?: onClick, onLongClick = longClick),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (extraCount > 0 || seen || progressText != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (seen) UpdatePill(text = seenText, icon = Icons.Filled.Check)
                        if (extraCount > 0) UpdatePill(text = extraCountText)
                        if (progressText != null) UpdatePill(text = progressText)
                    }
                }
                Text(
                    text = title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = if (hero) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = if (seen) subtitle else stringResource(TLMR.strings.updates_new_entry, subtitle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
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

        if (selected) {
            UpdateSelectionOverlay()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), shape),
            )
            UpdateSelectedBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

/**
 * Takes the full width at [ratio], but no taller than [maxHeight]: a card spanning a whole landscape row
 * would otherwise be taller than the screen.
 */
private fun Modifier.aspectRatioUpTo(ratio: Float, maxHeight: Dp): Modifier = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = minOf(
        (width / ratio).roundToInt(),
        maxHeight.roundToPx(),
    ).coerceIn(constraints.minHeight, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(0, 0) }
}
