package eu.kanade.presentation.player.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import tachiyomi.i18n.aniyomi.AYMR

/**
 * Filters, sections and move handlers behind the priority list. It is rebuilt on every composition from the
 * current [list]; the user-driven pieces live in the [MutableState]s created by [rememberPriorityRowsState].
 */
@Stable
internal class PriorityRowsState(
    val list: PriorityList,
    val sourcesByServer: Map<String, List<String>>,
    val isVideoOptions: Boolean,
    val sourceNames: List<String>,
    val lazyState: LazyListState,
    val variants: ServerVariantOrders,
    private val scope: CoroutineScope,
    private val focus: FocusManager,
    private val onChange: (PriorityList) -> Unit,
    private val onDragMove: (String, String, Set<String>) -> Unit,
    private val searchState: MutableState<String>,
    private val searchOpenState: MutableState<Boolean>,
    private val categoryState: MutableState<HosterCategory?>,
    private val sourceFilterState: MutableState<String?>,
    private val showSourcesState: MutableState<Boolean>,
    private val groupBySourceState: MutableState<Boolean>,
    private val hideUnknownSourceState: MutableState<Boolean>,
    private val collapsedGroupsState: MutableState<ArrayList<String>>,
    private val manualCollapsedState: MutableState<Boolean>,
    private val detailNameState: MutableState<String?>,
    private val detailGroupState: MutableState<String?>,
    private val moveNameState: MutableState<String?>,
) {
    val search: String = searchState.value
    val searchOpen: Boolean = searchOpenState.value
    val showSources: Boolean = showSourcesState.value
    val groupBySource: Boolean = groupBySourceState.value
    val hideUnknownSource: Boolean = hideUnknownSourceState.value
    val collapsedGroups: List<String> = collapsedGroupsState.value
    val manualCollapsed: Boolean = manualCollapsedState.value
    val moveName: String? = moveNameState.value

    val canFilterSource = sourceNames.size > 1
    val selectedSource = sourceFilterState.value.takeIf { canFilterSource && it in sourceNames }
    val categories = if (isVideoOptions) {
        emptyList()
    } else {
        HosterCategory.entries.filter { type -> list.order.any(type::matches) }
    }
    val activeCategory = categoryState.value.takeIf { it in categories }
    val hasControls = list.order.isNotEmpty() && (searchOpen || categories.isNotEmpty() || canFilterSource)
    val query = search.trim()

    private fun hasSource(name: String) = !sourcesByServer[name.lowercase()].isNullOrEmpty()

    // Saved names whose source was never recorded (played before the app tracked it, link cache expired).
    val hasUnknownSource = sourceNames.isNotEmpty() && list.order.any { !hasSource(it) }

    private val matching = list.order.filter { name ->
        (!hideUnknownSource || hasSource(name)) &&
            matchesServerFilter(
                name,
                sourcesByServer[name.lowercase()].orEmpty(),
                selectedSource,
                activeCategory,
                query,
            )
    }
    val grouped = canFilterSource && groupBySource && selectedSource == null

    val automatic = prioritySection(true, matching.filter { it !in list.disabled }, grouped, sourcesByServer, query)
    val manual = prioritySection(false, matching.filter { it in list.disabled }, grouped, sourcesByServer, query)
    val sections = listOf(automatic, manual)
    val isEmpty = matching.isEmpty()

    val automaticLabel: StringResource =
        if (isVideoOptions) AYMR.strings.hoster_priority_preferred else AYMR.strings.hoster_priority_section_automatic
    val manualLabel: StringResource =
        if (isVideoOptions) AYMR.strings.hoster_priority_lower else AYMR.strings.hoster_priority_section_manual
    val helpText: StringResource =
        if (isVideoOptions) AYMR.strings.hoster_priority_options_help else AYMR.strings.hoster_priority_help

    val emptyMessage: StringResource =
        if (list.order.isEmpty()) AYMR.strings.hoster_priority_no_servers else AYMR.strings.hoster_priority_no_results

    /** The list with the servers of the active source or category moved first, or null when that changes nothing. */
    val groupPriority: PriorityList? =
        if (query.isEmpty() && (selectedSource != null || activeCategory != null)) {
            list.prioritize { name ->
                matchesServerFilter(
                    name,
                    sourcesByServer[name.lowercase()].orEmpty(),
                    selectedSource,
                    activeCategory,
                    "",
                )
            }.takeIf { it != list }
        } else {
            null
        }

    fun rank(name: String): Int = list.section(name !in list.disabled).indexOf(name) + 1

    val detail: ServerDetail? = detailNameState.value?.let { name ->
        val section = if (name in list.disabled) manual else automatic
        val group = section.groups.firstOrNull { it.key == detailGroupState.value && name in it.names }
            ?: section.groups.firstOrNull { name in it.names }
        group?.let { ServerDetail(name, section.automatic, it, rank(name), list.section(section.automatic).size) }
    }

    fun categoryOf(name: String): HosterCategory? = categories.lastOrNull { it.matches(name) }

    fun variantSource(group: ServerGroup): String? = selectedSource ?: group.source

    fun sourcesOf(name: String, group: ServerGroup): List<String> =
        variantSource(group)?.let(::listOf) ?: sourcesByServer[name.lowercase()].orEmpty()

    fun updateSearch(value: String) {
        searchState.value = value
        scrollToTop()
    }

    fun openSearch() {
        searchOpenState.value = true
    }

    fun closeSearch() {
        searchOpenState.value = false
        searchState.value = ""
        focus.clearFocus()
        scrollToTop()
    }

    fun submitSearch() = focus.clearFocus()

    fun openSources() {
        showSourcesState.value = true
    }

    fun closeSources() {
        showSourcesState.value = false
    }

    fun selectSource(source: String?) {
        sourceFilterState.value = source
        showSourcesState.value = false
        scrollToTop()
    }

    fun toggleGroupBySource() {
        groupBySourceState.value = !groupBySource
        scrollToTop()
    }

    fun toggleCategory(type: HosterCategory) {
        categoryState.value = type.takeUnless { it == activeCategory }
        scrollToTop()
    }

    fun toggleGroupCollapsed(collapseKey: String) {
        collapsedGroupsState.value = ArrayList(
            if (collapseKey in collapsedGroups) collapsedGroups - collapseKey else collapsedGroups + collapseKey,
        )
    }

    /** Index of the manual section header, the last block of the list; null while that section isn't shown. */
    fun manualHeaderIndex(): Int? {
        if (manual.count == 0) return null
        return lazyState.layoutInfo.totalItemsCount - manual.itemCount(manualCollapsed, collapsedGroups)
    }

    fun showManual() {
        manualCollapsedState.value = false
    }

    fun toggleHideUnknownSource() {
        hideUnknownSourceState.value = !hideUnknownSource
    }

    fun toggleManualCollapsed() {
        manualCollapsedState.value = !manualCollapsed
    }

    fun update(next: PriorityList) = onChange(next)

    fun toggle(name: String) = onChange(list.toggle(name))

    fun moveToPosition(name: String, position: Int) = onChange(list.moveToPosition(name, position))

    fun moveWithin(name: String, target: String, names: List<String>) = onChange(list.move(name, target, names))

    private val rowsByKey: Map<String, Pair<String, ServerGroup>> by lazy {
        sections.flatMap { section ->
            section.groups.flatMap { group ->
                group.names.map { name -> section.rowKey(group, name) to (name to group) }
            }
        }.toMap()
    }

    /** Drags only reorder rows of the same section and source group; a server under several sources moves in all. */
    fun onReorder(fromKey: String, toKey: String) {
        val (from, group) = rowsByKey[fromKey] ?: return
        val (to, targetGroup) = rowsByKey[toKey] ?: return
        if (group === targetGroup) onDragMove(from, to, group.names.toSet())
    }

    fun openDetail(name: String, group: ServerGroup) {
        detailNameState.value = name
        detailGroupState.value = group.key
        focus.clearFocus()
    }

    fun dismissDetail() {
        detailNameState.value = null
        detailGroupState.value = null
    }

    fun requestMove(name: String) {
        moveNameState.value = name
    }

    fun dismissMove() {
        moveNameState.value = null
    }

    fun confirmMove(name: String, position: Int) {
        moveToPosition(name, position)
        dismissMove()
    }

    private fun scrollToTop() {
        if (lazyState.firstVisibleItemIndex != 0 || lazyState.firstVisibleItemScrollOffset != 0) {
            scope.launch { lazyState.scrollToItem(0) }
        }
    }
}

