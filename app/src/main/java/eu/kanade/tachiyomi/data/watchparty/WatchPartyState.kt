package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.WayIn
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendRequests
import eu.kanade.tachiyomi.data.watchparty.friends.isPersonMarkOfAny
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.animeKey
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideo
import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoHelp
import tachiyomi.domain.entries.anime.model.AnimeCover

sealed interface WatchPartyState {
    data object None : WatchPartyState

    data class Joining(val roomName: String, val isWaitingForApproval: Boolean = false) : WatchPartyState

    data class InRoom(
        val room: WatchPartyRoom,
        val selfId: String,
        /** Null for the participants who can't invite. */
        val invitation: RoomInvitation? = null,
        /** Those waiting for the host, with their names by id. */
        val joinRequests: Map<String, String> = emptyMap(),
        /** For the host, the names of those who can't ask to enter again, by the id of their device. */
        val refusedPeople: Map<String, String> = emptyMap(),
        /** Those who want to watch from the device of the host, who is the only one to know. */
        val videoRequests: Set<String> = emptySet(),
        /** For participants, whether they can watch from the device of the host. */
        val hostVideo: HostVideo = HostVideo.NotAsked,

        /** For the host, the last video of the room. It's never a private one. */
        val ownVideo: PlayedVideo? = null,
        val saving: SavingState = SavingState.None,
        val friendRequests: FriendRequests = FriendRequests(),
        /** The ids of the friends this user already had. */
        val knownFriends: Set<String> = emptySet(),

        /** For participants, whether nothing is between them and the host, which is needed to get its video. */
        val canGetVideo: Boolean = false,
        /** For the host, those the room uses to let in people of other networks. Null when it's only for its own. */
        val servers: List<PartyServer>? = null,
        /** For the host, how each participant came. Those of Syncplay aren't here. */
        val waysIn: Map<String, WayIn> = emptyMap(),
        /** For the host, whether people of other networks can enter. Null when it's only for its network. */
        val isReachableOnline: Boolean? = null,
        /** For the host, whether the devices of its network see the room. Null when it isn't in one. */
        val isDiscoverable: Boolean? = null,
        /** For the host, whether anyone can find the room in its servers. Null when it isn't in any that can show it. */
        val isListed: Boolean? = null,
        /** What was said and what happened, the newest last. */
        val feed: List<FeedLine> = emptyList(),
        val isReconnecting: Boolean = false,
        val following: Following = Following.NoPlayer,
        /** Whether what this user watches is on another device. */
        val isCasting: Boolean = false,
        /** How to open what the room watches. For the host, what was played last. */
        val episode: PartyEpisode = PartyEpisode.None,
        /** What has to be added to this device's clock to get the host's, null until it's known. */
        val hostClockOffsetMillis: Long? = null,
        /** What to suggest while the video doesn't keep up with the room. Empty when it goes well. */
        val slowVideoHelp: Set<SlowVideoHelp> = emptySet(),
    ) : WatchPartyState {
        val isHost: Boolean get() = room.hostId == selfId
        val hostName: String get() = room.participants.find { it.id == room.hostId }?.name.orEmpty()
        val selfName: String get() = room.participants.find { it.id == selfId }?.name.orEmpty()
        val others: List<Participant> get() = room.participants.filter { it.id != selfId }

        /** Whether this user can only open what the host plays. */
        val isHeldToRoom: Boolean
            get() = !isHost && room.content != null && !room.settings.participantsCanWatchOther

        /** One at a time for the others, so nobody takes away the one that is being voted. */
        val canStartPoll: Boolean
            get() = isHost || (
                room.settings.participantsCanStartPolls &&
                    room.participants.none { it.id == selfId && it.isMuted } &&
                    room.poll?.isClosed != false
                )

        fun isFriend(participant: Participant) =
            participant.id in knownFriends || participant.id in friendRequests.accepted

        /** Whether [friend] is in the room right now, whatever name they use in it. */
        fun hasInside(friend: Friend) = others.filter(Participant::isConnected).any { participant ->
            participant.personMark?.let { listOf(friend).isPersonMarkOfAny(it, room.id, participant.id) } == true
        }

        /** What the user has to answer, the oldest kind first. Whoever lost the connection asks again on coming back. */
        val requests: List<PartyRequest>
            get() = joinRequests.map { (id, name) -> PartyRequest(id, name, RequestKind.Join) } +
                requestsOf(videoRequests, RequestKind.Video) +
                requestsOf(friendRequests.received.keys, RequestKind.Friend)

        private fun requestsOf(participantIds: Set<String>, kind: RequestKind) =
            room.participants.filter { it.isConnected && it.id in participantIds }
                .map { PartyRequest(it.id, it.name, kind) }
    }

