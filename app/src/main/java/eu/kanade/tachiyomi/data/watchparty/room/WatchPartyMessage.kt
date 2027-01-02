package eu.kanade.tachiyomi.data.watchparty.room

import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import java.io.IOException

/** What the participants send to the host. */
@Serializable
sealed interface ParticipantMessage {
    /**
     * The first message.
     *
     * @param participantId is kept to recover the place in the room after losing the connection.
     * @param deviceId the same in every room, for a host to keep someone out of all of its own.
     * @param ticket comes with the host's invitation, and lets in without asking the host again.
     * @param friendMark lets in the friends of the host. Only the host gets it, see [FriendKey][eu.kanade.tachiyomi.data.watchparty.friends.FriendKey].
     * @param personMark tells everybody in the room who this participant is, if they are friends.
     */
    @Serializable
    @SerialName("join")
    data class Join(
        val participantId: String,
        val rejoinToken: String?,
        val name: String,
        val ticket: String? = null,
        val deviceId: String? = null,
        val friendMark: String? = null,
        val personMark: String? = null,
    ) : ParticipantMessage

    /** The only message of a device that wants to know about the room before entering, answered with a [HostMessage.Glimpse]. */
    @Serializable
    @SerialName("look")
    data object Look : ParticipantMessage

    @Serializable
    @SerialName("leave")
    data object Leave : ParticipantMessage

    @Serializable
    @SerialName("rename")
    data class Rename(val name: String) : ParticipantMessage

    @Serializable
    @SerialName("chat")
    data class Chat(val text: String) : ParticipantMessage

    @Serializable
    @SerialName("react")
    data class React(val emoji: String) : ParticipantMessage

    /** Replaces what the participant had voted. */
    @Serializable
    @SerialName("vote")
    data class Vote(val pollId: String, val options: Set<Int>) : ParticipantMessage

    /** Only in the rooms that let participants start polls. */
    @Serializable
    @SerialName("start_poll")
    data class StartPoll(val poll: NewPoll) : ParticipantMessage

    /** Ends the poll that this participant started. */
    @Serializable
    @SerialName("close_poll")
    data class ClosePoll(val pollId: String) : ParticipantMessage

    @Serializable
    @SerialName("control")
    data class ControlPlayback(val positionMillis: Long, val isPlaying: Boolean, val speed: Float) : ParticipantMessage

    @Serializable
    @SerialName("status")
    data class ReportStatus(
        val status: PlayerStatus = PlayerStatus.NoPlayer,
        val positionMillis: Long? = null,
        val sourceName: String? = null,
        val isDownloaded: Boolean = false,
        /** What it watches instead of what the room does. Null when it isn't told, as it's private. */
        val otherContent: WatchedContent? = null,
    ) : ParticipantMessage

    /** Asks to watch from the device of the host, for as long as the room lasts. */
    @Serializable
    @SerialName("ask_video")
    data object AskForVideo : ParticipantMessage

    /** Takes back [AskForVideo], also when the host had already accepted. */
    @Serializable
    @SerialName("stop_asking_video")
    data object StopAskingForVideo : ParticipantMessage

    /**
     * Instead of joining, a connection can bring what one of the video servers of the host sends.
     *
     * @param rejoinToken proves who asks, as only that participant and the host know it.
     */
    @Serializable
    @SerialName("open_video")
    data class OpenVideo(val participantId: String, val rejoinToken: String, val port: Int) : ParticipantMessage

    /** Wants to be friends with the host, or accepts it. */
    @Serializable
    @SerialName("friend")
    data class BeFriends(val key: String) : ParticipantMessage

    @Serializable
    @SerialName("ping")
    data class Ping(val sentAtMillis: Long) : ParticipantMessage

    /** One of a newer version, which this one leaves aside. */
    @Serializable
    @SerialName("unknown")
    data object Unknown : ParticipantMessage
}

