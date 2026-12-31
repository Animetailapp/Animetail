package eu.kanade.tachiyomi.data.watchparty.activity

import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.Poll
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import kotlinx.coroutines.flow.mapNotNull
import kotlin.math.abs

/** Something that happened in the room, done by [name]. */
sealed interface PartyActivity {
    val name: String

    data class Joined(override val name: String) : PartyActivity
    data class Left(override val name: String) : PartyActivity
    data class LostConnection(override val name: String) : PartyActivity
    data class Reconnected(override val name: String) : PartyActivity
    data class Renamed(override val name: String, val previousName: String) : PartyActivity
    data class Opened(override val name: String, val content: WatchedContent) : PartyActivity
    data class Planned(override val name: String, val title: String) : PartyActivity
    data class StoppedWatching(override val name: String) : PartyActivity
    data class StartedPoll(override val name: String, val question: String) : PartyActivity

    /** @param winners more than one when they tied. */
    data class EndedPoll(override val name: String, val winners: List<String>) : PartyActivity
    data class Paused(override val name: String, val positionMillis: Long) : PartyActivity
    data class Resumed(override val name: String, val positionMillis: Long) : PartyActivity
    data class MovedForward(override val name: String, val positionMillis: Long) : PartyActivity
    data class MovedBack(override val name: String, val positionMillis: Long) : PartyActivity
    data class ChangedSpeed(override val name: String, val speed: Float) : PartyActivity
    data class LeftPlayer(override val name: String) : PartyActivity
    data class CameBack(override val name: String) : PartyActivity
    data class PausedAlone(override val name: String) : PartyActivity

    /** It goes on with the others after having paused on its own. */
    data class CaughtUp(override val name: String) : PartyActivity

    /** This user moved the video, which only the host [name] can do. */
    data class OnlyHostMoves(override val name: String) : PartyActivity

    /** Dragging the seek bar moves the video many times, and only the last one is worth telling. */
    fun replaces(previous: PartyActivity): Boolean = name == previous.name &&
        (
            (isMove() && previous.isMove()) ||
                (this is ChangedSpeed && previous is ChangedSpeed) ||
                this == previous
            )

    private fun isMove() = this is MovedForward || this is MovedBack
}

/** Tells what happened between two states of a room, so everyone finds out without more messages. */
internal class PartyActivityTracker {
    /** The room stopped for a reason other than the host pausing it, so going on isn't news either. */
    private var isWaiting = false

    fun compare(before: WatchPartyRoom, after: WatchPartyRoom): List<PartyActivity> =
        people(before, after) + playback(before, after) + listOfNotNull(poll(before, after))

    private fun poll(before: WatchPartyRoom, after: WatchPartyRoom): PartyActivity? {
        val poll = after.poll ?: return null
        return when {
            poll.id != before.poll?.id -> PartyActivity.StartedPoll(after.authorOf(poll), poll.question)

            poll.isClosed && !before.poll.isClosed && poll.winners.isNotEmpty() ->
                PartyActivity.EndedPoll(after.hostName(), poll.winners.map { poll.options[it].text })

            else -> null
        }
    }

    private fun WatchPartyRoom.authorOf(poll: Poll) =
        participants.find { it.id == poll.authorId }?.name ?: hostName()

    private fun WatchPartyRoom.hostName() = participants.find { it.id == hostId }?.name.orEmpty()

    /** What the host does while there is no video. */
    private fun plan(before: WatchPartyRoom, after: WatchPartyRoom, hostName: String): PartyActivity? {
        val planned = after.planned
        return when {
            planned != null && planned != before.planned -> PartyActivity.Planned(hostName, planned.fullTitle())
            planned == null && before.content != null -> PartyActivity.StoppedWatching(hostName)
            else -> null
        }
    }

    private fun people(before: WatchPartyRoom, after: WatchPartyRoom): List<PartyActivity> {
        val previous = before.participants.associateBy(Participant::id)
        val currentIds = after.participants.mapTo(mutableSetOf(), Participant::id)
        val gone = before.participants.filter { it.id !in currentIds }.map { PartyActivity.Left(it.name) }
        return gone + after.participants.mapNotNull { participant ->
            val old = previous[participant.id]
            when {
                old == null -> PartyActivity.Joined(participant.name)

                old.name != participant.name -> PartyActivity.Renamed(participant.name, old.name)

                // The host coming to the player says less than what it plays there, which is told next.
                participant.id == after.hostId && after.content == null -> null

                else -> changeOf(old, participant)
            }
        }
    }

    private fun changeOf(old: Participant, new: Participant): PartyActivity? {
        return when {
            old.isConnected && !new.isConnected -> PartyActivity.LostConnection(new.name)
            !old.isConnected && new.isConnected -> PartyActivity.Reconnected(new.name)
            old.status == new.status || old.status == null || new.status == null -> null
            new.status == PlayerStatus.NoPlayer -> PartyActivity.LeftPlayer(new.name)
            new.status == PlayerStatus.PausedAlone -> PartyActivity.PausedAlone(new.name)
            new.status !in WATCHING -> null
            old.status == PlayerStatus.NoPlayer -> PartyActivity.CameBack(new.name)
            old.status == PlayerStatus.PausedAlone -> PartyActivity.CaughtUp(new.name)
            else -> null
        }
    }

    private fun playback(before: WatchPartyRoom, after: WatchPartyRoom): List<PartyActivity> {
        val host = after.participants.find { it.id == after.hostId } ?: return emptyList()
        val content = after.content ?: return listOfNotNull(plan(before, after, host.name))
        if (before.content?.isSameAs(content) != true) {
            isWaiting = true
            return listOf(PartyActivity.Opened(host.name, content))
        }
        val new = after.playback ?: return emptyList()
        val old = before.playback ?: return emptyList()
        return listOfNotNull(
            // A video that is still loading is at its beginning until it goes where it was left.
            moveOf(old, new, host.name).takeIf { host.status != PlayerStatus.Loading || new.positionMillis > 0 },
            PartyActivity.ChangedSpeed(host.name, new.speed).takeIf { new.speed != old.speed && !isWaiting },
            pauseOf(old, new, host),
        )
    }

    private fun moveOf(old: PlaybackState, new: PlaybackState, hostName: String): PartyActivity? {
        if (old.sequence == new.sequence) return null
        val difference = new.positionMillis - old.positionAt(new.atHostMillis)
        return when {
            abs(difference) < MIN_MOVE_MILLIS -> null
            difference > 0 -> PartyActivity.MovedForward(hostName, new.positionMillis)
            else -> PartyActivity.MovedBack(hostName, new.positionMillis)
        }
    }

    private fun pauseOf(old: PlaybackState, new: PlaybackState, host: Participant): PartyActivity? {
        val hasPaused = host.status == PlayerStatus.Paused
        return when {
            new.isPlaying && !old.isPlaying -> {
                val wasWaiting = isWaiting
                isWaiting = false
                PartyActivity.Resumed(host.name, new.positionMillis).takeIf { !wasWaiting }
            }

            !new.isPlaying && old.isPlaying -> {
                isWaiting = !hasPaused
                PartyActivity.Paused(host.name, new.positionMillis).takeIf { hasPaused }
            }

            else -> null
        }
    }

    private companion object {
        val WATCHING = setOf(PlayerStatus.Playing, PlayerStatus.Paused, PlayerStatus.Loading)

        /** Less than any skip button, but more than what a video that stutters is away from its place. */
        const val MIN_MOVE_MILLIS = 4_000L
    }
}
