package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class HosterCacheTest {

    private var now = 0L
    private var hosterTtl = 10.minutes
    private var videoTtl = 5.minutes
    private val cache = HosterCache(
        hosterTtl = { hosterTtl },
        videoTtl = { videoTtl },
        maxEpisodes = 2,
        clock = { now },
    )

    private val voe = Hoster(hosterUrl = "https://voe.sx/e/1", hosterName = "SUB Voe")
    private val byse = Hoster(hosterUrl = "https://byse.example/e/1", hosterName = "SUB Byse")
    private val videos = listOf(Video(videoUrl = "https://cdn.example/master.m3u8", videoTitle = "720p"))

    @Test
    fun `server catalog identifies sources and variants without exposing private entries`() {
        val catalogCache = HosterCache(maxEpisodes = 3)
        val placeholder = Hoster(
            hosterUrl = "",
            hosterName = Hoster.NO_HOSTER_LIST,
            videoList = listOf(Video(videoUrl = "https://cdn.example/video", videoTitle = "HD-1: 720p")),
        )
        catalogCache.putHosters(SOURCE, "/public", listOf(voe))
        catalogCache.putVideos(SOURCE, voe, videos)
        catalogCache.putHosters(SOURCE + 1, "/public", listOf(placeholder))
        catalogCache.putHosters(SOURCE + 2, "/private", listOf(byse), persist = false)
        catalogCache.putVideos(SOURCE + 2, byse, videos, persist = false)

        assertEquals(
            mapOf(SOURCE to mapOf("SUB Voe" to listOf("720p")), SOURCE + 1 to mapOf("HD-1" to listOf("HD-1: 720p"))),
            catalogCache.serverCatalog(),
        )
    }

    @Test
    fun `entries expire after the ttl`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))

        now += 9.minutes.inWholeMilliseconds
        assertEquals(listOf(voe), cache.getHosters(SOURCE, "/ep/1"))

        now += 2.minutes.inWholeMilliseconds
        assertNull(cache.getHosters(SOURCE, "/ep/1"))
    }

    @Test
    fun `video lists expire before hoster lists`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        cache.putVideos(SOURCE, voe, videos)

        now += 6.minutes.inWholeMilliseconds

        assertEquals(listOf(voe), cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
    }

    @Test
    fun `hosters sent with their videos expire like video lists`() {
        val placeholder = Hoster(hosterUrl = "", hosterName = Hoster.NO_HOSTER_LIST, videoList = videos)
        cache.putHosters(SOURCE, "/ep/1", listOf(placeholder))

        now += 4.minutes.inWholeMilliseconds
        assertEquals(listOf(placeholder), cache.getHosters(SOURCE, "/ep/1"))

        now += 2.minutes.inWholeMilliseconds
        assertNull(cache.getHosters(SOURCE, "/ep/1"))
    }

    @Test
    fun `a zero ttl turns off caching for that kind of list only`() {
        videoTtl = Duration.ZERO
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        cache.putVideos(SOURCE, voe, videos)

        assertEquals(listOf(voe), cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))

        hosterTtl = Duration.ZERO
        cache.putHosters(SOURCE, "/ep/2", listOf(voe))

        assertNull(cache.getHosters(SOURCE, "/ep/2"))
    }

    @Test
    fun `clear drops every entry`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        cache.putVideos(SOURCE, voe, videos)

        cache.clear()

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
    }

    @Test
    fun `clearing a source keeps the entries of other sources`() {
        cache.putVideos(SOURCE, voe, videos)
        cache.putVideos(SOURCE + 1, voe, videos)

        cache.clearSource(SOURCE)

        assertNull(cache.getVideos(SOURCE, voe))
        assertEquals(videos, cache.getVideos(SOURCE + 1, voe))
    }

    @Test
    fun `empty lists are not cached so failed extractions are retried`() {
        cache.putHosters(SOURCE, "/ep/1", emptyList())
        cache.putVideos(SOURCE, voe, emptyList())

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
    }

    @Test
    fun `invalidating an episode also drops the videos of its hosters`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe, byse))
        cache.putVideos(SOURCE, voe, videos)
        cache.putVideos(SOURCE, byse, videos)

        cache.invalidateEpisode(SOURCE, "/ep/1")

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
        assertNull(cache.getVideos(SOURCE, byse))
    }

    @Test
    fun `a request started before a reload cannot bring the old links back`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        val beforeReload = cache.invalidations

        cache.invalidateEpisode(SOURCE, "/ep/1")
        cache.putHosters(SOURCE, "/ep/1", listOf(voe), fetchedSince = beforeReload)
        cache.putVideos(SOURCE, voe, videos, fetchedSince = beforeReload)

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
    }

    @Test
    fun `a late request does not replace the links of the reload`() {
        val beforeReload = cache.invalidations
        cache.invalidateEpisode(SOURCE, "/ep/1")
        val afterReload = cache.invalidations

        cache.putHosters(SOURCE, "/ep/1", listOf(byse), fetchedSince = afterReload)
        cache.putHosters(SOURCE, "/ep/1", listOf(voe), fetchedSince = beforeReload)

        assertEquals(listOf(byse), cache.getHosters(SOURCE, "/ep/1"))
    }

    @Test
    fun `least recently used episodes are evicted first`() {
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        cache.putHosters(SOURCE, "/ep/2", listOf(voe))
        cache.getHosters(SOURCE, "/ep/1")
        cache.putHosters(SOURCE, "/ep/3", listOf(voe))

        assertEquals(listOf(voe), cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getHosters(SOURCE, "/ep/2"))
    }

    @Test
    fun `hosters that differ only in their internal data have their own videos`() {
        // Sources that keep the episode in internalData give every episode a hoster with the
        // same URL and name; each episode must still get its own videos.
        val episode1 = Hoster(hosterName = "Server", internalData = "/watch/1")
        val episode2 = Hoster(hosterName = "Server", internalData = "/watch/2")
        cache.putVideos(SOURCE, episode1, videos)

        assertNull(cache.getVideos(SOURCE, episode2))
        assertEquals(videos, cache.getVideos(SOURCE, Hoster(hosterName = "Server", internalData = "/watch/1")))
    }

    @Test
    fun `entries of different sources do not collide`() {
        cache.putVideos(SOURCE, voe, videos)

        assertNull(cache.getVideos(SOURCE + 1, voe))
    }

    @Test
    fun `entries survive a restart through the store`(@TempDir dir: File) {
        val store = HosterCacheStore(File(dir, "hoster_cache.json"))
        cache.putHosters(SOURCE, "/ep/1", listOf(voe))
        cache.putVideos(SOURCE, voe, videos)
        store.write(cache.toSnapshot())

        val restarted = HosterCache(hosterTtl = { hosterTtl }, videoTtl = { videoTtl }, clock = { now }, store = store)

        assertEquals(listOf("SUB Voe"), restarted.getHosters(SOURCE, "/ep/1")?.map { it.hosterName })
        assertEquals(videos.map { it.videoUrl }, restarted.getVideos(SOURCE, voe)?.map { it.videoUrl })
    }

    @Test
    fun `expired entries are not restored`(@TempDir dir: File) {
        val store = HosterCacheStore(File(dir, "hoster_cache.json"))
        cache.putVideos(SOURCE, voe, videos)
        store.write(cache.toSnapshot())

        now += 6.minutes.inWholeMilliseconds
        val restarted = HosterCache(hosterTtl = { hosterTtl }, videoTtl = { videoTtl }, clock = { now }, store = store)

        assertNull(restarted.getVideos(SOURCE, voe))
    }

    @Test
    fun `a load that ignores its cancellation cannot leave stale links after a reload`() = runTest {
        val response = CompletableDeferred<Unit>()
        val load = launchRequest(response)

        val reload = launch { cache.invalidateEpisodeAfter(load, SOURCE, "/ep/1") }
        runCurrent()
        response.complete(Unit)
        reload.join()

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
        assertNull(cache.getVideos(SOURCE, voe))
    }

    @Test
    fun `reloading twice still waits for the first load`() = runTest {
        val response = CompletableDeferred<Unit>()
        val load = launchRequest(response)

        val firstReload = launch { cache.invalidateEpisodeAfter(load, SOURCE, "/ep/1") }
        runCurrent()
        val secondReload = launch { cache.invalidateEpisodeAfter(firstReload, SOURCE, "/ep/1") }
        runCurrent()
        assertTrue(secondReload.isActive)
        response.complete(Unit)
        secondReload.join()

        assertNull(cache.getHosters(SOURCE, "/ep/1"))
    }

    private fun TestScope.launchRequest(response: CompletableDeferred<Unit>) = launch {
        withContext(NonCancellable) {
            response.await()
            cache.putHosters(SOURCE, "/ep/1", listOf(voe))
            cache.putVideos(SOURCE, voe, videos)
        }
    }.also { runCurrent() }

    private companion object {
        const val SOURCE = 42L
    }
}
