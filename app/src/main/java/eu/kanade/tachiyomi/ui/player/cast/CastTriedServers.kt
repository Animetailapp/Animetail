package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import java.util.concurrent.ConcurrentHashMap

/**
 * The servers each episode was sent to the cast device from and how often it was retried, so
 * that after the device couldn't play it, the episode gets a fresh link and then other servers.
 */
internal object CastTriedServers {

    private val tried = ConcurrentHashMap<Long, Set<String>>()
    private val lastServer = ConcurrentHashMap<Long, String>()
    private val retries = ConcurrentHashMap<Long, Int>()

    fun of(episodeId: Long): Set<String> = tried[episodeId].orEmpty()

    fun lastOf(episodeId: Long): String? = lastServer[episodeId]

    fun add(episodeId: Long, server: String) {
        tried.merge(episodeId, setOf(server)) { old, new -> old + new }
        lastServer[episodeId] = server
    }

    /** Counts a retry of [episodeId] and returns how many came before it. */
    fun nextRetry(episodeId: Long): Int = retries.merge(episodeId, 1, Int::plus)!! - 1

    /** Sending the episode again by hand starts over from the preferred server. */
    fun forget(episodeId: Long) {
        tried.remove(episodeId)
        lastServer.remove(episodeId)
        retries.remove(episodeId)
    }

    // Sources without hosters list every server's videos under one placeholder hoster.
    fun serverOf(hoster: Hoster, video: Video): String = if (hoster.hosterName == Hoster.NO_HOSTER_LIST) {
        HosterPriority.serverName(video.videoTitle)
    } else {
        hoster.hosterName
    }

    // A video sent from the player comes without its hoster, so only its title names the server.
    fun serverOf(video: Video): String = HosterPriority.serverName(video.videoTitle)

    fun isTried(servers: Set<String>, hoster: Hoster, video: Video): Boolean =
        serverOf(hoster, video) in servers || serverOf(video) in servers
}
