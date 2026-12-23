package eu.kanade.tachiyomi.data.download.anime

import com.hippo.unifile.UniFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.io.File

/**
 * The downloader only finalizes an episode, and stops trying other videos, when its directory holds
 * one finished video. A failed attempt leaves its `.tmp` file behind, which must not count.
 */
class FinishedVideoTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("cases")
    fun `counts only finished videos`(files: List<String>, finished: Boolean, @TempDir dir: File) {
        files.forEach { File(dir, it).writeText("video") }

        assertEquals(finished, UniFile.fromFile(dir)!!.hasSingleFinishedVideo())
    }

    @Test
    fun `finds the video an earlier attempt downloaded or converted`(@TempDir dir: File) {
        val episodeDir = UniFile.fromFile(dir)!!
        File(dir, "Episode 1.original.mkv").writeText("original")
        assertNull(episodeDir.finishedVideo("Episode 1"))

        File(dir, "Episode 1.mp4").writeText("converted")
        assertEquals("Episode 1.mp4", episodeDir.finishedVideo("Episode 1")?.name)
    }

    companion object {
        @JvmStatic
        fun cases() = listOf(
            Arguments.of(emptyList<String>(), false),
            Arguments.of(listOf("Episode 1.tmp"), false),
            Arguments.of(listOf("Episode 1.mkv"), true),
            Arguments.of(listOf("Episode 1.mkv", "Episode 1.tmp"), true),
            Arguments.of(listOf("Episode 1.mp4"), true),
            Arguments.of(listOf("Episode 1.mkv", "Episode 1 (2).mkv"), false),
            // A converted video next to its kept original is one video.
            Arguments.of(listOf("Episode 1.mp4", "Episode 1.original.mkv"), true),
            Arguments.of(listOf("Episode 1.original.mkv"), true),
            // Only the extension marks a partial download.
            Arguments.of(listOf("Episode tmp.mkv"), true),
        )
    }
}
