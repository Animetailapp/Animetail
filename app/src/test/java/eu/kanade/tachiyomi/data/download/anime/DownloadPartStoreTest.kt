package eu.kanade.tachiyomi.data.download.anime

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DownloadPartStoreTest {

    @TempDir
    lateinit var root: File

    private val dir get() = File(root, "episode_1.parts")
    private val part = byteArrayOf(1, 2, 3)

    private fun open(video: String, availableSpace: Long = Long.MAX_VALUE) =
        DownloadPartStore(dir, video) { availableSpace }

    @Test
    fun `parts are found by a later attempt at the same video`() {
        open("Voe 1080p").save("seg-1", part)

        open("Voe 1080p").find("seg-1")?.readBytes() shouldBe part
    }

    @Test
    fun `another video never gets the parts`() {
        open("Voe 1080p").save("seg-1", part)

        open("Voe 720p").find("seg-1").shouldBeNull()
        open("Voe 1080p").find("seg-1").shouldBeNull()
    }

    @Test
    fun `nothing is kept when the storage is almost full`() {
        val store = open("Voe 1080p", availableSpace = 1024)

        store.save("seg-1", part)

        store.find("seg-1").shouldBeNull()
    }

    @Test
    fun `a part saved after clearing is dropped`() {
        val store = open("Voe 1080p")
        store.clear()

        store.save("seg-1", part)

        store.find("seg-1").shouldBeNull()
        dir.exists() shouldBe false
    }
}
