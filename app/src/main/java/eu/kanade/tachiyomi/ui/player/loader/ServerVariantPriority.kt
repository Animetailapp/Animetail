package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences

internal object ServerVariantPriority {
    fun key(sourceId: Long, server: String): String = "$sourceId|${server.lowercase()}"

    private const val BITRATE_VALUE = """(?:(?:bitrate|bandwidth)\s*[:=]?\s*)?""" +
        """\d+(?:[.,]\d+)?[ \t]*[kmg]?(?:bps|bit/s)\b"""
    private val Bitrate = Regex(
        """(?:\s*[-–~·]\s*)?(?:\(\s*$BITRATE_VALUE\s*\)|\[\s*$BITRATE_VALUE\s*]|$BITRATE_VALUE)""",
        RegexOption.IGNORE_CASE,
    )

    fun label(title: String): String = Bitrate.replace(title, "").trim()

    fun visibleOrder(labels: List<String>, preferred: List<String>): List<String> =
        if (labels.isEmpty()) preferred else labels.sortedBy { rank(it, preferred) }

    fun merge(saved: List<String>, order: List<String>): List<String> =
        order + saved.filterNot { label -> order.any { it.equals(label, ignoreCase = true) } }

    fun sort(videos: List<Video>, preferred: List<String>): List<Video> {
        if (preferred.isEmpty() || videos.none { rank(label(it.videoTitle), preferred) < preferred.size }) return videos
        return videos.sortedBy { rank(label(it.videoTitle), preferred) }
            .map { if (it.preferred) it.copy(preferred = false) else it }
    }

    private fun rank(label: String, order: List<String>): Int =
        order.indexOfFirst { it.equals(label, ignoreCase = true) }.takeIf { it >= 0 } ?: order.size
}

/** Stores the variant orders chosen in the priority editor; an empty order drops the saved one. */
internal fun PlayerPreferences.saveServerVariantOrders(orders: Map<String, List<String>>) {
    orders.forEach { (key, order) ->
        val preference = serverVariantOrder(key)
        if (order.isEmpty()) {
            preference.delete()
        } else {
            preference.set(ServerVariantPriority.merge(preference.get(), order))
        }
    }
}
