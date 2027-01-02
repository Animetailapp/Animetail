package eu.kanade.presentation.player.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun PriorityRows(
    list: PriorityList,
    onChange: (PriorityList) -> Unit,
    onDragMove: (String, String, Set<String>) -> Unit,
    isVideoOptions: Boolean,
    sourcesByServer: Map<String, List<String>>,
    variantsByServer: Map<String, List<ServerVariant>>,
    variantOrder: (String) -> List<String>,
    onVariantOrderChange: (String, List<String>) -> Unit,
    landscape: Boolean,
    header: @Composable (PriorityRowsState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val variants = ServerVariantOrders(variantsByServer, variantOrder, onVariantOrderChange)
    val state = rememberPriorityRowsState(list, sourcesByServer, isVideoOptions, variants, onChange, onDragMove)
    Column(modifier) {
        header(state)
        PriorityBody(state, landscape, Modifier.weight(1f))
    }

    // The editor lives in a dialog whose own back callback would close everything; close the sheet first.
    BackHandler(enabled = state.detail != null, onBack = state::dismissDetail)
    state.detail?.let { PriorityDetailSheet(state, it) }
    state.moveName?.let { name ->
        MovePositionDialog(
            name = name,
            rank = state.rank(name),
            count = list.section(name !in list.disabled).size,
            onDismiss = state::dismissMove,
            onConfirm = { position -> state.confirmMove(name, position) },
        )
    }
}

@Composable
private fun PriorityBody(state: PriorityRowsState, landscape: Boolean, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val controlsMaxHeight = maxHeight / 3
        if (landscape && maxWidth >= 520.dp && state.hasControls) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.width(256.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    PriorityControls(state, landscape)
                }
                VerticalDivider(Modifier.fillMaxHeight())
                PriorityServerList(state, Modifier.weight(1f).fillMaxHeight())
            }
        } else if (landscape) {
            Column(Modifier.fillMaxSize()) {
                // Capped instead of weighted, so the list takes all the height the controls leave free.
                Box(Modifier.heightIn(max = controlsMaxHeight).verticalScroll(rememberScrollState())) {
                    Column { PriorityControls(state, landscape) }
                }
                PriorityServerList(state, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                PriorityControls(state, landscape)
                PriorityServerList(state, Modifier.weight(1f))
            }
        }
    }
}
