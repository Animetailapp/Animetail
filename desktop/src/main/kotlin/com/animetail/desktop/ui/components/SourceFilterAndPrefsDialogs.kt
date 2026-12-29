package com.animetail.desktop.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.ConfigurableAnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import java.util.Locale
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ExpandLess
import mihon.icons.materialsymbols.rounded.Save

@Composable
fun SourceFilterDialog(
    sourceName: String,
    animeFilters: AnimeFilterList?,
    mangaFilters: FilterList?,
    onApplyAnime: (AnimeFilterList) -> Unit,
    onApplyManga: (FilterList) -> Unit,
    onSaveToFeed: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var version by remember { mutableIntStateOf(0) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var showSaveFeedDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val animeDefaults = remember(animeFilters) {
        animeFilters?.let { snapshotAnimeFilters(it) }.orEmpty()
    }
    val mangaDefaults = remember(mangaFilters) {
        mangaFilters?.let { snapshotMangaFilters(it) }.orEmpty()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                    Text(
                        text = stringRes("action_filter", "Filter"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = sourceName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()

                val currentVersion = version
                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(start = 24.dp, end = 28.dp, top = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (animeFilters != null) {
                            if (animeFilters.isEmpty()) {
                                Text(
                                    text = stringRes("action_filter_empty", "No filters available for this source."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                animeFilters.forEachIndexed { index, filter ->
                                    RenderAnimeFilter(
                                        filter = filter,
                                        pathKey = "a_$index",
                                        version = currentVersion,
                                        expandedGroups = expandedGroups,
                                        onChanged = { version++ },
                                    )
                                }
                            }
                        } else if (mangaFilters != null) {
                            if (mangaFilters.isEmpty()) {
                                Text(
                                    text = stringRes("action_filter_empty", "No filters available for this source."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                mangaFilters.forEachIndexed { index, filter ->
                                    RenderMangaFilter(
                                        filter = filter,
                                        pathKey = "m_$index",
                                        version = currentVersion,
                                        expandedGroups = expandedGroups,
                                        onChanged = { version++ },
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(scrollState)
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                if (animeFilters != null) restoreAnimeFilters(animeFilters, animeDefaults)
                                if (mangaFilters != null) restoreMangaFilters(mangaFilters, mangaDefaults)
                                version++
                            },
                        ) {
                            Text(stringRes("action_reset", "Reset"))
                        }
                        if (onSaveToFeed != null) {
                            TextButton(onClick = { showSaveFeedDialog = true }) {
                                Icon(MaterialSymbols.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringRes("desktop_save_search", "Save search"))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
                        Button(
                            onClick = {
                                if (animeFilters != null) {
                                    onApplyAnime(animeFilters)
                                } else if (mangaFilters != null) {
                                    onApplyManga(mangaFilters)
                                }
                                onDismiss()
                            },
                        ) {
                            Text(stringRes("action_apply", "Apply"))
                        }
                    }
                }
            }
        }
    }

    if (showSaveFeedDialog && onSaveToFeed != null) {
        var feedName by remember { mutableStateOf(sourceName) }
        AlertDialog(
            onDismissRequest = { showSaveFeedDialog = false },
            title = { Text(stringRes("desktop_save_search", "Save search"), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = feedName,
                    onValueChange = { feedName = it },
                    label = { Text(stringRes("name", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showSaveFeedDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    enabled = feedName.isNotBlank(),
                    onClick = {
                        onSaveToFeed(feedName.trim())
                        showSaveFeedDialog = false
                    },
                ) {
                    Text(stringRes("action_save", "Save"), fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun RenderAnimeFilter(
    filter: AnimeFilter<*>,
    pathKey: String,
    @Suppress("UNUSED_PARAMETER") version: Int,
    expandedGroups: MutableMap<String, Boolean>,
    onChanged: () -> Unit,
) {
    when (filter) {
        is AnimeFilter.Header -> {
            Text(
                text = filter.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
        }

        is AnimeFilter.Separator -> {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        is AnimeFilter.CheckBox -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        filter.state = !filter.state
                        onChanged()
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = filter.state,
                    onCheckedChange = {
                        filter.state = it
                        onChanged()
                    },
                )
                Text(text = filter.name, style = MaterialTheme.typography.bodyMedium)
            }
        }

        is AnimeFilter.TriState -> {
            val toggleState = when (filter.state) {
                AnimeFilter.TriState.STATE_INCLUDE -> ToggleableState.On
                AnimeFilter.TriState.STATE_EXCLUDE -> ToggleableState.Indeterminate
                else -> ToggleableState.Off
            }
            val nextState = {
                filter.state = when (filter.state) {
                    AnimeFilter.TriState.STATE_IGNORE -> AnimeFilter.TriState.STATE_INCLUDE
                    AnimeFilter.TriState.STATE_INCLUDE -> AnimeFilter.TriState.STATE_EXCLUDE
                    else -> AnimeFilter.TriState.STATE_IGNORE
                }
                onChanged()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { nextState() }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TriStateCheckbox(state = toggleState, onClick = nextState)
                Text(text = filter.name, style = MaterialTheme.typography.bodyMedium)
            }
        }

        is AnimeFilter.Text -> {
            OutlinedTextField(
                value = filter.state,
                onValueChange = {
                    filter.state = it
                    onChanged()
                },
                label = { Text(filter.name) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is AnimeFilter.AutoComplete -> {
            var query by remember(pathKey) { mutableStateOf("") }
            val filteredValues = remember(query, filter.values, filter.state) {
                val q = query.trim().lowercase(Locale.ROOT)
                filter.values.filter { v -> q.isEmpty() || v.lowercase(Locale.ROOT).contains(q) }.take(30)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(filter.name) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filter.state.isNotEmpty()) {
                    Text(
                        text = filter.state.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                filteredValues.forEach { item ->
                    val checked = item in filter.state
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                filter.state = if (checked) filter.state - item else filter.state + item
                                onChanged()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                filter.state = if (isChecked) filter.state + item else filter.state - item
                                onChanged()
                            },
                        )
                        Text(text = item, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        is AnimeFilter.Select<*> -> {
            SelectFilterDropdown(
                label = filter.name,
                values = filter.values.map { it?.toString().orEmpty() },
                selectedIndex = filter.state.coerceIn(0, (filter.values.size - 1).coerceAtLeast(0)),
                onSelected = { idx ->
                    filter.state = idx
                    onChanged()
                },
            )
        }

        is AnimeFilter.Sort -> {
            SortFilterBlock(
                label = filter.name,
                values = filter.values.toList(),
                selectedIndex = filter.state?.index,
                ascending = filter.state?.ascending ?: true,
                onSelect = { idx ->
                    val current = filter.state
                    filter.state = if (current?.index == idx) {
                        AnimeFilter.Sort.Selection(idx, !current.ascending)
                    } else {
                        AnimeFilter.Sort.Selection(idx, false)
                    }
                    onChanged()
                },
            )
        }

        is AnimeFilter.Group<*> -> {
            val isExpanded = expandedGroups[pathKey] ?: false
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedGroups[pathKey] = !isExpanded },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = filter.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = if (isExpanded) MaterialSymbols.Rounded.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                        )
                    }
                }
                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        filter.state.forEachIndexed { childIndex, child ->
                            if (child is AnimeFilter<*>) {
                                RenderAnimeFilter(
                                    filter = child,
                                    pathKey = "${pathKey}_$childIndex",
                                    version = version,
                                    expandedGroups = expandedGroups,
                                    onChanged = onChanged,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderMangaFilter(
    filter: Filter<*>,
    pathKey: String,
    @Suppress("UNUSED_PARAMETER") version: Int,
    expandedGroups: MutableMap<String, Boolean>,
    onChanged: () -> Unit,
) {
    when (filter) {
        is Filter.Header -> {
            Text(
                text = filter.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
        }

        is Filter.Separator -> {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        is Filter.CheckBox -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        filter.state = !filter.state
                        onChanged()
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = filter.state,
                    onCheckedChange = {
                        filter.state = it
                        onChanged()
                    },
                )
                Text(text = filter.name, style = MaterialTheme.typography.bodyMedium)
            }
        }

        is Filter.TriState -> {
            val toggleState = when (filter.state) {
                Filter.TriState.STATE_INCLUDE -> ToggleableState.On
                Filter.TriState.STATE_EXCLUDE -> ToggleableState.Indeterminate
                else -> ToggleableState.Off
            }
            val nextState = {
                filter.state = when (filter.state) {
                    Filter.TriState.STATE_IGNORE -> Filter.TriState.STATE_INCLUDE
                    Filter.TriState.STATE_INCLUDE -> Filter.TriState.STATE_EXCLUDE
                    else -> Filter.TriState.STATE_IGNORE
                }
                onChanged()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { nextState() }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TriStateCheckbox(state = toggleState, onClick = nextState)
                Text(text = filter.name, style = MaterialTheme.typography.bodyMedium)
            }
        }

        is Filter.Text -> {
            OutlinedTextField(
                value = filter.state,
                onValueChange = {
                    filter.state = it
                    onChanged()
                },
                label = { Text(filter.name) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Filter.Select<*> -> {
            SelectFilterDropdown(
                label = filter.name,
                values = filter.values.map { it?.toString().orEmpty() },
                selectedIndex = filter.state.coerceIn(0, (filter.values.size - 1).coerceAtLeast(0)),
                onSelected = { idx ->
                    filter.state = idx
                    onChanged()
                },
            )
        }

        is Filter.Sort -> {
            SortFilterBlock(
                label = filter.name,
                values = filter.values.toList(),
                selectedIndex = filter.state?.index,
                ascending = filter.state?.ascending ?: true,
                onSelect = { idx ->
                    val current = filter.state
                    filter.state = if (current?.index == idx) {
                        Filter.Sort.Selection(idx, !current.ascending)
                    } else {
                        Filter.Sort.Selection(idx, false)
                    }
                    onChanged()
                },
            )
        }

        is Filter.Group<*> -> {
            val isExpanded = expandedGroups[pathKey] ?: false
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedGroups[pathKey] = !isExpanded },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = filter.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = if (isExpanded) MaterialSymbols.Rounded.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                        )
                    }
                }
                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        filter.state.forEachIndexed { childIndex, child ->
                            if (child is Filter<*>) {
                                RenderMangaFilter(
                                    filter = child,
                                    pathKey = "${pathKey}_$childIndex",
                                    version = version,
                                    expandedGroups = expandedGroups,
                                    onChanged = onChanged,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectFilterDropdown(
    label: String,
    values: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedText = values.getOrNull(selectedIndex).orEmpty()

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$label: $selectedText",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Default.ExpandMore, contentDescription = null)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            values.forEachIndexed { idx, text ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelected(idx)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SortFilterBlock(
    label: String,
    values: List<String>,
    selectedIndex: Int?,
    ascending: Boolean,
    onSelect: (Int) -> Unit,
) {
    val ascLabel = stringRes("action_asc", "Ascending")
    val descLabel = stringRes("action_desc", "Descending")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        values.forEachIndexed { idx, value ->
            val isSelected = selectedIndex == idx
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier.fillMaxWidth().clickable { onSelect(idx) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = if (ascending) {
                                Icons.Default.ArrowUpward
                            } else {
                                Icons.Default.ArrowDownward
                            },
                            contentDescription = if (ascending) ascLabel else descLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun snapshotAnimeFilters(filters: List<AnimeFilter<*>>): Map<String, Any?> {
    val out = mutableMapOf<String, Any?>()
    fun walk(list: List<AnimeFilter<*>>, prefix: String) {
        list.forEachIndexed { idx, f ->
            val key = "${prefix}_$idx"
            when (f) {
                is AnimeFilter.CheckBox -> out[key] = f.state

                is AnimeFilter.TriState -> out[key] = f.state

                is AnimeFilter.Text -> out[key] = f.state

                is AnimeFilter.AutoComplete -> out[key] = f.state.toList()

                is AnimeFilter.Select<*> -> out[key] = f.state

                is AnimeFilter.Sort -> out[key] = f.state?.copy()

                is AnimeFilter.Group<*> -> {
                    val children = f.state.filterIsInstance<AnimeFilter<*>>()
                    walk(children, key)
                }

                else -> Unit
            }
        }
    }
    walk(filters, "a")
    return out
}

private fun restoreAnimeFilters(filters: List<AnimeFilter<*>>, snapshot: Map<String, Any?>) {
    fun walk(list: List<AnimeFilter<*>>, prefix: String) {
        list.forEachIndexed { idx, f ->
            val key = "${prefix}_$idx"
            when (f) {
                is AnimeFilter.CheckBox -> (snapshot[key] as? Boolean)?.let { f.state = it }

                is AnimeFilter.TriState -> (snapshot[key] as? Int)?.let { f.state = it }

                is AnimeFilter.Text -> (snapshot[key] as? String)?.let { f.state = it }

                is AnimeFilter.AutoComplete -> {
                    @Suppress("UNCHECKED_CAST")
                    (snapshot[key] as? List<String>)?.let { f.state = it }
                }

                is AnimeFilter.Select<*> -> (snapshot[key] as? Int)?.let { f.state = it }

                is AnimeFilter.Sort -> {
                    f.state = (snapshot[key] as? AnimeFilter.Sort.Selection)?.copy()
                }

                is AnimeFilter.Group<*> -> {
                    val children = f.state.filterIsInstance<AnimeFilter<*>>()
                    walk(children, key)
                }

                else -> Unit
            }
        }
    }
    walk(filters, "a")
}

private fun snapshotMangaFilters(filters: List<Filter<*>>): Map<String, Any?> {
    val out = mutableMapOf<String, Any?>()
    fun walk(list: List<Filter<*>>, prefix: String) {
        list.forEachIndexed { idx, f ->
            val key = "${prefix}_$idx"
            when (f) {
                is Filter.CheckBox -> out[key] = f.state

                is Filter.TriState -> out[key] = f.state

                is Filter.Text -> out[key] = f.state

                is Filter.Select<*> -> out[key] = f.state

                is Filter.Sort -> out[key] = f.state?.copy()

                is Filter.Group<*> -> {
                    val children = f.state.filterIsInstance<Filter<*>>()
                    walk(children, key)
                }

                else -> Unit
            }
        }
    }
    walk(filters, "m")
    return out
}

private fun restoreMangaFilters(filters: List<Filter<*>>, snapshot: Map<String, Any?>) {
    fun walk(list: List<Filter<*>>, prefix: String) {
        list.forEachIndexed { idx, f ->
            val key = "${prefix}_$idx"
            when (f) {
                is Filter.CheckBox -> (snapshot[key] as? Boolean)?.let { f.state = it }

                is Filter.TriState -> (snapshot[key] as? Int)?.let { f.state = it }

                is Filter.Text -> (snapshot[key] as? String)?.let { f.state = it }

                is Filter.Select<*> -> (snapshot[key] as? Int)?.let { f.state = it }

                is Filter.Sort -> {
                    f.state = (snapshot[key] as? Filter.Sort.Selection)?.copy()
                }

                is Filter.Group<*> -> {
                    val children = f.state.filterIsInstance<Filter<*>>()
                    walk(children, key)
                }

                else -> Unit
            }
        }
    }
    walk(filters, "m")
}

@Composable
fun SourcePreferencesDialog(
    sourceName: String,
    animeSource: AnimeSource?,
    mangaSource: Source?,
    prefsContext: Context,
    appState: DesktopAppState? = null,
    onDismiss: () -> Unit,
) {
    val sourceId = animeSource?.id ?: mangaSource?.id ?: 0L
    val prefs = remember(sourceId, prefsContext) {
        prefsContext.getSharedPreferences("source_$sourceId", Context.MODE_PRIVATE)
    }
    val screen = remember(sourceId, animeSource, mangaSource, prefsContext) {
        PreferenceScreen(prefsContext).apply {
            sharedPreferences = prefs
            runCatching {
                when {
                    animeSource is ConfigurableAnimeSource -> animeSource.setupPreferenceScreen(this)
                    mangaSource is ConfigurableSource -> mangaSource.setupPreferenceScreen(this)
                }
            }.onFailure { err ->
                System.err.println("Error setting up preferences for $sourceName: ${err.message}")
            }
        }
    }

    var version by remember { mutableIntStateOf(0) }
    var activeListPref by remember { mutableStateOf<ListPreference?>(null) }
    var activeMultiPref by remember { mutableStateOf<MultiSelectListPreference?>(null) }
    var activeEditPref by remember { mutableStateOf<EditTextPreference?>(null) }
    var showCacheDurationDialog by remember { mutableStateOf(false) }
    var cacheRefreshTick by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val settingsState = appState?.settingsStore?.settings?.collectAsState()
    val hosterCacheDurationHours = settingsState?.value?.hosterCacheDurationHours ?: 24
    val showAnimeCacheSection = animeSource != null && appState != null
    val linkCacheSizeBytes = remember(sourceId, cacheRefreshTick, appState) {
        appState?.extensionManager?.hosterCache?.sizeBytes(sourceId) ?: 0L
    }
    val sourceDownloadSizeBytes = remember(sourceId, cacheRefreshTick, appState) {
        if (appState != null && animeSource != null) {
            computeAnimeSourceDownloadSize(appState, sourceId)
        } else {
            0L
        }
    }

    val noneSelectedLabel = stringRes("none", "None")
    val cacheDurationOptions = listOf(
        0 to stringRes("off", "Off"),
        1 to "1h",
        6 to "6h",
        12 to "12h",
        24 to "24h",
        72 to "3d",
        168 to "7d",
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                    Text(
                        text = sourceName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringRes("source_settings", "Source settings"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    )
                }
                HorizontalDivider()

                @Suppress("UNUSED_VARIABLE")
                val v = version
                val visiblePrefs = flattenVisiblePreferences(screen)

                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(vertical = 8.dp),
                    ) {
                        if (visiblePrefs.isEmpty() && !showAnimeCacheSection) {
                            Text(
                                text = stringRes("empty_screen", "Nothing here"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            )
                        } else {
                            visiblePrefs.forEach { pref ->
                                when (pref) {
                                    is PreferenceGroup -> {
                                        PreferenceGroupHeader(
                                            title = pref.title?.toString().orEmpty(),
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                    }

                                    is SwitchPreferenceCompat -> {
                                        val checked = readBoolPref(prefs, pref, pref.isChecked)
                                        val resolvedSummary = when {
                                            checked && !pref.summaryOn.isNullOrEmpty() -> pref.summaryOn.toString()
                                            !checked && !pref.summaryOff.isNullOrEmpty() -> pref.summaryOff.toString()
                                            else -> pref.summary?.toString()
                                        }
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = resolvedSummary,
                                            enabled = pref.isEnabled,
                                            onClick = {
                                                val next = !checked
                                                val allow = pref.onPreferenceChangeListener
                                                    ?.onPreferenceChange(pref, next) ?: true
                                                if (allow) {
                                                    pref.isChecked = next
                                                    if (pref.key.isNotEmpty()) {
                                                        prefs.edit().putBoolean(pref.key, next).apply()
                                                    }
                                                    version++
                                                }
                                            },
                                            trailing = {
                                                Switch(
                                                    checked = checked,
                                                    enabled = pref.isEnabled,
                                                    onCheckedChange = { next ->
                                                        val allow = pref.onPreferenceChangeListener
                                                            ?.onPreferenceChange(pref, next) ?: true
                                                        if (allow) {
                                                            pref.isChecked = next
                                                            if (pref.key.isNotEmpty()) {
                                                                prefs.edit().putBoolean(pref.key, next).apply()
                                                            }
                                                            version++
                                                        }
                                                    },
                                                )
                                            },
                                        )
                                    }

                                    is CheckBoxPreference -> {
                                        val checked = readBoolPref(prefs, pref, pref.isChecked)
                                        val resolvedSummary = when {
                                            checked && !pref.summaryOn.isNullOrEmpty() -> pref.summaryOn.toString()
                                            !checked && !pref.summaryOff.isNullOrEmpty() -> pref.summaryOff.toString()
                                            else -> pref.summary?.toString()
                                        }
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = resolvedSummary,
                                            enabled = pref.isEnabled,
                                            onClick = {
                                                val next = !checked
                                                val allow = pref.onPreferenceChangeListener
                                                    ?.onPreferenceChange(pref, next) ?: true
                                                if (allow) {
                                                    pref.isChecked = next
                                                    if (pref.key.isNotEmpty()) {
                                                        prefs.edit().putBoolean(pref.key, next).apply()
                                                    }
                                                    version++
                                                }
                                            },
                                            trailing = {
                                                Checkbox(
                                                    checked = checked,
                                                    enabled = pref.isEnabled,
                                                    onCheckedChange = { next ->
                                                        val allow = pref.onPreferenceChangeListener
                                                            ?.onPreferenceChange(pref, next) ?: true
                                                        if (allow) {
                                                            pref.isChecked = next
                                                            if (pref.key.isNotEmpty()) {
                                                                prefs.edit().putBoolean(pref.key, next).apply()
                                                            }
                                                            version++
                                                        }
                                                    },
                                                )
                                            },
                                        )
                                    }

                                    is ListPreference -> {
                                        val currentVal = readStringPref(prefs, pref, pref.value)
                                        val idx = pref.entryValues.indexOfFirst { it.toString() == currentVal }
                                        val currentLabel = if (idx >= 0 && idx < pref.entries.size) {
                                            pref.entries[idx].toString()
                                        } else {
                                            currentVal.orEmpty()
                                        }
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = formatPrefSummary(
                                                rawSummary = pref.summary?.toString(),
                                                valueLabel = currentLabel.ifBlank { noneSelectedLabel },
                                            ),
                                            enabled = pref.isEnabled,
                                            onClick = { activeListPref = pref },
                                        )
                                    }

                                    is MultiSelectListPreference -> {
                                        val currentValues = readStringSetPref(prefs, pref, pref.values)
                                        val labels = pref.entryValues.mapIndexedNotNull { idx, v ->
                                            if (v.toString() in currentValues) {
                                                pref.entries.getOrNull(idx)?.toString() ?: v.toString()
                                            } else {
                                                null
                                            }
                                        }
                                        val joined = labels.joinToString(", ").ifBlank { noneSelectedLabel }
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = formatPrefSummary(
                                                rawSummary = pref.summary?.toString(),
                                                valueLabel = joined,
                                            ),
                                            enabled = pref.isEnabled,
                                            onClick = { activeMultiPref = pref },
                                        )
                                    }

                                    is EditTextPreference -> {
                                        val currentText = readStringPref(prefs, pref, pref.text).orEmpty()
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = formatPrefSummary(
                                                rawSummary = pref.summary?.toString(),
                                                valueLabel = currentText,
                                            ),
                                            enabled = pref.isEnabled,
                                            onClick = { activeEditPref = pref },
                                        )
                                    }

                                    else -> {
                                        PreferenceRow(
                                            title = pref.title?.toString().orEmpty(),
                                            summary = pref.summary?.toString(),
                                            enabled = pref.isEnabled,
                                            onClick = {
                                                pref.onPreferenceClickListener?.onPreferenceClick(pref)
                                                version++
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (showAnimeCacheSection && appState != null) {
                            if (visiblePrefs.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            }
                            PreferenceGroupHeader(
                                title = stringRes("pref_category_cache", "Cache"),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            val durationLabel = cacheDurationOptions
                                .firstOrNull { it.first == hosterCacheDurationHours }
                                ?.second ?: "${hosterCacheDurationHours}h"
                            PreferenceRow(
                                title = stringRes("pref_hoster_cache_duration", "Hoster link cache duration"),
                                summary = durationLabel,
                                enabled = true,
                                onClick = { showCacheDurationDialog = true },
                            )
                            PreferenceRow(
                                title = stringRes("pref_hoster_cache_clear", "Clear link cache"),
                                summary = formatCacheBytes(linkCacheSizeBytes),
                                enabled = true,
                                onClick = {
                                    appState.extensionManager.hosterCache.clearSource(sourceId)
                                    cacheRefreshTick++
                                    appState.showMessage(
                                        "${LocaleManager.trOrDefault("pref_hoster_cache_cleared", "Link cache cleared")} ($sourceName)",
                                    )
                                },
                            )
                            PreferenceRow(
                                title = stringRes("pref_video_cache_clear", "Clear video cache"),
                                summary = formatCacheBytes(sourceDownloadSizeBytes),
                                enabled = true,
                                onClick = {
                                    appState.extensionManager.hosterCache.clearSource(sourceId)
                                    clearAnimeSourceDownloadCache(appState, sourceId)
                                    cacheRefreshTick++
                                    appState.showMessage(
                                        "${LocaleManager.trOrDefault("desktop_video_cache_cleared", "Video cache cleared")} ($sourceName)",
                                    )
                                },
                            )
                        }
                    }
                    DesktopVerticalScrollbar(scrollState)
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
                }
            }
        }
    }

    activeListPref?.let { pref ->
        val currentVal = readStringPref(prefs, pref, pref.value)
        val listDialogScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { activeListPref = null },
            title = {
                Text(
                    text = pref.dialogTitle?.toString() ?: pref.title?.toString().orEmpty(),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().verticalScroll(listDialogScroll).padding(end = 10.dp)) {
                        pref.entries.forEachIndexed { idx, label ->
                            val entryVal = pref.entryValues.getOrNull(idx)?.toString() ?: label.toString()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val allow = pref.onPreferenceChangeListener
                                            ?.onPreferenceChange(pref, entryVal) ?: true
                                        if (allow) {
                                            pref.value = entryVal
                                            if (pref.key.isNotEmpty()) {
                                                prefs.edit().putString(pref.key, entryVal).apply()
                                            }
                                            version++
                                        }
                                        activeListPref = null
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = entryVal == currentVal, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(label.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listDialogScroll)
                }
            },
            confirmButton = {
                TextButton(onClick = { activeListPref = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }

    activeMultiPref?.let { pref ->
        var draft by remember(pref) {
            mutableStateOf(readStringSetPref(prefs, pref, pref.values))
        }
        val multiDialogScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { activeMultiPref = null },
            title = {
                Text(
                    text = pref.dialogTitle?.toString() ?: pref.title?.toString().orEmpty(),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().verticalScroll(multiDialogScroll).padding(end = 10.dp)) {
                        pref.entries.forEachIndexed { idx, label ->
                            val entryVal = pref.entryValues.getOrNull(idx)?.toString() ?: label.toString()
                            val checked = entryVal in draft
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draft = if (checked) draft - entryVal else draft + entryVal
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        draft = if (isChecked) draft + entryVal else draft - entryVal
                                    },
                                )
                                Text(label.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    DesktopVerticalScrollbar(multiDialogScroll)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeMultiPref = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val allow = pref.onPreferenceChangeListener
                            ?.onPreferenceChange(pref, draft) ?: true
                        if (allow) {
                            pref.values = draft
                            if (pref.key.isNotEmpty()) {
                                prefs.edit().putStringSet(pref.key, draft).apply()
                            }
                            version++
                        }
                        activeMultiPref = null
                    },
                ) {
                    Text(stringRes("action_save", "Save"), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    activeEditPref?.let { pref ->
        var draft by remember(pref) {
            mutableStateOf(readStringPref(prefs, pref, pref.text).orEmpty())
        }
        AlertDialog(
            onDismissRequest = { activeEditPref = null },
            title = {
                Text(
                    text = pref.dialogTitle?.toString() ?: pref.title?.toString().orEmpty(),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val msg = pref.dialogMessage?.toString()
                    if (!msg.isNullOrBlank()) {
                        Text(msg, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { activeEditPref = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val allow = pref.onPreferenceChangeListener
                            ?.onPreferenceChange(pref, draft) ?: true
                        if (allow) {
                            pref.text = draft
                            if (pref.key.isNotEmpty()) {
                                prefs.edit().putString(pref.key, draft).apply()
                            }
                            version++
                        }
                        activeEditPref = null
                    },
                ) {
                    Text(stringRes("action_save", "Save"), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showCacheDurationDialog && appState != null) {
        AlertDialog(
            onDismissRequest = { showCacheDurationDialog = false },
            title = {
                Text(
                    text = stringRes("pref_hoster_cache_duration", "Hoster link cache duration"),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    cacheDurationOptions.forEach { (hours, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    appState.settingsStore.update { it.copy(hosterCacheDurationHours = hours) }
                                    showCacheDurationDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = hosterCacheDurationHours == hours, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCacheDurationDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }
}

private fun formatCacheBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun computeAnimeSourceDownloadSize(appState: DesktopAppState, sourceId: Long): Long =
    appState.downloadManager.getDownloadedTitles()
        .filter { it.entry.mediaType == MediaType.ANIME && it.entry.sourceId == sourceId }
        .sumOf { it.totalSizeBytes }

private fun clearAnimeSourceDownloadCache(appState: DesktopAppState, sourceId: Long) {
    appState.downloadManager.getDownloadedTitles()
        .filter { it.entry.mediaType == MediaType.ANIME && it.entry.sourceId == sourceId }
        .forEach { appState.downloadManager.deleteAllDownloadsForEntry(it.entry) }
}

@Composable
private fun PreferenceRow(
    title: String,
    summary: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                },
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (enabled) SECONDARY_ALPHA else DISABLED_ALPHA,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

private fun flattenVisiblePreferences(group: PreferenceGroup): List<Preference> = buildList {
    for (pref in group.preferences) {
        if (!pref.isVisible) continue
        add(pref)
        if (pref is PreferenceGroup) {
            addAll(flattenVisiblePreferences(pref))
        }
    }
}

private fun formatPrefSummary(rawSummary: String?, valueLabel: String): String {
    if (rawSummary.isNullOrBlank()) return valueLabel
    if (!rawSummary.contains('%')) return rawSummary
    return runCatching { String.format(rawSummary, valueLabel) }
        .getOrElse { rawSummary.replace("%s", valueLabel) }
}

private fun readBoolPref(prefs: SharedPreferences, pref: Preference, fallback: Boolean): Boolean {
    if (pref.key.isNotEmpty() && prefs.contains(pref.key)) {
        return prefs.getBoolean(pref.key, fallback)
    }
    return (pref.getDefaultValue() as? Boolean) ?: fallback
}

private fun readStringPref(prefs: SharedPreferences, pref: Preference, fallback: String?): String? {
    if (pref.key.isNotEmpty() && prefs.contains(pref.key)) {
        return prefs.getString(pref.key, fallback)
    }
    return (pref.getDefaultValue() as? String) ?: fallback
}

private fun readStringSetPref(prefs: SharedPreferences, pref: Preference, fallback: Set<String>): Set<String> {
    if (pref.key.isNotEmpty() && prefs.contains(pref.key)) {
        return prefs.getStringSet(pref.key, fallback).orEmpty()
    }
    @Suppress("UNCHECKED_CAST")
    return (pref.getDefaultValue() as? Set<String>) ?: fallback
}
