package eu.kanade.tachiyomi.data.subtitle

import android.text.TextUtils
import com.hippo.unifile.UniFile
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** The subtitle kept with a download lives and dies with it, and never passes for its video. */
class EpisodeSubtitleStoreTest {

    @TempDir
    lateinit var root: File

    private val store by lazy { EpisodeSubtitleStore(File(root, "kept")) }
    private val download by lazy { File(root, "Ep 1").apply { mkdirs() } }
    private val first = DownloadedSubtitle("1\n00:00:01,000 --> 00:00:02,000\nHé\n", SubtitleFormat.SRT)
    private val second = DownloadedSubtitle("WEBVTT\n", SubtitleFormat.VTT)

    @BeforeEach
    fun beforeEach() {
        // RawFile uses TextUtils.isEmpty, which is a stub in local unit tests.
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        File(download, "Ep 1.mkv").writeText("video")
    }

    @AfterEach
    fun afterEach() = unmockkStatic(TextUtils::class)

    @Test
    fun `Subtitle picked while streaming is found again, for that episode only`() {
        store.save("1", null, first, "pt-BR", picked = true)

        val found = store.find("1", null).shouldNotBeNull()
        found.readText() shouldBe first.text
        found.language shouldBe "pt-BR"
        found.isPicked shouldBe true
        store.find("2", null).shouldBeNull()
    }

    @Test
    fun `Subtitle picked while streaming is copied into a later download`() {
        store.save("1", null, first, "en", picked = true)

        store.addToDownload("1", dir()) shouldBe true
        store.addToDownload("2", dir()) shouldBe false

        sidecars() shouldHaveSize 1
        // Also after the app's own copy is gone
        File(root, "kept").deleteRecursively()
        store.find("1", dir()).shouldNotBeNull().readText() shouldBe first.text
    }

    @Test
    fun `New pick replaces the earlier one under another name`() {
        store.save("1", dir(), first, "en", picked = true)
        val before = sidecars().single()
        store.save("1", dir(), second, "en", picked = true)

        sidecars().single() shouldNotBe before
        store.find("1", dir()).shouldNotBeNull().format shouldBe SubtitleFormat.VTT
        File(download, "Ep 1.mkv").readText() shouldBe "video"
    }

    @Test
    fun `Subtitle found automatically is offered but not forced, and never replaces a pick`() {
        store.save("1", dir(), first, "en", picked = false)
        store.find("1", dir()).shouldNotBeNull().isPicked shouldBe false
        store.find("1", null).shouldBeNull()

        store.save("1", dir(), second, "en", picked = true)
        store.save("1", dir(), first, "en", picked = false).shouldBeNull()
        store.find("1", dir()).shouldNotBeNull().format shouldBe SubtitleFormat.VTT
    }

    @Test
    fun `Switching to another track is remembered until the next pick`() {
        store.save("1", null, first, "en", picked = true)

        store.setSelected("1", false)
        store.find("1", null).shouldNotBeNull().isPicked shouldBe false
        store.setSelected("1", true)
        store.find("1", null).shouldNotBeNull().isPicked shouldBe true

        store.setSelected("1", false)
        store.save("1", null, second, "en", picked = true)
        store.find("1", null).shouldNotBeNull().isPicked shouldBe true
    }

    @Test
    fun `Subtitle is deleted with the download, and isn't written to a deleted one`() {
        store.save("1", dir(), first, "en", picked = false)
        val directory = dir()
        directory.delete()

        store.find("1", directory).shouldBeNull()
        store.save("1", directory, first, "en", picked = false).shouldBeNull()
        download.exists() shouldBe false
    }

    @Test
    fun `Other files in the download are left alone`() {
        File(download, "Ep 1.srt").writeText("mine")

        store.find("1", dir()).shouldBeNull()
        store.save("1", dir(), first, "en", picked = true)

        File(download, "Ep 1.srt").readText() shouldBe "mine"
        // A name the downloads take for a video or for an unfinished file
        sidecars().filter { it.endsWith(".mkv") || it.endsWith(".mp4") || it.endsWith(".tmp") }.shouldBeEmpty()
    }

    private fun dir(): UniFile = UniFile.fromFile(download)!!

    private fun sidecars() = download.list().orEmpty().filter { it.startsWith("online-subtitle") }
}
