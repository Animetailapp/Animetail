package eu.kanade.presentation.player.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityControls(state: PriorityRowsState, landscape: Boolean) {
    if (state.list.order.isEmpty()) return
    if (state.searchOpen) PrioritySearchField(state)
    if (!state.isVideoOptions && (state.canFilterSource || state.categories.isNotEmpty())) {
        PriorityFilters(state, landscape)
    }
}

@Composable
private fun PrioritySearchField(state: PriorityRowsState) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (state.search.isEmpty()) focusRequester.requestFocus()
    }
    TextField(
        value = state.search,
        onValueChange = state::updateSearch,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .focusRequester(focusRequester),
        placeholder = {
            Text(
                stringResource(
                    if (state.isVideoOptions) MR.strings.action_search else AYMR.strings.hoster_priority_search,
                ),
            )
        },
        leadingIcon = {
            IconButton(onClick = state::closeSearch) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(MR.strings.action_close))
            }
        },
        trailingIcon = if (state.search.isNotEmpty()) {
            {
                IconButton(onClick = { state.updateSearch("") }) {
                    Icon(Icons.Outlined.Close, stringResource(AYMR.strings.hoster_priority_clear_search))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { state.submitSearch() }),
    )
}

@Composable
private fun PriorityFilters(state: PriorityRowsState, landscape: Boolean) {
    val chips: @Composable () -> Unit = {
        if (state.canFilterSource) SourceFilterChip(state)
        state.categories.forEach { type ->
            FilterChip(
                selected = state.activeCategory == type,
                onClick = { state.toggleCategory(type) },
                label = { Text(stringResource(type.label)) },
            )
        }
    }
    if (landscape) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { chips() }
    } else {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { chips() }
    }
}

@Composable
private fun SourceFilterChip(state: PriorityRowsState) {
    Box {
        FilterChip(
            selected = state.selectedSource != null,
            onClick = state::openSources,
            label = {
                Text(state.selectedSource ?: stringResource(AYMR.strings.hoster_priority_sources))
            },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = state.showSources, onDismissRequest = state::closeSources) {
            DropdownMenuItem(
                text = { Text(stringResource(AYMR.strings.hoster_priority_all_sources)) },
                onClick = { state.selectSource(null) },
            )
            state.sourceNames.forEach { source ->
                DropdownMenuItem(
                    text = { Text(source) },
                    onClick = { state.selectSource(source) },
                )
            }
        }
    }
}
