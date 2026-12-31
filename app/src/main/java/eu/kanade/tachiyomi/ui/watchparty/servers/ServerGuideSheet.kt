package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.watchparty.components.ChoiceRow
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.components.icon
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.util.system.copyToClipboard
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** How to publish a server without knowing how to program, from a phone or a computer. */
@Composable
internal fun ServerGuideSheet(onAdd: () -> Unit, onDismiss: () -> Unit) {
    var device by rememberSaveable { mutableStateOf(GuideDevice.Phone) }
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_server_guide),
        subtitle = stringResource(TLMR.strings.watch_party_guide_intro),
        onDismissRequest = onDismiss,
    ) {
        ChoiceRow(
            title = stringResource(TLMR.strings.watch_party_guide_device),
            options = GuideDevice.entries,
            selected = device,
            label = { stringResource(it.text) },
            onSelect = { device = it },
        )
        StepText(stringResource(TLMR.strings.watch_party_guide_choose_one))
        GuideMethod.entries.filter { device in it.devices }.forEachIndexed { index, method ->
            key(device, method) { MethodCard(method, startsExpanded = index == 0) }
        }
        SectionTitle(stringResource(TLMR.strings.watch_party_guide_finish))
        FINISH_STEPS.forEachIndexed { index, step -> NumberedStep(index + 1, GuideStep(step)) }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(TLMR.strings.watch_party_server_add))
        }
        CollapsibleSection(
            title = stringResource(TLMR.strings.watch_party_guide_problems),
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            color = MaterialTheme.colorScheme.surface,
        ) {
            GuideProblem.entries.forEach { problem ->
                Text(stringResource(problem.title), style = MaterialTheme.typography.titleSmall)
                StepText(stringResource(problem.solution))
            }
        }
    }
}

@Composable
private fun MethodCard(method: GuideMethod, startsExpanded: Boolean) {
    CollapsibleSection(
        title = stringResource(method.title),
        summary = stringResource(method.effort),
        icon = method.icon,
        color = MaterialTheme.colorScheme.surface,
        startsExpanded = startsExpanded,
    ) {
        StepText(stringResource(method.needs))
        method.steps.forEachIndexed { index, step -> NumberedStep(index + 1, step) }
    }
}

@Composable
private fun NumberedStep(number: Int, step: GuideStep) {
    val uriHandler = LocalUriHandler.current
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                Text(number.toString(), style = MaterialTheme.typography.labelLarge)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
            Text(stringResource(step.text), style = MaterialTheme.typography.bodyMedium)
            step.command?.let { Command(it) }
            step.link?.let { link ->
                FilledTonalButton(onClick = { uriHandler.openUri(link) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(
                        stringResource(TLMR.strings.watch_party_guide_open_page),
                        Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
        }
    }
}

@Composable
private fun Command(command: String) {
    val context = LocalContext.current
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = command,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f).padding(start = MaterialTheme.padding.mediumSmall),
            )
            IconButton(onClick = { context.copyToClipboard(command, command) }) {
                Icon(Icons.Outlined.ContentCopy, stringResource(MR.strings.action_copy_to_clipboard))
            }
        }
    }
}

private val FINISH_STEPS = listOf(
    TLMR.strings.watch_party_guide_finish_address,
    TLMR.strings.watch_party_guide_finish_check,
    TLMR.strings.watch_party_guide_finish_add,
)
