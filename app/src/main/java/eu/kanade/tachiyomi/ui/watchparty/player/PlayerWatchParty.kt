package eu.kanade.tachiyomi.ui.watchparty.player

import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.database.models.anime.toDomainEpisode
import eu.kanade.tachiyomi.data.watchparty.PartyPlayer
import eu.kanade.tachiyomi.data.watchparty.PlayedVideo
import eu.kanade.tachiyomi.data.watchparty.PlayerSnapshot
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Lets the watch party see and move this player. */
internal class PlayerWatchParty(
    private val viewModel: PlayerViewModel,
    private val manager: WatchPartyManager,
    private val entries: PartyEntries,
    private val isOnScreen: () -> Boolean,
    private val isChangingWindow: () -> Boolean,
) : PartyPlayer {

    /** Stays attached while there is a room, until it's cancelled. */
    suspend fun attach() {
        manager.state.map { it is WatchPartyState.InRoom }.distinctUntilChanged().collectLatest { isInRoom ->
            if (isInRoom) attachToRoom()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun attachToRoom() {
        try {
            val privacy = viewModel.currentAnime.flatMapLatest { it?.let(entries::isPrivate) ?: flowOf(false) }
            combine(
                viewModel.currentAnime,
                viewModel.currentEpisode,
                viewModel.duration,
                privacy,
            ) { anime, played, duration, _ ->
                val episode = played?.toDomainEpisode()
                // While the episode changes, the anime can still be the one of the previous one.
                if (anime == null || episode == null || episode.animeId != anime.id) return@combine null
                val durationMillis = (duration * 1000).toLong().takeIf { it > 0 }
                val entry = entries.entryOf(anime, episode, durationMillis)
                // The player stays in incognito once it was opened that way.
                entry.copy(isPrivate = entry.isPrivate || viewModel.incognitoMode)
            }.collect { manager.attach(this, it) }
        } finally {
            manager.detach(this)
        }
    }

    override fun snapshot(): PlayerSnapshot? {
        val duration = viewModel.duration.value
        if (duration <= 0f) return null
        val position = viewModel.mpv.getPropertyDouble("time-pos") ?: return null
        return PlayerSnapshot(
            positionMillis = (position * 1000).toLong(),
            // While casting it tells what the device does, and this player stays paused.
            isPlaying = !viewModel.paused.value && !viewModel.isCasting.value,
            isLoading = viewModel.isLoading.value || viewModel.isLoadingEpisode.value,
            speed = viewModel.playbackSpeed.value,
            durationMillis = (duration * 1000).toLong(),
            isOpening = viewModel.isLoadingEpisode.value,
            isChangingWindow = isChangingWindow(),
        )
    }

    override fun video(): PlayedVideo? =
        viewModel.currentVideo.value?.let { PlayedVideo(it, viewModel.currentSource.value as? AnimeHttpSource) }

    /** Out of the screen it stays paused, as if its user had done it, or it would be heard from the background. */
    override fun setPlaying(isPlaying: Boolean) {
        if (!isPlaying) {
            viewModel.pause()
        } else if (isOnScreen()) {
            viewModel.unpause()
        }
    }

    override fun seekTo(positionMillis: Long) = viewModel.seekToMillis(positionMillis)

    override fun setSpeed(speed: Float) {
        viewModel.mpv.setPropertyDouble("speed", speed.toDouble())
    }
}
