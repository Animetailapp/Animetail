package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import eu.kanade.presentation.player.components.FullScreenPriorityDialog
import eu.kanade.presentation.player.components.HosterPriorityEditor
import eu.kanade.presentation.player.components.PriorityList
import eu.kanade.presentation.player.components.ServerVariant
import eu.kanade.tachiyomi.ui.player.loader.VideoOptionPriority
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The order the priority sheet edits, highest priority first, with what is turned off.
 *
 * @property options the audio and quality options read from the video titles, see [VideoOptionPriority].
 *   Empty when the user left them as they were, so they aren't saved.
 */
data class PriorityChoice(
    val hosters: List<String>,
    val disabledHosters: Set<String>,
    val options: List<String>,
    val disabledOptions: Set<String>,
)

@Composable
fun HosterPrioritySheet(
    initial: PriorityChoice,
    onSave: (PriorityChoice) -> Unit,
    onCancel: () -> Unit,
    onDismissRequest: () -> Unit,
    dismissSheet: Boolean,
    sourceName: String?,
    sourceId: Long?,
    variants: Map<String, List<String>>,
) {
    val initialServers = remember { PriorityList.from(initial.hosters, initial.disabledHosters) }
    val initialOptions = remember {
        PriorityList.from(initial.options, initial.disabledOptions).takeIf { it.order.isNotEmpty() }
    }
    if (dismissSheet) {
        LaunchedEffect(Unit) { onDismissRequest() }
        return
    }
    FullScreenPriorityDialog(onCancel) {
        HosterPriorityEditor(
            initialServers = initialServers,
            initialOptions = initialOptions,
            scopeLabel = stringResource(AYMR.strings.hoster_priority_episode_scope),
            onSave = { servers, options ->
                onSave(
                    PriorityChoice(
                        hosters = servers.order.takeIf { servers != initialServers }.orEmpty(),
                        disabledHosters = servers.disabled,
                        options = options?.order.orEmpty(),
                        disabledOptions = options?.disabled.orEmpty(),
                    ),
                )
            },
            onCancel = onCancel,
            variantsByServer = initialServers.order.associate { server ->
                val key = server.lowercase()
                val choices = variants[key].orEmpty().map { ServerVariant(it, sourceName, sourceId) }
                key to choices.ifEmpty { listOf(ServerVariant(null, sourceName, sourceId)) }
            },
            sourcesByServer = initialServers.order.associate { it.lowercase() to listOfNotNull(sourceName) },
        )
    }
}
