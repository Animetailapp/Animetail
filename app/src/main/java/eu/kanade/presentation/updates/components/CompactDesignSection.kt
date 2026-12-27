package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.domain.updates.model.CompactRowSize
import tachiyomi.domain.updates.model.CompactRowStyle
import tachiyomi.domain.updates.service.ReleaseListPreferences
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

private const val PREVIEW_ROWS = 2

/**
 * The choices for the rows of a compact list, with a sketch of the result.
 *
 * @param hasGenres whether [list] is used by a screen that shows genres.
 */
@Composable
internal fun CompactDesignSection(list: ReleaseListPreferences, hasGenres: Boolean) {
    val design = list.rememberRowDesign()

    DesignPreview(design, hasGenres)
    PillChoice(
        title = TLMR.strings.updates_compact_size,
        options = CompactRowSize.entries,
        selected = design.size,
        label = CompactRowSize::label,
        onSelect = list.rowSize::set,
    )
    PillChoice(
        title = TLMR.strings.updates_compact_style,
        options = CompactRowStyle.entries,
        selected = design.style,
        label = CompactRowStyle::label,
        onSelect = list.rowStyle::set,
    )
    DesignSwitch(
        label = stringResource(TLMR.strings.updates_compact_blur),
        checked = design.blurredBackground,
        onCheckedChange = list.blurredBackground::set,
    )
    DesignSwitch(
        label = stringResource(TLMR.strings.updates_compact_covers),
        checked = design.showCover,
        onCheckedChange = list.showCovers::set,
    )
    if (hasGenres) {
        DesignSwitch(
            label = stringResource(TLMR.strings.updates_compact_genres),
            checked = design.showGenres,
            onCheckedChange = list.showGenres::set,
        )
    }
}

private val CompactRowSize.label: StringResource
    get() = when (this) {
        CompactRowSize.SMALL -> TLMR.strings.updates_compact_size_small
        CompactRowSize.MEDIUM -> TLMR.strings.updates_compact_size_medium
        CompactRowSize.LARGE -> TLMR.strings.updates_compact_size_large
    }

private val CompactRowStyle.label: StringResource
    get() = when (this) {
        CompactRowStyle.JOINED -> TLMR.strings.updates_compact_style_joined
        CompactRowStyle.SEPARATED -> TLMR.strings.updates_compact_style_separated
        CompactRowStyle.DIVIDED -> TLMR.strings.updates_compact_style_divided
    }

@Composable
private fun <T> PillChoice(
    title: StringResource,
    options: List<T>,
    selected: T,
    label: (T) -> StringResource,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            options.forEach { option ->
                QuickFilterPill(
                    label = stringResource(label(option)),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Composable
internal fun DesignSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    summary: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            if (summary != null) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Rows of the chosen design at their real size, with bars instead of texts. */
@Composable
private fun DesignPreview(design: CompactRowDesign, hasGenres: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(design.rowSpacing)) {
        repeat(PREVIEW_ROWS) { index ->
            val position = DayPosition(isFirst = index == 0, isLast = index == PREVIEW_ROWS - 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(design.rowShape(position))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .then(if (design.blurredBackground) Modifier.background(blurSketch()) else Modifier)
                    .padding(horizontal = design.startPadding, vertical = design.verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.contentSpacing),
            ) {
                if (design.showCover) {
                    PreviewBlock(Modifier.size(design.coverWidth, design.coverHeight), design.coverShape)
                }
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp + design.textSpacing),
                ) {
                    PreviewBlock(Modifier.fillMaxWidth(0.6f).height(10.dp))
                    PreviewBlock(Modifier.fillMaxWidth(0.35f).height(8.dp))
                    if (!design.singleDetailLine && (!hasGenres || design.showGenres)) {
                        PreviewBlock(Modifier.fillMaxWidth(0.45f).height(8.dp))
                    }
                }
            }
            if (design.hasDivider(position)) {
                HorizontalDivider(modifier = Modifier.padding(start = design.textStart, end = 16.dp))
            }
        }
    }
}

@Composable
private fun blurSketch(): Brush = with(MaterialTheme.colorScheme) {
    Brush.horizontalGradient(listOf(primary.copy(alpha = 0.35f), tertiary.copy(alpha = 0.2f)))
}

@Composable
private fun PreviewBlock(modifier: Modifier, shape: Shape = CircleShape) {
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)))
}