@Composable
internal fun rememberPriorityRowsState(
    list: PriorityList,
    sourcesByServer: Map<String, List<String>>,
    isVideoOptions: Boolean,
    variants: ServerVariantOrders,
    onChange: (PriorityList) -> Unit,
    onDragMove: (String, String, Set<String>) -> Unit,
): PriorityRowsState {
    val search = rememberSaveable { mutableStateOf("") }
    val searchOpen = rememberSaveable { mutableStateOf(false) }
    val category = rememberSaveable { mutableStateOf<HosterCategory?>(null) }
    val sourceFilter = rememberSaveable { mutableStateOf<String?>(null) }
    val showSources = remember { mutableStateOf(false) }
    val groupBySource = rememberSaveable { mutableStateOf(true) }
    val hideUnknownSource = rememberSaveable { mutableStateOf(false) }
    val collapsedGroups = rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val manualCollapsed = rememberSaveable { mutableStateOf(false) }
    val detailName = rememberSaveable { mutableStateOf<String?>(null) }
    val detailGroup = rememberSaveable { mutableStateOf<String?>(null) }
    val moveName = rememberSaveable { mutableStateOf<String?>(null) }
    val sourceNames = remember(list.order, sourcesByServer) {
        list.order.flatMap { sourcesByServer[it.lowercase()].orEmpty() }.distinct().sorted()
    }
    return PriorityRowsState(
        list = list,
        sourcesByServer = sourcesByServer,
        isVideoOptions = isVideoOptions,
        sourceNames = sourceNames,
        lazyState = rememberLazyListState(),
        variants = variants,
        scope = rememberCoroutineScope(),
        focus = LocalFocusManager.current,
        onChange = onChange,
        onDragMove = onDragMove,
        searchState = search,
        searchOpenState = searchOpen,
        categoryState = category,
        sourceFilterState = sourceFilter,
        showSourcesState = showSources,
        groupBySourceState = groupBySource,
        hideUnknownSourceState = hideUnknownSource,
        collapsedGroupsState = collapsedGroups,
        manualCollapsedState = manualCollapsed,
        detailNameState = detailName,
        detailGroupState = detailGroup,
        moveNameState = moveName,
    )
}
