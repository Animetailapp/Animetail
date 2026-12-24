package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.aniyomi.AYMR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PriorityDetailSheet(state: PriorityRowsState, detail: ServerDetail) {
    val name = detail.name
    val group = detail.group
    val variantOrder = state.variants.of(name, state.variantSource(group))
    val video = state.isVideoOptions
    ModalBottomSheet(onDismissRequest = state::dismissDetail) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PriorityDetailHeader(
                name = name,
                category = state.categoryOf(name).takeUnless { video },
                sources = state.sourcesOf(name, group),
            )
            PriorityAutomaticCard(
                automatic = detail.automatic,
                title = if (video) {
                    AYMR.strings.hoster_priority_preferred
                } else {
                    AYMR.strings.hoster_priority_automatic_switch
                },
                hint = if (video) {
                    AYMR.strings.hoster_priority_preferred_hint
                } else {
                    AYMR.strings.hoster_priority_automatic_hint
                },
                onToggle = { state.toggle(name) },
            )
            if (detail.sectionSize > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetSectionTitle(AYMR.strings.hoster_priority_position)
                    PriorityMoveActions(
                        rank = detail.rank,
                        count = detail.sectionSize,
                        canMoveUp = group.before(name) != null,
                        canMoveDown = group.after(name) != null,
                        onMoveFirst = { state.moveToPosition(name, 1) },
                        onMoveUp = { group.before(name)?.let { state.moveWithin(name, it, group.names) } },
                        onMoveDown = { group.after(name)?.let { state.moveWithin(name, it, group.names) } },
                        onMoveLast = { state.moveToPosition(name, detail.sectionSize) },
                        onMoveToPosition = { state.requestMove(name) },
                    )
                }
            }
            if (variantOrder.ordered.isNotEmpty()) {
                PriorityVariantList(
                    order = variantOrder,
                    onMove = { from, to -> state.variants.move(variantOrder, from, to) },
                    onReset = { state.variants.reset(variantOrder) },
                )
            }
        }
    }
}
