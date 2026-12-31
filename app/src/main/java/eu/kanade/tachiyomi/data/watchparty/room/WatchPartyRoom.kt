package eu.kanade.tachiyomi.data.watchparty.room

import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import kotlinx.serialization.Serializable

/** What everyone in a room sees of it. Only its host changes it. */
@Serializable
data class WatchPartyRoom(
    val id: String,
    val name: String,
    val hostId: String,
    val settings: RoomSettings = RoomSettings(),
    val participants: List<Participant> = emptyList(),
    val content: WatchedContent? = null,
    /** What the host is going to play, while there is no [content] yet. */
    val planned: PlannedAnime? = null,
    val playback: PlaybackState? = null,
    val poll: Poll? = null,
    /** The servers it's in, see [InvitationLink.textOf]. Whoever loses the connection comes back through them. */
    val servers: List<String> = emptyList(),
)

@Serializable
data class RoomSettings(
    val description: String = "",
    val maxParticipants: Int = DEFAULT_MAX_PARTICIPANTS,
    val approveJoins: Boolean = true,
    /** The friends of the host don't have to wait for it, even with [approveJoins]. */
    val letFriendsIn: Boolean = false,
    val isLocked: Boolean = false,
    val participantsCanChat: Boolean = true,
    val participantsCanVote: Boolean = true,
    val participantsCanStartPolls: Boolean = false,
    /** With an invitation that doesn't skip what the host asks for to enter. */
    val participantsCanInvite: Boolean = false,
    /** Whether they can open something else in the player while the room has something to watch. */
    val participantsCanWatchOther: Boolean = false,
    /** How long an invitation works before another one takes its place. Null for as long as the room lasts. */
    val invitationMinutes: Int? = null,
) {
    companion object {
        const val DEFAULT_MAX_PARTICIPANTS = 8
    }
}

@Serializable
data class Participant(
    val id: String,
    val name: String,
    val isConnected: Boolean = true,
    val isMuted: Boolean = false,
    val status: PlayerStatus? = null,
    /** Where its video was at [atHostMillis], by the clock of the host. */
    val positionMillis: Long? = null,
    val atHostMillis: Long = 0,
    /** Where it watches it from. Null when it isn't what the room watches, or it's private. */
    val sourceName: String? = null,
    /** It plays a file of its own, so it doesn't depend on the network. */
    val isDownloaded: Boolean = false,
    /** What it watches instead of what the room does, when it can be told. */
    val otherContent: WatchedContent? = null,
    /** Only their friends can tell from it who they are, and it's another one in each room. */
    val personMark: String? = null,
) {
    fun positionAt(hostMillis: Long, speed: Float): Long? {
        val elapsed = if (status == PlayerStatus.Playing) (hostMillis - atHostMillis).coerceAtLeast(0) else 0
        return positionMillis?.plus((elapsed * speed).toLong())
    }
}

/**
 * What is being watched, enough for the others to find it in their own sources.
 *
 * It never has links, headers or anything else of the host's source.
 */
@Serializable
data class WatchedContent(
    val title: String,
    val episodeNumber: Double,
    val episodeName: String,
    val sourceName: String,
    val durationMillis: Long? = null,
    val sourceId: Long? = null,
    /** The title of the whole series when [title] is only the one of a season. */
    val seriesTitle: String? = null,
)

/** The title of the series and of its season, when they aren't the same. */
fun WatchedContent.fullTitle(): String = fullTitle(seriesTitle, title)

/** An anime the host chose without choosing an episode, told in the same way as [WatchedContent]. */
@Serializable
data class PlannedAnime(
    val title: String,
    val sourceName: String,
    val sourceId: Long? = null,
    val seriesTitle: String? = null,
)

fun PlannedAnime.fullTitle(): String = fullTitle(seriesTitle, title)

private fun fullTitle(seriesTitle: String?, title: String) =
    listOfNotNull(seriesTitle, title).distinct().joinToString(" · ")

/** Where the video was at [atHostMillis], by the clock of the host. */
@Serializable
data class PlaybackState(
    val positionMillis: Long,
    val isPlaying: Boolean,
    val speed: Float = 1f,
    val atHostMillis: Long,
    val sequence: Long,
) {
    fun positionAt(hostMillis: Long): Long {
        if (!isPlaying) return positionMillis
        return positionMillis + ((hostMillis - atHostMillis).coerceAtLeast(0) * speed).toLong()
    }
}

/** How the player of a participant is doing. */
@Serializable
enum class PlayerStatus {
    Playing,
    Paused,
    Loading,
    OtherContent,

    /** Paused while the others go on. */
    PausedAlone,

    /** It isn't in the player. */
    NoPlayer,
}

@Serializable
data class Poll(
    val id: String,
    val question: String,
    val options: List<PollOption>,
    /** What each participant chose, by its place in [options]. */
    val votes: Map<String, Set<Int>> = emptyMap(),
    /** Null when it's open until the host ends it. */
    val endsAtHostMillis: Long? = null,
    val allowsSeveral: Boolean = false,
    /** Whether a vote can be changed afterwards. */
    val allowsChanges: Boolean = true,
    val isClosed: Boolean = false,
    /** Whether it ends as soon as nobody is left to vote. */
    val endsWhenAllVote: Boolean = false,
    /** Who started it, null when it isn't known. */
    val authorId: String? = null,
) {
    fun votersOf(option: Int): Set<String> = votes.filterValues { option in it }.keys

    /** The most voted options, more than one when they are tied. */
    val winners: Set<Int>
        get() {
            val counts = options.indices.associateWith { votersOf(it).size }
            val most = counts.values.maxOrNull() ?: 0
            return if (most == 0) emptySet() else counts.filterValues { it == most }.keys
        }
}

/** @param anime what each device looks for by itself to show its cover, null when the option is something else. */
@Serializable
data class PollOption(val text: String, val anime: PlannedAnime? = null)

/** @param durationMillis null to leave it open until the host ends it. */
@Serializable
data class NewPoll(
    val question: String,
    val options: List<PollOption>,
    val durationMillis: Long?,
    val allowsSeveral: Boolean,
    val allowsChanges: Boolean,
    val endsWhenAllVote: Boolean = false,
)

/** The same one for all the episodes of an anime. */
internal fun WatchedContent.animeKey() = "${seriesTitle.orEmpty()}|$title"

/** As its host should have sent it: nobody can be in it twice, and the lists on screen count on it. */
fun WatchPartyRoom.withoutRepeated() = copy(participants = participants.distinctBy(Participant::id))

/** Those who are here and can vote. */
fun WatchPartyRoom.voters(): List<Participant> =
    participants.filter { it.isConnected && (it.id == hostId || settings.participantsCanVote) }

/** To vote again only for those that tied, with the same rules. Null when one won, or nobody voted. */
fun Poll.tieBreaker(durationMillis: Long): NewPoll? {
    if (!isClosed || winners.size < 2) return null
    return NewPoll(
        question = question,
        options = winners.map(options::get),
        durationMillis = durationMillis,
        allowsSeveral = false,
        allowsChanges = allowsChanges,
        endsWhenAllVote = endsWhenAllVote,
    )
}
