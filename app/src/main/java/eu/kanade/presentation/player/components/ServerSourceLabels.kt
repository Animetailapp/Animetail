package eu.kanade.presentation.player.components

internal data class SourceIdentity(val id: Long, val name: String, val lang: String)

/**
 * One label per source id. A name shared by several sources (the same extension in more than one
 * language) gets its language, and the id if even that repeats, so each source stays selectable and
 * its servers don't merge with another's.
 */
internal fun sourceLabels(sources: Collection<SourceIdentity>): Map<Long, String> {
    val byName = sources.groupBy { it.name.lowercase() }
    return sources.associate { source ->
        val sameName = byName.getValue(source.name.lowercase())
        val label = when {
            sameName.size == 1 -> source.name

            sameName.count { it.lang == source.lang } == 1 && source.lang.isNotEmpty() ->
                "${source.name} (${source.lang.uppercase()})"

            else -> "${source.name} (${source.id})"
        }
        source.id to label
    }
}
