package eu.kanade.tachiyomi.ui.watchparty.alpha

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.util.system.openInBrowser
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The name of the feature, with the phase it's in. */
@Composable
internal fun AlphaTitle(onOpenInfo: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        AppBarTitle(stringResource(TLMR.strings.watch_party), Modifier.weight(1f, fill = false))
        Surface(
            onClick = onOpenInfo,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = stringResource(TLMR.strings.watch_party_alpha),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

/** Shown until it's understood. The title still opens the rest afterwards. */
@Composable
internal fun AlphaNotice(onOpenInfo: () -> Unit, onUnderstood: () -> Unit, modifier: Modifier = Modifier) {
    PartyCard(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium)) {
            IconBadge(Icons.Outlined.Science)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(TLMR.strings.watch_party_alpha_notice),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(TLMR.strings.watch_party_alpha_notice_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(Modifier.align(Alignment.End)) {
            TextButton(onClick = onOpenInfo) { Text(stringResource(TLMR.strings.watch_party_alpha_more)) }
            TextButton(onClick = onUnderstood) { Text(stringResource(MR.strings.action_ok)) }
        }
    }
}

@Composable
internal fun AlphaSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_alpha_title),
        subtitle = stringResource(TLMR.strings.watch_party_alpha_subtitle),
        onDismissRequest = onDismiss,
    ) {
        AlphaTopic.entries.forEach { topic ->
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium)) {
                IconBadge(topic.icon)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(topic.title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(topic.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (topic == AlphaTopic.Versions) InstalledVersion()
                }
            }
        }
        OutlinedButton(onClick = { context.openInBrowser(ISSUES_URL) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(TLMR.strings.watch_party_alpha_report))
        }
    }
}

/** To compare it with the one of the others. */
@Composable
private fun InstalledVersion() {
    Text(
        text = stringResource(TLMR.strings.watch_party_alpha_installed_version, BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = MaterialTheme.padding.extraSmall),
    )
}

private enum class AlphaTopic(val icon: ImageVector, val title: StringResource, val text: StringResource) {
    Meaning(
        Icons.Outlined.Science,
        TLMR.strings.watch_party_alpha_meaning,
        TLMR.strings.watch_party_alpha_meaning_text,
    ),
    Reason(
        Icons.Outlined.Groups,
        TLMR.strings.watch_party_alpha_reason,
        TLMR.strings.watch_party_alpha_reason_text,
    ),
    Versions(
        Icons.Outlined.SystemUpdate,
        TLMR.strings.watch_party_alpha_versions,
        TLMR.strings.watch_party_alpha_versions_text,
    ),
    Phases(
        Icons.Outlined.Timeline,
        TLMR.strings.watch_party_alpha_phases,
        TLMR.strings.watch_party_alpha_phases_text,
    ),
}

private const val ISSUES_URL = "https://github.com/Animetailapp/Animetail/issues"