/** What the host sends to the participants. */
@Serializable
sealed interface HostMessage {
    @Serializable
    @SerialName("welcome")
    data class Welcome(val rejoinToken: String, val room: WatchPartyRoom) : HostMessage

    /** @param anime what the room watches, to look for its cover. */
    @Serializable
    @SerialName("glimpse")
    data class Glimpse(
        val listing: RoomListing,
        val anime: PlannedAnime? = null,
        val isPlaying: Boolean? = null,
    ) : HostMessage

    /** The host has to accept the participant first. */
    @Serializable
    @SerialName("waiting")
    data object WaitingForApproval : HostMessage

    @Serializable
    @SerialName("removed")
    data class Removed(val reason: RemovalReason = RemovalReason.Refused) : HostMessage

    @Serializable
    @SerialName("room")
    data class RoomChanged(val room: WatchPartyRoom) : HostMessage

    @Serializable
    @SerialName("chat")
    data class Chat(val participantId: String, val text: String, val atHostMillis: Long) : HostMessage

    @Serializable
    @SerialName("reaction")
    data class Reaction(val participantId: String, val emoji: String) : HostMessage

    @Serializable
    @SerialName("pong")
    data class Pong(val sentAtMillis: Long, val hostMillis: Long) : HostMessage

    /** For whoever went silent: some phones freeze the apps that aren't in sight until something arrives for them. */
    @Serializable
    @SerialName("still_there")
    data object StillThere : HostMessage

    /**
     * Where the device of the host serves what it plays. It has no address, as it's always the one of the room.
     *
     * @param fileSizeBytes only when the host has the whole file.
     */
    @Serializable
    @SerialName("video")
    data class SharedVideo(
        val port: Int,
        val path: String,
        val subtitles: List<SharedTrack> = emptyList(),
        val audios: List<SharedTrack> = emptyList(),
        val fileSizeBytes: Long? = null,
    ) : HostMessage {
        val ports: Set<Int> get() = (subtitles + audios).mapTo(mutableSetOf(port), SharedTrack::port)
    }

    /** The host wants to be friends with whoever gets it, or accepts it. */
    @Serializable
    @SerialName("friend")
    data class BeFriends(val key: String) : HostMessage

    @Serializable
    @SerialName("video_refused")
    data object VideoRefused : HostMessage

    /** One of a newer version, which this one leaves aside. */
    @Serializable
    @SerialName("unknown")
    data object Unknown : HostMessage
}

@Serializable
data class SharedTrack(val port: Int, val path: String, val language: String)

@Serializable
enum class RemovalReason { Refused, RoomFull, RoomLocked, Expelled, RoomClosed }

/** Turns messages into bytes and back. Newer versions can add messages, fields and values without breaking older ones. */
object WatchPartyCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        serializersModule = SerializersModule {
            polymorphicDefaultDeserializer(ParticipantMessage::class) { ParticipantMessage.Unknown.serializer() }
            polymorphicDefaultDeserializer(HostMessage::class) { HostMessage.Unknown.serializer() }
        }
    }

    fun encode(message: ParticipantMessage): ByteArray =
        json.encodeToString(ParticipantMessage.serializer(), message).toByteArray()

    fun encode(message: HostMessage): ByteArray = json.encodeToString(HostMessage.serializer(), message).toByteArray()

    /** @throws IOException when it isn't a valid message. */
    fun decodeParticipantMessage(bytes: ByteArray): ParticipantMessage = decoding {
        json.decodeFromString(ParticipantMessage.serializer(), bytes.decodeToString())
    }

    /** @throws IOException when it isn't a valid message. */
    fun decodeHostMessage(bytes: ByteArray): HostMessage = decoding {
        json.decodeFromString(HostMessage.serializer(), bytes.decodeToString())
    }

    private fun <T> decoding(decode: () -> T): T = try {
        decode()
    } catch (e: SerializationException) {
        throw IOException("The message isn't valid", e)
    } catch (e: IllegalArgumentException) {
        throw IOException("The message isn't valid", e)
    }
}
