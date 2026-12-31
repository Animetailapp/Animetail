package eu.kanade.tachiyomi.ui.watchparty.cast

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.ui.player.cast.CastSendMode
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import mihon.app.di.appGraph

/** Plays [found] on the connected cast device, from where the host is so nothing it hasn't reached is shown. */
internal suspend fun castEpisode(context: Context, found: PartyEpisode.Found) {
    val graph = context.appGraph
    val episode = graph.getEpisode.await(found.episodeId) ?: return
    val anime = graph.getAnime.await(found.animeId) ?: return
    val hostPosition = graph.watchPartyManager.hostPositionMillis()
    val startingEpisode = hostPosition?.let { episode.copy(seen = false, lastSecondSeen = it) } ?: episode
    EpisodeCastSender(context, opensControls = false).send(anime, startingEpisode, CastSendMode.PLAY_NOW)
}
