package eu.kanade.tachiyomi.data.download.anime

import android.text.TextUtils
import com.hippo.unifile.UniFile
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File

/**
 * An episode directory left with two copies of its video by two jobs downloading it at once must be
 * finished with one of them instead of failing every retry, and without downloading it again.
 */
class DuplicateVideosTest {

    @BeforeEach
    fun beforeEach() {
        // RawFile uses TextUtils.isEmpty, which is a stub in local unit tests.
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
    }

    @AfterEach
    fun afterEach() {
        unmockkStatic(TextUtils::class)
    }

    data class Case(
        val description: String,
        val files: Map<String, String>,
        val left: Map<String, String>,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("cases")
    fun `keeps one copy of the video, under the episode's file name`(case: Case, @TempDir dir: File) {
        case.files.forEach { (name, content) -> File(dir, name).writeText(content) }

        UniFile.fromFile(dir)!!.keepOneVideo("Episode 1")

        val left = dir.listFiles()!!.associate { it.name to it.readText() }
        assertEquals(case.left, left, case.description)
    }

    companion object {
        @JvmStatic
        fun cases() = listOf(
            Case(
                "a single video is left as it is",
                files = mapOf("Episode 1.mkv" to "video"),
                left = mapOf("Episode 1.mkv" to "video"),
            ),
            Case(
                "the copy with the episode's file name wins over a larger one",
                files = mapOf("Episode 1.mkv" to "video", "Episode 1 (1).mkv" to "longer video"),
                left = mapOf("Episode 1.mkv" to "video"),
            ),
            Case(
                // The downloader only reuses a finished video named after the episode
                "without the episode's file name, the largest copy is kept and renamed",
                files = mapOf("Episode 1 (1).mkv" to "video", "Episode 1 (2).mkv" to "longer video"),
                left = mapOf("Episode 1.mkv" to "longer video"),
            ),
            Case(
                "a lone copy is renamed",
                files = mapOf("Episode 1 (1).mkv" to "video"),
                left = mapOf("Episode 1.mkv" to "video"),
            ),
            Case(
                "a partial download and other episodes' videos are not copies",
                files = mapOf("Episode 1.tmp" to "vid", "Episode 10.mkv" to "video"),
                left = mapOf("Episode 1.tmp" to "vid", "Episode 10.mkv" to "video"),
            ),
        )
    }
}
