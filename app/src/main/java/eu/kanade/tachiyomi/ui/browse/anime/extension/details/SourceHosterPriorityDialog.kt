package eu.kanade.tachiyomi.ui.browse.anime.extension.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.player.components.HosterPriorityDialog
import eu.kanade.presentation.player.components.ServerCatalog
import eu.kanade.presentation.player.components.loadServerCatalog
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Edits the app-wide hoster priority showing only the servers [sourceId] has offered, so the order
 * saved for other extensions is kept.
 */
@Composable
fun SourceHosterPriorityDialog(sourceId: Long, onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.playerPreferences }
    val catalog by produceState<ServerCatalog?>(null, sourceId) {
        value = withIOContext { loadServerCatalog(context, sourceId) }
    }
    val sourceHosters = catalog?.names
    val priority = remember(sourceHosters) {
        HosterPriority(preferences.hosterPriority().get(), preferences.disabledHosters().get())
    }
    val orderedNames = remember(sourceHosters, priority) { sourceHosters?.let { priority.sort(it) { it } } }

    HosterPriorityDialog(
        hosterNames = orderedNames,
        sourcesByServer = catalog?.sources.orEmpty(),
        variantsByServer = catalog?.variants.orEmpty(),
        disabledNames = orderedNames.orEmpty().filter(priority::isDisabled).toSet(),
        scopeLabel = stringResource(TLMR.strings.pref_hosters_priority_source_summary),
        onConfirm = { order, disabledNames ->
            val savedOrder = HosterPriority.parseNames(preferences.hosterPriority().get())
            val savedDisabled = HosterPriority.parseNames(preferences.disabledHosters().get())
            preferences.hosterPriority().set(HosterPriority.joinNames(HosterPriority.mergeOrder(savedOrder, order)))
            preferences.disabledHosters().set(
                HosterPriority.joinNames(HosterPriority.mergeDisabled(savedDisabled, order, disabledNames)),
            )
            onDismissRequest()
        },
        onDismissRequest = onDismissRequest,
    )
}
