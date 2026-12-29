package eu.kanade.tachiyomi.data.subtitle

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.charset.Charset

class SubtitleTextTest {

    @ParameterizedTest
    @CsvSource(
        "Привет мир, windows-1251, ru",
        "Zażółć gęślą, windows-1250, pol",
        "¿Qué pasó?, windows-1252, es",
        "Γειά σου, windows-1253, el",
        "مرحبا, windows-1256, ar",
        "こんにちは, Shift_JIS, ja",
        "안녕하세요, EUC-KR, ko",
        "你好世界, GB18030, zh-CN",
        "你好世界, Big5, zh-TW",
    )
    fun `Legacy encoding of the language is read`(text: String, encoding: String, language: String) {
        SubtitleText.decode(text.toByteArray(Charset.forName(encoding)), null, language) shouldBe text
    }

    @Test
    fun `Unicode is recognized whatever was declared`() {
        SubtitleText.decode("é你".toByteArray(), "windows-1252", "ru") shouldBe "é你"
        SubtitleText.decode("\uFEFFé".toByteArray(), null, "ru") shouldBe "é"
        SubtitleText.decode("\uFEFFé你".toByteArray(Charsets.UTF_16LE), null, "ru") shouldBe "é你"
        SubtitleText.decode("\uFEFFé你".toByteArray(Charsets.UTF_16BE), null, "ru") shouldBe "é你"
    }

    @Test
    fun `Declared encoding comes before the language's`() {
        val bytes = "Привет".toByteArray(Charset.forName("KOI8-R"))

        SubtitleText.decode(bytes, "KOI8-R", "ru") shouldBe "Привет"
        // One that doesn't exist is ignored
        SubtitleText.decode("Привет".toByteArray(Charset.forName("windows-1251")), "bogus?", "ru") shouldBe "Привет"
    }

    @Test
    fun `Line endings are normalized`() {
        SubtitleText.decode("a\r\nb\rc\n".toByteArray(), null, "en") shouldBe "a\nb\nc\n"
    }
}
