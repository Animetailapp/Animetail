package eu.kanade.presentation.player.components

/** Servers listed together under one source, or all of a section's servers when they aren't grouped. */
internal data class ServerGroup(val source: String?, val names: List<String>) {
    val key: String = if (source == null) "unknown" else "source:$source"

    fun before(name: String): String? = names.getOrNull(names.indexOf(name) - 1)

    fun after(name: String): String? = names.getOrNull(names.indexOf(name) + 1)
}

internal data class PrioritySection(val automatic: Boolean, val groups: List<ServerGroup>, val grouped: Boolean) {
    val count: Int = groups.flatMap { it.names }.distinct().size
    val tag: String = if (automatic) "auto" else "manual"

    fun collapseKey(group: ServerGroup): String = "$tag:${group.key}"

    fun rowKey(group: ServerGroup, name: String): String =
        if (grouped) "row:$tag:${group.key.length}:${group.key}$name" else "$tag:$name"

    /** Lazy list items this section emits: its header, then each source heading and the rows it shows. */
    fun itemCount(collapsed: Boolean, collapsedGroups: Collection<String>): Int {
        if (collapsed) return 1
        return 1 + groups.sumOf { group ->
            if (!grouped) return@sumOf group.names.size
            1 + if (collapseKey(group) in collapsedGroups) 0 else group.names.size
        }
    }
}

internal fun prioritySection(
    automatic: Boolean,
    names: List<String>,
    grouped: Boolean,
    sourcesByServer: Map<String, List<String>>,
    query: String,
): PrioritySection {
    val groups = if (grouped) {
        groupServersBySource(names, sourcesByServer, query).map { (source, group) -> ServerGroup(source, group) }
    } else {
        listOf(ServerGroup(null, names))
    }
    return PrioritySection(automatic, groups, grouped)
}

/** A server opened in the detail sheet, with its place inside the section it currently sits in. */
internal data class ServerDetail(
    val name: String,
    val automatic: Boolean,
    val group: ServerGroup,
    val rank: Int,
    val sectionSize: Int,
)
