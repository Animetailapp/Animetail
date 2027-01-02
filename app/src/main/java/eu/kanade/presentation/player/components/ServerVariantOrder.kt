package eu.kanade.presentation.player.components

import eu.kanade.tachiyomi.ui.player.loader.ServerVariantPriority

/**
 * The variants of one server as the user can order them.
 *
 * @property key preference key of the saved order, null when the variants come from several sources.
 * @property usingSaved true when only the saved order is known because the current variants haven't loaded.
 */
internal class ServerVariantOrder(
    val key: String?,
    val ordered: List<String>,
    val usingSaved: Boolean,
    val hasSaved: Boolean,
) {
    val reorderable: Boolean get() = key != null && ordered.size > 1
}

internal class ServerVariantOrders(
    private val variantsByServer: Map<String, List<ServerVariant>>,
    private val savedOrder: (String) -> List<String>,
    private val onChange: (String, List<String>) -> Unit,
) {
    fun of(name: String, source: String?): ServerVariantOrder {
        val variants = variantsByServer[name.lowercase()].orEmpty()
        val sourceId = variants.filter { source == null || it.source == source }
            .map { it.sourceId }
            .distinct()
            .singleOrNull()
        val key = sourceId?.let { ServerVariantPriority.key(it, name) }
        val labels = serverVariantLabels(name, variants, source)
        val saved = key?.let(savedOrder).orEmpty()
        return ServerVariantOrder(
            key = key,
            ordered = ServerVariantPriority.visibleOrder(labels, saved),
            usingSaved = labels.isEmpty() && saved.isNotEmpty(),
            hasSaved = saved.isNotEmpty(),
        )
    }

    fun move(order: ServerVariantOrder, from: Int, to: Int) {
        val key = order.key ?: return
        val moved = order.ordered.toMutableList()
        moved.add(to, moved.removeAt(from))
        onChange(key, moved)
    }

    fun reset(order: ServerVariantOrder) {
        order.key?.let { onChange(it, emptyList()) }
    }
}
