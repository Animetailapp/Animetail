package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.player.loader.saveServerVariantOrders
import mihon.app.di.appGraph

private val VariantOrderSaver = listSaver<Map<String, List<String>>, ArrayList<String>>(
    save = { orders -> orders.map { (key, order) -> ArrayList(listOf(key) + order) } },
    restore = { orders -> orders.associate { it.first() to it.drop(1) } },
)

@Composable
internal fun HosterPriorityEditor(
    initialServers: PriorityList?,
    onSave: (PriorityList, PriorityList?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialOptions: PriorityList? = null,
    scopeLabel: String? = null,
    sourcesByServer: Map<String, List<String>> = emptyMap(),
    variantsByServer: Map<String, List<ServerVariant>> = emptyMap(),
) {
    var servers by rememberSaveable(stateSaver = PriorityList.Saver) {
        mutableStateOf(initialServers ?: PriorityList(emptyList(), emptySet()))
    }
    var options by rememberSaveable(stateSaver = PriorityList.Saver) {
        mutableStateOf(initialOptions ?: PriorityList(emptyList(), emptySet()))
    }
    val preferences = LocalContext.current.appGraph.playerPreferences
    var variantOrders by rememberSaveable(stateSaver = VariantOrderSaver) {
        mutableStateOf(emptyMap<String, List<String>>())
    }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    val tabState = rememberSaveableStateHolder()
    val hasChanges =
        initialServers != null &&
            (servers != initialServers || initialOptions?.let { options != it } == true || variantOrders.isNotEmpty())

    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val tabs: (@Composable () -> Unit)? = initialOptions?.let {
        { PriorityTabs(showOptions = showOptions, onSelect = { showOptions = it }) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (initialServers == null) {
            PriorityHeader(scopeLabel, landscape, tabs)
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        } else {
            val editingOptions = showOptions && initialOptions != null
            tabState.SaveableStateProvider(editingOptions) {
                PriorityRows(
                    list = if (editingOptions) options else servers,
                    onChange = { if (editingOptions) options = it else servers = it },
                    onDragMove = { from, to, visibleNames ->
                        if (editingOptions) {
                            options = options.move(from, to, options.order.filter(visibleNames::contains))
                        } else {
                            servers = servers.move(from, to, servers.order.filter(visibleNames::contains))
                        }
                    },
                    isVideoOptions = editingOptions,
                    sourcesByServer = if (editingOptions) emptyMap() else sourcesByServer,
                    variantsByServer = if (editingOptions) emptyMap() else variantsByServer,
                    variantOrder = { key -> variantOrders[key] ?: preferences.serverVariantOrder(key).get() },
                    onVariantOrderChange = { key, order -> variantOrders = variantOrders + (key to order) },
                    landscape = landscape,
                    header = { rowsState ->
                        PriorityHeader(scopeLabel, landscape, tabs) { PriorityHeaderActions(rowsState) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        PriorityFooter(
            hasChanges = hasChanges,
            onCancel = onCancel,
            onSave = {
                preferences.saveServerVariantOrders(variantOrders)
                onSave(servers, options.takeIf { initialOptions != null && it != initialOptions })
            },
        )
    }
}
