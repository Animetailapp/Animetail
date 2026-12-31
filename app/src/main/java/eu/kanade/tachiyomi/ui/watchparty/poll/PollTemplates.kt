package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.components.isWideSheet
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Common questions with their answers. In a line that moves sideways, or one below the other when they have a side. */
@Composable
internal fun PollTemplates(
    chosen: String,
    onUse: (question: String, answers: List<String>, allowsSeveral: Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        SectionTitle(stringResource(TLMR.strings.watch_party_poll_templates))
        val chip = @Composable { template: PollTemplate, modifier: Modifier ->
            val question = stringResource(template.question)
            val answers = template.answers.map { stringResource(it) }
            TemplateChip(template.icon, question, isChosen = question == chosen, modifier) {
                onUse(question, answers, template.allowsSeveral)
            }
        }
        if (isWideSheet()) {
            PollTemplate.entries.forEach { chip(it, Modifier.fillMaxWidth()) }
        } else {
            LazyHorizontalStaggeredGrid(
                rows = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(TEMPLATE_HEIGHT * 2 + MaterialTheme.padding.small),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                horizontalItemSpacing = MaterialTheme.padding.small,
            ) { items(PollTemplate.entries) { chip(it, Modifier) } }
        }
    }
}

@Composable
private fun TemplateChip(
    icon: ImageVector,
    question: String,
    isChosen: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isChosen,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (isChosen) colors.primaryContainer else colors.surface,
        contentColor = if (isChosen) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier.heightIn(min = TEMPLATE_HEIGHT).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, Modifier.size(20.dp), tint = colors.primary)
            Text(question, style = MaterialTheme.typography.labelLarge, maxLines = 2)
        }
    }
}

private val TEMPLATE_HEIGHT = 48.dp
