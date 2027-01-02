package eu.kanade.tachiyomi.ui.watchparty.cast

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.PartyEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mihon.app.di.appGraph

/**
 * Keeps the watch party along with whatever cast device is connected, for as long as [follow] runs.
 *
 * @param scope outlives [follow], to leave the device as it was.
 */
internal class CastWatchParty(private val context: Context, private val scope: CoroutineScope) {
    private val graph = context.appGraph
    private val manager = graph.watchPartyManager
    private var opening: Job? = null

    /** Those sent since the last pause between changes, as one may still arrive when the room is already at another. */
    private val openedEpisodeIds = mutableSetOf<Long>()

    /** What was cast in incognito stays private, as closing the app turns it off while the device goes on. */
    private var incognitoEpisodeId: Long? = null

    /** From the main thread. */
    suspend fun follow() = graph.watchPartyPreferences.syncCast().changes().collectLatest { isOn ->
        if (isOn) followDevices()
    }

    private suspend fun followDevices() {
        var remote: CastRemote? = null
        var player: CastPartyPlayer? = null
        var played: Played? = null
        try {
            while (true) {
                val connected = connectedCastRemote(context)
                val video = connected?.video()
                if (connected != remote || (video == null && opening?.isActive != true)) {
                    player?.let(manager::detach)
                    player = null
                    played = null
                    remote = connected
                }
                val playing = video?.let { Played(it.episodeId, it.durationMillis, isPrivate(it)) }
                if (connected != null && playing != null && played != playing) {
                    val isAnother = played != null && played.episodeId != playing.episodeId
                    // The user sent something else meanwhile.
                    if (isAnother && playing.episodeId !in openedEpisodeIds) opening?.cancel()
                    val attached = player ?: castPlayer(connected).also { player = it }
                    played = playing
                    val entry = entryOf(playing)
                    attached.episodeId = playing.episodeId
                    manager.attach(attached, entry)
                }
                delay(INTERVAL_MILLIS)
            }
        } finally {
            opening?.cancel()
            player?.let(manager::detach)
        }
    }

    /** Checked all along, as whoever casts goes on using the app and can hide what is on the TV. */
    private suspend fun isPrivate(video: CastedVideo): Boolean {
        val episode = graph.getEpisode.await(video.episodeId) ?: return false
        val anime = graph.getAnime.await(episode.animeId) ?: return false
        if (graph.partyEntries.isIncognito(anime)) incognitoEpisodeId = video.episodeId
        return incognitoEpisodeId == video.episodeId || graph.partyEntries.isPrivate(anime).first()
    }

    private suspend fun entryOf(played: Played): PartyEntry? {
        val episode = graph.getEpisode.await(played.episodeId) ?: return null
        val anime = graph.getAnime.await(episode.animeId) ?: return null
        return graph.partyEntries.entryOf(anime, episode, played.durationMillis).copy(isPrivate = played.isPrivate)
    }

    private fun castPlayer(remote: CastRemote) = CastPartyPlayer(scope, remote) { episode ->
        if (opening?.isActive == true) opening?.cancel() else openedEpisodeIds.clear()
        openedEpisodeIds += episode.episodeId
        opening = scope.launch { castEpisode(context, episode) }
    }

    private data class Played(val episodeId: Long, val durationMillis: Long, val isPrivate: Boolean)

    private companion object {
        const val INTERVAL_MILLIS = 1_000L
    }
}
