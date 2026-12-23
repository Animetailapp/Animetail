package eu.kanade.presentation.player.components

import androidx.compose.runtime.saveable.listSaver
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.player.loader.ServerVariantPriority
import tachiyomi.i18n.aniyomi.AYMR

internal data class PriorityList(val order: List<String>, val disabled: Set<String>) {
    val active: List<String> get() = order.filterNot(disabled::contains)
    val inactive: List<String> get() = order.filter(disabled::contains)

    fun section(automatic: Boolean): List<String> = if (automatic) active else inactive

    fun moveToPosition(name: String, position: Int): PriorityList {
        val group = order.filter { (it in disabled) == (name in disabled) }
        return group.getOrNull(position - 1)?.let { move(name, it, group) } ?: this
    }

    fun toggle(name: String): PriorityList =
        copy(disabled = if (name in disabled) disabled - name else disabled + name)

    fun move(from: String, to: String, visible: List<String>): PriorityList {
        if (from !in visible || to !in visible || from == to) return this
        val reordered = visible.toMutableList().apply { add(visible.indexOf(to), removeAt(visible.indexOf(from))) }
        val next = reordered.iterator()
        val visibleNames = visible.toSet()
        return copy(order = order.map { if (it in visibleNames) next.next() else it })
    }

    fun prioritize(category: HosterCategory): PriorityList = prioritize(category::matches)

    fun prioritize(matches: (String) -> Boolean): PriorityList {
        val (first, rest) = active.partition(matches)
        val reordered = (first + rest).iterator()
        return copy(order = order.map { if (it in disabled) it else reordered.next() })
    }

    companion object {
        val Saver = listSaver<PriorityList, ArrayList<String>>(
            save = { listOf(ArrayList(it.order), ArrayList(it.disabled)) },
            restore = { PriorityList(it[0], it[1].toSet()) },
        )

        fun from(order: List<String>, disabled: Set<String>): PriorityList {
            val names = order.distinctBy { it.lowercase() }
            val disabledKeys = disabled.map { it.lowercase() }.toSet()
            return PriorityList(names, names.filter { it.lowercase() in disabledKeys }.toSet())
        }
    }
}

internal enum class HosterCategory(val label: StringResource, private val pattern: Regex) {
    Subtitled(AYMR.strings.hoster_priority_subtitled, languageTag("subs?|subtitled|subtitulado")),
    Dubbed(AYMR.strings.hoster_priority_dubbed, languageTag("dub|dubs|dubbed|doblado")),
    Latin(AYMR.strings.hoster_priority_latin, languageTag("lat|latino")),
    Castilian(AYMR.strings.hoster_priority_castilian, languageTag("es|castellano")),
    Download(AYMR.strings.hoster_priority_download, Regex("""\b(download|descarga)\b""", RegexOption.IGNORE_CASE)),
    ;

    fun matches(name: String): Boolean = pattern.containsMatchIn(name)
}

// Sources put the language tag anywhere in the name ("SUB Voe", "[LAT] StreamWish", "Okru - Latino",
// "Streamtape (Sub)"). It has to be a whole word so "Español" doesn't count as "es".
private fun languageTag(tags: String) = Regex("""(?<![\p{L}\p{N}])($tags)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

internal fun matchesServerFilter(
    name: String,
    sources: List<String>,
    selectedSource: String?,
    category: HosterCategory?,
    query: String,
): Boolean = (selectedSource == null || selectedSource in sources) &&
    (category == null || category.matches(name)) &&
    (name.contains(query, ignoreCase = true) || sources.any { it.contains(query, ignoreCase = true) })

internal fun groupServersBySource(
    names: List<String>,
    sourcesByServer: Map<String, List<String>>,
    query: String,
): Map<String?, List<String>> = buildMap<String?, MutableList<String>> {
    names.forEach { name ->
        val sources = sourcesByServer[name.lowercase()].orEmpty()
        if (sources.isEmpty()) {
            getOrPut(null, ::mutableListOf).add(name)
        } else {
            sources.distinct().filter { name.contains(query, true) || it.contains(query, true) }.forEach { source ->
                getOrPut(source, ::mutableListOf).add(name)
            }
        }
    }
}.toList().sortedWith(compareBy({ it.first == null }, { it.first?.lowercase() })).toMap()

internal data class ServerVariant(val title: String?, val source: String?, val sourceId: Long? = null)

internal fun serverVariantLabels(name: String, variants: List<ServerVariant>, source: String?): List<String> =
    variants.asSequence()
        .filter { source == null || it.source == source }
        .mapNotNull { it.title?.let(ServerVariantPriority::label) }
        .filter { it.isNotEmpty() && !it.equals(name, ignoreCase = true) }
        .distinctBy(String::lowercase)
        .toList()
