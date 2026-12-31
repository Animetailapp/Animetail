package eu.kanade.tachiyomi.data.watchparty.connection.syncplay

import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import okio.ByteString.Companion.encodeUtf8
import java.math.BigDecimal

/** Where a room is in Syncplay, which is also what people write in its app for computers. */
data class SyncplayPlace(val address: SyncplayAddress, val roomName: String) {
    companion object {
        const val HOST = "syncplay.pl"

        /** The public servers, which are the same with a different number of people. */
        val PORTS = 8995..8999
        private const val ROOM_NAME_DIGITS = 20

        /** @param key only those with an invitation have it, so nobody else can find the room. */
        fun of(key: String): SyncplayPlace {
            val hash = "syncplay $key".encodeUtf8().sha256()
            val port = PORTS.first + (hash[hash.size - 1].toInt() and 0xFF) % PORTS.count()
            return SyncplayPlace(SyncplayAddress(HOST, port), "animetail-" + hash.hex().take(ROOM_NAME_DIGITS))
        }
    }
}

private const val SERIES_SEPARATOR = " · "
private const val MAX_TITLE_LENGTH = 100
private val NUMBERED = Regex("(.+) - ([0-9]+(?:\\.[0-9]+)?)")

/** The name of the file for the others, which this app reads back with [watchedContentOf]. */
internal fun WatchedContent.syncplayTitle(): String {
    val name = listOfNotNull(seriesTitle, title).joinToString(SERIES_SEPARATOR) { it.take(MAX_TITLE_LENGTH) }
    if (episodeNumber < 0) return "$name - $episodeName"
    return "$name - ${BigDecimal.valueOf(episodeNumber).stripTrailingZeros().toPlainString()}"
}

internal fun watchedContentOf(syncplayTitle: String, durationMillis: Long?): WatchedContent {
    val (name, number) = NUMBERED.matchEntire(syncplayTitle)?.destructured
        ?: return WatchedContent(syncplayTitle, -1.0, "", sourceName = "", durationMillis = durationMillis)
    return WatchedContent(
        title = name.substringAfter(SERIES_SEPARATOR),
        episodeNumber = number.toDouble(),
        episodeName = number,
        sourceName = "",
        durationMillis = durationMillis,
        seriesTitle = name.substringBefore(SERIES_SEPARATOR, "").ifEmpty { null },
    )
}
