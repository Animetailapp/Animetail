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
    private val av1Refusals = ConcurrentHashMap.newKeySet<Long>()

    fun of(episodeId: Long): Set<String> = tried[episodeId].orEmpty()

    fun lastOf(episodeId: Long): String? = lastServer[episodeId]

    fun add(episodeId: Long, server: String) {
        tried.merge(episodeId, setOf(server)) { old, new -> old + new }
        lastServer[episodeId] = server
    }

    /** Counts a retry of [episodeId] and returns how many came before it. */
    fun nextRetry(episodeId: Long): Int = retries.merge(episodeId, 1, Int::plus)!! - 1

    fun wasRetried(episodeId: Long): Boolean = retries.containsKey(episodeId)

    /** The device refused [episodeId] in AV1: a fresh link of the same video wouldn't help, so that retry is skipped. */
    fun refuseAv1(episodeId: Long) {
        av1Refusals.add(episodeId)
        retries.putIfAbsent(episodeId, 1)
    }

    fun refusedAv1(episodeId: Long): Boolean = episodeId in av1Refusals

    /** Sending the episode again by hand starts over from the preferred server. */
    fun forget(episodeId: Long) {
        tried.remove(episodeId)
        lastServer.remove(episodeId)
        retries.remove(episodeId)
        av1Refusals.remove(episodeId)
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
