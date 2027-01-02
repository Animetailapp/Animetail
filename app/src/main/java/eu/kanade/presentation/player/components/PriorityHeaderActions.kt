package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityHeaderActions(state: PriorityRowsState) {
    if (state.list.order.isEmpty()) return
    IconButton(onClick = if (state.searchOpen) state::closeSearch else state::openSearch) {
        Icon(Icons.Outlined.Search, stringResource(MR.strings.action_search))
    }
    if (!state.canFilterSource && !state.hasUnknownSource) return
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Outlined.MoreVert, stringResource(MR.strings.label_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (state.canFilterSource) {
                CheckableItem(AYMR.strings.hoster_priority_group_by_source, state.groupBySource) {
                    state.toggleGroupBySource()
                    menuOpen = false
                }
            }
            if (state.hasUnknownSource) {
                CheckableItem(AYMR.strings.hoster_priority_hide_unknown_source, state.hideUnknownSource) {
                    state.toggleHideUnknownSource()
                    menuOpen = false
                }
            }
        }
    }
}

@Composable
private fun CheckableItem(text: StringResource, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(text)) },
        onClick = onClick,
        trailingIcon = { if (checked) Icon(Icons.Outlined.Check, contentDescription = null) },
    )
}
