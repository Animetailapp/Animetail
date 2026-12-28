package eu.kanade.tachiyomi.data.download.anime

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Test

class HlsPartKeysTest {

    private val plain = "#EXTM3U\n#EXTINF:6.0,"

    private fun key(playlist: String, entries: List<String>, entry: Int = 0, text: String = plain): String? {
        val keys = HlsPartKeys()
        val urls = entries.map { it.toHttpUrl() }
        keys.addInput(playlist.toHttpUrl())
        keys.addPlaylist(playlist.toHttpUrl(), text, urls)
        return keys[urls[entry]]
    }

    private fun signed(token: String) = listOf(
        "https://a.example/hls/1.ts?t=$token",
        "https://a.example/hls/2.ts?t=$token",
    )

    @Test
    fun `a segment signed again is the same segment`() {
        key("https://a.example/hls/index.m3u8?t=old", signed("old")) shouldBe
            key("https://b.example/hls/index.m3u8?t=new", signed("new"))
    }

    @Test
    fun `segments told apart only by their query keep it`() {
        val entries = listOf("https://a.example/get?n=1", "https://a.example/get?n=2")

        key("https://a.example/index.m3u8", entries, 0) shouldNotBe key("https://a.example/index.m3u8", entries, 1)
    }

    @Test
    fun `an encrypted segment signed again is another one`() {
        val text = "#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"key\"\n#EXTINF:6.0,"

        key("https://a.example/hls/index.m3u8", signed("old"), text = text) shouldNotBe
            key("https://a.example/hls/index.m3u8", signed("new"), text = text)
    }

    @Test
    fun `the same segment names in two qualities are different segments`() {
        val keys = HlsPartKeys()
        val master = "https://a.example/master.m3u8".toHttpUrl()
        val qualities = listOf("https://a.example/v?q=1080".toHttpUrl(), "https://a.example/v?q=720".toHttpUrl())
        val segments = listOf("https://a.example/1.ts?q=1080".toHttpUrl(), "https://a.example/1.ts?q=720".toHttpUrl())
        keys.addInput(master)
        keys.addPlaylist(master, "#EXTM3U", qualities)
        qualities.zip(segments).forEach { (quality, segment) -> keys.addPlaylist(quality, plain, listOf(segment)) }

        keys[segments[0]] shouldNotBe keys[segments[1]]
    }

    @Test
    fun `a video file has no key`() {
        val keys = HlsPartKeys()
        val video = "https://a.example/video.mp4".toHttpUrl()
        keys.addInput(video)

        keys[video].shouldBeNull()
    }
}
