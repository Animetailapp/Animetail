package eu.kanade.presentation.updates.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

private const val SEEN_ALPHA = 0.5f
private val EndPadding = 8.dp

/**
 * What a compact row tells about one update.
 *
 * @property details when it was found and, once started, how much is left.
 * @property progress how far through a started episode, or null when there is nothing to show.
 */
class UpdateRowText(
    val name: String,
    val details: String,
    val seen: Boolean,
    val progress: Float?,
    val bookmarked: Boolean,
    val fillermarked: Boolean,
)

/** What touching a compact row does. */
class UpdateRowClicks(val onClick: () -> Unit, val onLongClick: () -> Unit)

/**
 * One title of the compact updates: its cover, the newest update and how it stands.
 *
 * @param onClickCover opens the entry; null in selection mode, where touching the cover selects instead.
 * @param extraCount older updates of the same day folded into this row; [groupUpdates] lists them once [expanded].
 * @param onToggleExpanded opens or closes that list from the count, as the row itself opens the newest update meanwhile.
 */
@Composable
fun UpdateCompactRow(
    cover: Any?,
    title: String,
    text: UpdateRowText,
    selected: Boolean,
    clicks: UpdateRowClicks,
    onClickCover: (() -> Unit)?,
    design: CompactRowDesign,
    position: DayPosition,
    modifier: Modifier = Modifier,
    extraCount: Int = 0,
    extraCountText: String = "",
    expanded: Boolean = false,
    onToggleExpanded: () -> Unit = {},
    downloadIndicator: (@Composable () -> Unit)? = null,
    groupUpdates: @Composable () -> Unit = {},
) {
    CompactRowSurface(cover, design, position, modifier) {
        Column {
            Row(
                modifier = Modifier
                    .selectableUpdate(selected, clicks)
                    .padding(
                        start = design.startPadding,
                        top = design.verticalPadding,
                        end = EndPadding,
                        bottom = design.verticalPadding,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.contentSpacing),
            ) {
                if (design.showCover) {
                    RowCover(cover, design, seen = text.seen, selected = selected, onClick = onClickCover)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(design.textSpacing),
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.alpha(if (text.seen) SEEN_ALPHA else 1f),
                        maxLines = design.titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        style = design.titleStyle,
                        fontWeight = FontWeight.SemiBold,
                    )
                    UpdateTexts(text, design)
                }
                if (extraCount == 0 || expanded) downloadIndicator?.invoke()
                if (extraCount > 0) {
                    ExtraCountPill(extraCount, extraCountText, expanded, onClick = onToggleExpanded)
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(bottom = 4.dp)) { groupUpdates() }
            }
        }
    }
}

/** An update listed under its title once the row is expanded. */
@Composable
fun UpdateCompactChildRow(
    design: CompactRowDesign,
    text: UpdateRowText,
    selected: Boolean,
    clicks: UpdateRowClicks,
    downloadIndicator: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableUpdate(selected, clicks)
            .heightIn(min = 48.dp)
            // Lined up with the texts beside the cover
            .padding(start = design.textStart, end = EndPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.contentSpacing),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(design.textSpacing),
        ) { UpdateTexts(text, design) }
        downloadIndicator()
    }
}

@Composable
private fun UpdateTexts(text: UpdateRowText, design: CompactRowDesign) {
    val alpha = if (text.seen) SEEN_ALPHA else 1f
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!text.seen) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
        if (text.bookmarked) Mark(Icons.Filled.Bookmark, stringResource(MR.strings.action_filter_bookmarked))
        if (text.fillermarked) {
            Mark(Icons.AutoMirrored.Filled.Label, stringResource(AYMR.strings.action_filter_fillermarked))
        }
        Text(
            text = text.name,
            // Only the name is cut short, so the details always stay readable.
            modifier = Modifier.weight(1f, fill = false).alpha(alpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        if (design.singleDetailLine) UpdateDetails(text.details, design.detailColor, alpha)
    }
    if (!design.singleDetailLine) UpdateDetails(text.details, design.detailColor, alpha)
    text.progress?.let { progress ->
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp).heightIn(max = 2.dp),
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun UpdateDetails(details: String, color: Color, alpha: Float) {
    Text(
        text = details,
        modifier = Modifier.alpha(alpha),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelSmall,
        color = color,
    )
}

@Composable
private fun Mark(icon: ImageVector, description: String) {
    Icon(icon, description, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun RowCover(
    cover: Any?,
    design: CompactRowDesign,
    seen: Boolean,
    selected: Boolean,
    onClick: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .size(width = design.coverWidth, height = design.coverHeight)
            .clip(design.coverShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(MR.strings.history_open_details),
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().alpha(if (seen) SEEN_ALPHA else 1f),
            contentScale = ContentScale.Crop,
        )
        if (selected) {
            UpdateSelectionOverlay()
            UpdateSelectedBadge()
        }
    }
}

@Composable
private fun ExtraCountPill(count: Int, description: String, expanded: Boolean, onClick: () -> Unit) {
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "groupUpdates")
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, top = 4.dp, end = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "+$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = description,
            modifier = Modifier.size(18.dp).rotate(chevronRotation),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun Modifier.selectableUpdate(isSelected: Boolean, clicks: UpdateRowClicks): Modifier {
    val haptic = LocalHapticFeedback.current
    val background = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else null
    return this
        .then(if (background != null) Modifier.background(background) else Modifier)
        .semantics { selected = isSelected }
        .combinedClickable(
            onClick = clicks.onClick,
            onLongClick = {
                clicks.onLongClick()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
        )
}
