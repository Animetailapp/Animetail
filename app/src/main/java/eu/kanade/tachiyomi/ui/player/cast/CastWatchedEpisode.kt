package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import mihon.app.di.appGraph
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.service.getEpisodeSort
import java.util.Date

/**
 * Saves the progress of an episode that plays on a cast device, and does what the internal player
 * does once it is watched: history, trackers, removing the download after seen and its video cache.
 */
internal class CastWatchedEpisode(private val context: Context) {

    private val graph get() = context.appGraph

    /**
     * Saves [progressMs] of [durationMs] for [episodeId]. [finished] marks it seen whatever the
     * position, for media the receiver played to the end; a [durationMs] of 0 is one it never told.
     * Nothing is saved if the phone moved in the episode after [revision], the one of
     * [EpisodeProgressWrites] when the position was read.
     */
    suspend fun save(
        episodeId: Long,
        sourceId: Long?,
        progressMs: Long,
        durationMs: Long,
        revision: Long,
        finished: Boolean = false,
    ) {
        val episode = graph.getEpisode.await(episodeId) ?: return
        val playedFrom = sourceId ?: graph.getAnime.await(episode.animeId)?.source
        if (graph.getAnimeIncognitoState.await(playedFrom)) return
        val seen = finished || progressMs >= durationMs * graph.playerPreferences.progressPreference().get()
        val update = EpisodeUpdate(
            id = episodeId,
            seen = true.takeIf { seen },
            lastSecondSeen = (if (finished) durationMs else progressMs).takeIf { durationMs > 0 },
            totalSeconds = durationMs.takeIf { it > 0 },
        )
        val written = EpisodeProgressWrites.shared.fromDevice(episodeId, revision) { graph.updateEpisode.await(update) }
        if (!written) return
        graph.upsertAnimeHistory.await(AnimeHistoryUpdate(episodeId, Date()))
        if (seen && !episode.seen) onWatched(episode.copy(seen = true))
    }

    private suspend fun onWatched(episode: Episode) {
        graph.discordActivityLog.onEpisodeSeen(episode)
        val anime = graph.getAnime.await(episode.animeId) ?: return
        if (graph.trackPreferences.autoUpdateTrack.get()) {
            graph.trackEpisode.await(context, anime.id, episode.episodeNumber)
        }
        deleteDownloadIfNeeded(episode, anime)
        VideoCacheProxy.clearFinishedEpisodes(context, anime.source, listOf(episode.url))
    }

    // Same slots as the player: with "remove after seen" set to N, the episode N before this one goes.
    private suspend fun deleteDownloadIfNeeded(episode: Episode, anime: Anime) {
        val slots = graph.downloadPreferences.removeAfterReadSlots.get()
        if (slots == -1) return
        val episodes = graph.getEpisodesByAnimeId.await(anime.id)
            .sortedWith(getEpisodeSort(anime, sortDescending = false))
        val position = episodes.indexOfFirst { it.id == episode.id }
        if (position == -1) return
        val toDelete = episodes.getOrNull(position - slots)
            ?.let { if (it.id == episode.id) episode else it }
            ?.takeIf { it.seen }
            ?: return
        val downloadManager = graph.animeDownloadManager
        downloadManager.enqueueEpisodesToDelete(listOf(toDelete), anime)
        // The player deletes pending episodes when it closes; nothing else would while casting.
        downloadManager.deletePendingEpisodes()
    }
}
