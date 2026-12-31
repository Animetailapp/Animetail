package eu.kanade.tachiyomi.data.watchparty.open

import androidx.compose.runtime.getValue
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import java.math.BigDecimal

/**
 * What anyone can see of a room without being in it, signed by its host.
 *
 * @param title null while the host isn't watching anything, or keeps it private.
 * @param episode its number, or its name when it doesn't have one.
 * @param people zero once the room can't be found any more.
 * @param at when the host signed it, by its clock.
 * @param key the public one of the room, which its id comes from.
 * @param mark tells the friends of the host whose room it is. It isn't signed, as it's only valid with the id.
 */
@Serializable
data class RoomListing(
    val name: String,
    val host: String,
    val title: String? = null,
    val episode: String? = null,
    val people: Int = 1,
    val places: Int = 1,
    val needsPassword: Boolean = false,
    val at: Long = 0,
    val key: String = "",
    val signature: String = "",
    val mark: String? = null,
) {
    val roomId: String by lazy { RoomKeys.roomId(key.decodeBase64()?.toByteArray() ?: ByteArray(0)) }
    val isFull: Boolean get() = people >= places
    val isGone: Boolean get() = people == 0

    fun toText(): String = json.encodeToString(this)

    fun signedBy(keys: RoomKeys, nowMillis: Long): RoomListing {
        val dated = copy(at = nowMillis, key = keys.publicKey.toByteString().base64())
        return dated.copy(signature = keys.sign(dated.signedBytes()).toByteString().base64())
    }

    /** Whether the host of the room wrote it as it is, so nobody can change or add the room of somebody else. */
    fun isAuthentic(): Boolean {
        val publicKey = key.decodeBase64()?.toByteArray() ?: return false
        val signed = signature.decodeBase64()?.toByteArray() ?: return false
        return hasValidTexts() && people >= 0 && places >= 0 && RoomKeys.isSignedBy(publicKey, signedBytes(), signed)
    }

    internal fun hasValidTexts(): Boolean {
        val limits = listOf(name to MAX_NAME, host to MAX_NAME, title to MAX_TITLE, episode to MAX_EPISODE)
        return name.isNotBlank() && limits.all { (text, limit) ->
            text == null || (text.length <= limit && text.none(Char::isISOControl))
        }
    }

    private fun signedBytes() = buildJsonArray {
        add(name)
        add(host)
        add(title)
        add(episode)
        add(people)
        add(places)
        add(needsPassword)
        add(at)
        add(key)
    }.toString().toByteArray()

    companion object {
        // What the server keeps of each one, so a longer text would lose its signature there.
        private const val MAX_NAME = 40
        private const val MAX_TITLE = 120
        private const val MAX_EPISODE = 80
        private val json = Json { ignoreUnknownKeys = true }

        fun of(
            name: String,
            host: String,
            content: WatchedContent?,
            people: Int,
            places: Int,
            needsPassword: Boolean,
            planned: PlannedAnime? = null,
        ) =
            RoomListing(
                name = name.cut(MAX_NAME),
                host = host.cut(MAX_NAME),
                title = (content?.fullTitle() ?: planned?.fullTitle())?.cut(MAX_TITLE),
                episode = content?.episodeLabel()?.cut(MAX_EPISODE),
                people = people,
                places = places,
                needsPassword = needsPassword,
            )

        /** @return null when it isn't a listing its own host wrote. */
        fun parse(text: String): RoomListing? = decoding { json.decodeFromString<RoomListing>(text) }
            ?.takeIf(RoomListing::isAuthentic)

        /** What a server answers. Whatever isn't valid is left out. */
        fun parseAll(text: String): List<RoomListing> =
            decoding { json.parseToJsonElement(text).jsonObject["rooms"]?.jsonArray }.orEmpty()
                .mapNotNull { parse(it.toString()) }

        private fun <T> decoding(decode: () -> T): T? = try {
            decode()
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        private fun WatchedContent.episodeLabel() =
            if (episodeNumber < 0) {
                episodeName
            } else {
                BigDecimal.valueOf(episodeNumber).stripTrailingZeros().toPlainString()
            }

        private fun String.cut(length: Int): String {
            val cut = filterNot(Char::isISOControl).take(length)
            // Half of an emoji can't be sent.
            return if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut
        }
    }
}

/** To look for the cover of what the room watches. Nothing tells the source, so it may be asked to several. */
internal fun RoomListing.plannedAnime(): PlannedAnime? =
    title?.let { PlannedAnime(title = it, sourceName = "", seriesTitle = it.substringBefore(" · ")) }

/** What to show to everybody of the room of this device, null when it's nothing. */
internal fun WatchPartyState.InRoom.toListing(needsPassword: Boolean): RoomListing? =
    if (isListed != true || room.settings.isLocked) null else describe(needsPassword)

/** What to tell to the devices of the same network that ask, null when they aren't shown the room. */
internal fun WatchPartyState.InRoom.toGlimpse(mark: String): HostMessage.Glimpse? {
    if (isDiscoverable != true || room.settings.isLocked) return null
    val content = sharedContent()
    return HostMessage.Glimpse(
        listing = describe(needsPassword = false).copy(mark = mark),
        anime = content?.let { PlannedAnime(it.title, it.sourceName, it.sourceId, it.seriesTitle) } ?: room.planned,
        isPlaying = room.playback?.isPlaying?.and(following.isWatching).takeIf { content != null },
    )
}

/** The room keeps what it watched before while the host watches something private, and also once they leave the player. */
private fun WatchPartyState.InRoom.sharedContent() = room.content.takeUnless { following.isUntold }

private fun WatchPartyState.InRoom.describe(needsPassword: Boolean) =
    RoomListing.of(
        name = room.name,
        host = hostName,
        content = sharedContent(),
        people = room.participants.count { it.isConnected },
        places = room.settings.maxParticipants,
        needsPassword = needsPassword,
        planned = room.planned,
    )
