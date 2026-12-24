package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DragHandle
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityServerList(state: PriorityRowsState, modifier: Modifier = Modifier) {
    val unknownSource = stringResource(AYMR.strings.hoster_priority_unknown_source)
    val moveUp = stringResource(AYMR.strings.hoster_priority_move_up)
    val moveDown = stringResource(AYMR.strings.hoster_priority_move_down)
    val reorderState = rememberReorderableLazyListState(state.lazyState) { from, to ->
        state.onReorder(from.key as String, to.key as String)
    }
    Box(modifier.fillMaxWidth()) {
        ServerRows(state, reorderState, unknownSource, moveUp, moveDown)
        if (state.manual.count > 0 && !state.isEmpty) {
            SectionJump(state, Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

@Composable
private fun SectionJump(state: PriorityRowsState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val inManual by remember(state) {
        derivedStateOf {
            val list = state.lazyState
            val header = state.manualHeaderIndex() ?: return@derivedStateOf false
            // A short manual section can't scroll its header to the top, so reaching the end counts too.
            list.firstVisibleItemIndex >= header ||
                (!list.canScrollForward && list.layoutInfo.visibleItemsInfo.any { it.index == header })
        }
    }
    val canScroll = state.lazyState.canScrollForward || state.lazyState.canScrollBackward
    if (!canScroll) return
    val label = if (inManual) {
        stringResource(state.automaticLabel)
    } else {
        "${stringResource(state.manualLabel)} · ${state.manual.count}"
    }
    SectionJumpButton(
        label = label,
        towardsManual = !inManual,
        modifier = modifier,
        onClick = {
            scope.launch {
                if (inManual) {
                    state.lazyState.animateScrollToItem(0)
                } else {
                    state.showManual()
                    state.manualHeaderIndex()?.let { state.lazyState.animateScrollToItem(it) }
                }
            }
        },
    )
}

@Composable
private fun ServerRows(
    state: PriorityRowsState,
    reorderState: ReorderableLazyListState,
    unknownSource: String,
    moveUp: String,
    moveDown: String,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state.lazyState,
        // Bottom room so the floating section shortcut never hides the last row's switch.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
    ) {
        if (state.list.order.isEmpty()) {
            item { EmptyMessage(state) }
            return@LazyColumn
        }
        item(key = "help") {
            Text(
                text = stringResource(state.helpText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        state.groupPriority?.let { prioritized ->
            item(key = "banner") {
                PriorityGroupBanner(
                    count = state.automatic.count,
                    onMoveFirst = { state.update(prioritized) },
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        if (state.isEmpty) item(key = "empty") { EmptyMessage(state) }
        sectionItems(state, state.automatic, unknownSource, reorderState, moveUp, moveDown)
        sectionItems(state, state.manual, unknownSource, reorderState, moveUp, moveDown)
    }
}

@Composable
private fun EmptyMessage(state: PriorityRowsState) {
    Text(
        text = stringResource(state.emptyMessage),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(12.dp),
    )
}

private fun LazyListScope.sectionItems(
    state: PriorityRowsState,
    section: PrioritySection,
    unknownSource: String,
    reorderState: ReorderableLazyListState,
    moveUp: String,
    moveDown: String,
) {
    if (section.count == 0 && (state.isEmpty || !section.automatic)) return
    val collapsible = !section.automatic
    val collapsed = collapsible && state.manualCollapsed
    item(key = "section:${section.tag}") {
        PrioritySectionHeader(
            title = stringResource(if (section.automatic) state.automaticLabel else state.manualLabel),
            count = section.count,
            modifier = Modifier.animateItem(),
            collapsed = collapsed,
            onToggle = if (collapsible) state::toggleManualCollapsed else null,
        )
    }
    if (collapsed) return
    if (section.count == 0) {
        item(key = "none:${section.tag}") {
            Text(
                text = stringResource(AYMR.strings.hoster_priority_no_automatic),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    section.groups.forEach { group ->
        groupItems(state, section, group, unknownSource, reorderState, moveUp, moveDown)
    }
}

private fun LazyListScope.groupItems(
    state: PriorityRowsState,
    section: PrioritySection,
    group: ServerGroup,
    unknownSource: String,
    reorderState: ReorderableLazyListState,
    moveUp: String,
    moveDown: String,
) {
    val collapseKey = section.collapseKey(group)
    val collapsed = section.grouped && collapseKey in state.collapsedGroups
    if (section.grouped) {
        item(key = "heading:$collapseKey") {
            SourceGroupHeader(
                name = group.source ?: unknownSource,
                count = group.names.size,
                collapsed = collapsed,
                onToggle = { state.toggleGroupCollapsed(collapseKey) },
                hint = if (group.source ==
                    null
                ) {
                    stringResource(AYMR.strings.hoster_priority_unknown_source_hint)
                } else {
                    null
                },
            )
        }
    }
    if (collapsed) return
    val reorderable = group.names.size > 1
    itemsIndexed(group.names, key = { _, name -> section.rowKey(group, name) }) { index, name ->
        ReorderableItem(reorderState, key = section.rowKey(group, name), enabled = reorderable) { dragging ->
            PriorityRow(
                name = name,
                rank = state.rank(name),
                automatic = section.automatic,
                sources = state.sourcesOf(name, group),
                variantCount = state.variants.of(name, state.variantSource(group)).ordered.size,
                category = state.categoryOf(name),
                positionInBlock = index,
                blockSize = group.names.size,
                onClick = { state.openDetail(name, group) },
                onToggle = { state.toggle(name) },
                modifier = Modifier
                    .animateItem()
                    .semantics {
                        customActions = buildList {
                            group.before(name)?.let { add(moveAction(moveUp, state, name, it, group)) }
                            group.after(name)?.let { add(moveAction(moveDown, state, name, it, group)) }
                        }
                    },
                dragging = dragging,
                dragHandle = if (reorderable) {
                    {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.DragHandle,
                            contentDescription = null,
                            modifier = Modifier.draggableHandle().padding(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

private fun moveAction(
    label: String,
    state: PriorityRowsState,
    name: String,
    target: String,
    group: ServerGroup,
) = CustomAccessibilityAction(label) {
    state.moveWithin(name, target, group.names)
    true
}
