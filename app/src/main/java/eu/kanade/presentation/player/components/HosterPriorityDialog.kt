package eu.kanade.presentation.player.components

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.ui.player.loader.HosterCache
import eu.kanade.tachiyomi.ui.player.loader.SourceServerNames
import mihon.app.di.appGraph

@Composable
internal fun HosterPriorityDialog(
    hosterNames: List<String>?,
    disabledNames: Set<String>,
    scopeLabel: String,
    sourcesByServer: Map<String, List<String>>,
    variantsByServer: Map<String, List<ServerVariant>>,
    onConfirm: (List<String>, Set<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    FullScreenPriorityDialog(onDismissRequest) {
        key(hosterNames != null) {
            HosterPriorityEditor(
                initialServers = hosterNames?.let { PriorityList.from(it, disabledNames) },
                scopeLabel = scopeLabel,
                sourcesByServer = sourcesByServer,
                variantsByServer = variantsByServer,
                onSave = { servers, _ -> onConfirm(servers.order, servers.disabled) },
                onCancel = onDismissRequest,
            )
        }
    }
}

@Composable
internal fun FullScreenPriorityDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                content()
            }
        }
    }
}

internal data class ServerCatalog(
    val names: List<String>,
    val sources: Map<String, List<String>>,
    val variants: Map<String, List<ServerVariant>>,
)

internal fun loadServerCatalog(context: Context, sourceId: Long? = null): ServerCatalog {
    val known = SourceServerNames.shared(context).snapshot()
    val cached = HosterCache.shared(context).serverCatalog()
    val manager = context.appGraph.animeSourceManager
    val names = linkedMapOf<String, String>()
    val sources = mutableMapOf<String, MutableSet<String>>()
    val variants = mutableMapOf<String, MutableSet<ServerVariant>>()
    val ids = sourceId?.let(::setOf) ?: (known.keys + cached.keys)
    val labels = sourceLabels(
        ids.map { id -> manager.getOrStub(id).let { SourceIdentity(id, it.name, it.lang) } },
    )
    for (id in ids) {
        val source = labels.getValue(id)
        val cachedServers = cached[id].orEmpty()
        for (name in known[id].orEmpty() + cachedServers.keys) {
            val key = name.lowercase()
            names.putIfAbsent(key, name)
            sources.getOrPut(key, ::linkedSetOf).add(source)
            val choices = cachedServers[name].orEmpty().map { ServerVariant(it, source, id) }
                .ifEmpty { listOf(ServerVariant(null, source, id)) }
            variants.getOrPut(key, ::linkedSetOf).addAll(choices)
        }
    }
    return ServerCatalog(
        names = names.values.toList(),
        sources = sources.mapValues { (_, names) -> names.sorted() },
        variants = variants.mapValues { (_, titles) -> titles.toList() },
    )
}