    /** @param invitation to try again with another password, null when that isn't the reason. */
    data class Ended(val reason: EndReason, val invitation: RoomInvitation? = null) : WatchPartyState
}

/** Someone waiting for the answer of this user. */
data class PartyRequest(val participantId: String, val name: String, val kind: RequestKind)

/** To enter, to watch from the device of the host, or to be friends. */
enum class RequestKind { Join, Video, Friend }

/** The copy of the video of the host that is being kept in this device. */
sealed interface SavingState {
    data object None : SavingState
    data class Copying(val percentage: Int) : SavingState
    data object Failed : SavingState
}

sealed interface FeedLine

data class ChatLine(
    val participantId: String,
    val participantName: String,
    val text: String,
    val isOwn: Boolean,
    val atMillis: Long,
) : FeedLine

data class ActivityLine(val activity: PartyActivity, val atMillis: Long) : FeedLine

data class PartyReaction(val participantName: String, val emoji: String)

/** Whether the player goes along with the room. */
enum class Following {
    /** There is nothing playing on this device. */
    NoPlayer,

    /** The host watches something that can't be named to the others, so the room waits. */
    Private,

    /** The host took what is playing here out of the room. */
    NotShared,

    /** What is playing here isn't what the room watches, or it can't be told. */
    OtherContent,

    /** The user paused, and stays apart until playing again. */
    Paused,

    /** The user chose not to keep up with the host, so nothing moves this player. */
    OwnPace,
    Synced,
    ;

    /** Whether this device plays what the room watches, together with it or not. */
    val isWatching: Boolean get() = this == Paused || this == OwnPace || this == Synced

    /** Whether what is playing here can't be told, or isn't of the room. */
    val isUntold: Boolean get() = this == Private || this == NotShared || this == OtherContent
}

enum class EndReason {
    Refused,
    RoomFull,
    RoomLocked,
    Expelled,
    RoomClosed,
    WrongPassword,
    WrongHost,
    NoConnection,
    NoDirectConnection,

    /** The room is only open to the network of its host, and this device may be in another one. */
    OnlyNearby,

    /** Of someone who was in the room, after trying to come back. */
    LostConnection,

    /** The room of this device couldn't be opened. */
    NotHosted,
}

/** What a device plays right now. */
data class PlayerSnapshot(
    val positionMillis: Long,
    val isPlaying: Boolean,
    val isLoading: Boolean,
    val speed: Float,
    val durationMillis: Long,
    /** It's going to another episode, and stops the one it had by itself. */
    val isOpening: Boolean = false,
    /** Its window is changing, like when it goes to picture-in-picture, which may stop it for a moment. */
    val isChangingWindow: Boolean = false,
)

/**
 * What the player of this device has open.
 *
 * @param isPrivate the user keeps it secret, so a host doesn't tell the others.
 * @param isDownloaded it plays from a file, not from the network.
 * @param streamUrl only for links opened without a source, like the ones of the host.
 */
data class PartyEntry(
    val animeId: Long,
    val episodeId: Long,
    val content: WatchedContent,
    val cover: AnimeCover,
    val isPrivate: Boolean,
    val isDownloaded: Boolean,
    val streamUrl: String? = null,
)

/** Whether [told], what the others know that the room watches, is the anime of this private entry. */
internal fun PartyEntry.revealedBy(told: WatchedContent?) =
    isPrivate && told != null && told.animeKey() == content.animeKey()

/** The player of this device, as watch parties need it. Used from the main thread. */
interface PartyPlayer {
    /** Null while there is no video. */
    fun snapshot(): PlayerSnapshot?
    fun setPlaying(isPlaying: Boolean)
    fun seekTo(positionMillis: Long)
    fun setSpeed(speed: Float)

    /** What is loaded, to share it. Null when this device doesn't have it. */
    fun video(): PlayedVideo?

    /** Whether it plays on another device, which is then the one the user watches. */
    val isCasting: Boolean get() = false

    val canChangeSpeed: Boolean get() = true

    /** @return false when somebody else has to open it. */
    fun open(episode: PartyEpisode.Found): Boolean = false
}

data class PlayedVideo(val video: Video, val source: AnimeHttpSource?)
