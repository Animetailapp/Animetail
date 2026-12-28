package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FFmpegOutputCacheTest {

    @TempDir
    lateinit var dir: File

    @Test
    fun `finished video is kept for the next attempt`() {
        val cache = FFmpegOutputCache(dir)
        cache.partialFile(7).writeText("video")
        assertNull(cache.finishedFile(7))

        cache.finish(7)

        assertEquals("video", cache.finishedFile(7)?.readText())
    }

    @Test
    fun `deleting an episode removes its finished and unfinished video`() {
        val cache = FFmpegOutputCache(dir)
        cache.partialFile(1).writeText("finished")
        cache.finish(1)
        cache.partialFile(1).writeText("interrupted")
        cache.partialFile(2).writeText("other episode")

        cache.delete(1)

        assertNull(cache.finishedFile(1))
        assertEquals(listOf("episode_2.part"), dir.list()?.toList())
    }

    @Test
    fun `the parts of an unfinished download are kept while it is queued`() {
        val cache = FFmpegOutputCache(dir)
        cache.partsDir(1).mkdirs()
        cache.partsDir(2).mkdirs()

        cache.clean(keepEpisodeIds = setOf(1))
        assertEquals(listOf("episode_1.parts"), dir.list()?.toList())

        cache.delete(1)
        assertEquals(emptyList<String>(), dir.list()?.toList())
    }

    @Test
    fun `cleaning keeps only the finished videos of queued episodes`() {
        val cache = FFmpegOutputCache(dir)
        cache.partialFile(1).writeText("finished, queued")
        cache.finish(1)
        cache.partialFile(2).writeText("finished, removed from the queue")
        cache.finish(2)
        cache.partialFile(3).writeText("interrupted")
        File(dir, "unrelated.tmp").writeText("old")
        File(dir, "episode_1").writeText("not a video")

        cache.clean(keepEpisodeIds = setOf(1, 3))

        assertEquals(listOf("episode_1.mkv"), dir.list()?.toList())
    }
}
