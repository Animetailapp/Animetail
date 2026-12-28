package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tachiyomi.domain.updates.model.UpdatesLayout
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

private val OptionShape = RoundedCornerShape(16.dp)
private val PreviewShape = RoundedCornerShape(4.dp)
private val PreviewHeight = 56.dp

/** The two ways to list the updates, each drawn as a small sketch of how it looks. */
@Composable
internal fun UpdatesLayoutPicker(layout: UpdatesLayout, onChange: (UpdatesLayout) -> Unit) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        LayoutOption(
            label = stringResource(TLMR.strings.updates_layout_cards),
            selected = layout == UpdatesLayout.CARDS,
            onClick = { onChange(UpdatesLayout.CARDS) },
            modifier = Modifier.weight(1f),
        ) { CardsSketch() }
        LayoutOption(
            label = stringResource(TLMR.strings.updates_layout_compact),
            selected = layout == UpdatesLayout.COMPACT,
            onClick = { onChange(UpdatesLayout.COMPACT) },
            modifier = Modifier.weight(1f),
        ) { CompactSketch() }
    }
}

@Composable
private fun LayoutOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(OptionShape)
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.4f) else colors.surfaceContainerHigh)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.primary else colors.outlineVariant,
                shape = OptionShape,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(PreviewHeight)) { sketch() }
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CardsSketch() {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
        repeat(3) { SketchBlock(Modifier.weight(1f).height(PreviewHeight)) }
    }
}

@Composable
private fun CompactSketch() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                SketchBlock(Modifier.width(12.dp).height(PreviewHeight))
                SketchBlock(Modifier.weight(1f).align(Alignment.CenterVertically).height(6.dp))
            }
        }
    }
}

@Composable
private fun SketchBlock(modifier: Modifier) {
    Box(modifier.clip(PreviewShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)))
}
