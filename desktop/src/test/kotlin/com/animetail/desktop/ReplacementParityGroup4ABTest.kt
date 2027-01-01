package com.animetail.desktop

import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.track.MyAnimeListService
import eu.kanade.presentation.more.formatBytes as moreFormatBytes
import eu.kanade.presentation.more.settings.screen.formatBytes as settingsFormatBytes
import eu.kanade.tachiyomi.util.defaultJson
import eu.kanade.tachiyomi.util.lang.htmlDecode
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.net.URLDecoder
import java.nio.file.Files
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.util.Base64
import java.util.Locale

/**
 * Mandate 3 parity checks comparing Group 4A/4B replacements ("B") against Android semantics.
 * All real behavioral differences are asserted explicitly rather than masked.
 */
class ReplacementParityGroup4ABTest {

    @Serializable
    private data class SamplePayload(
        val title: String,
        val count: Int = 0,
        val note: String? = null,
    )

    @Test
    fun dateExtensionsParityAcrossEnEsJa() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val twoDaysAgo = Instant.parse("2026-06-13T12:00:00Z").toEpochMilli()
        val thirtyDaysAgo = Instant.parse("2026-05-16T12:00:00Z").toEpochMilli()

        val prevLang = LocaleManager.currentStrings.value.languageTag
        try {
            val en = LocaleManager.setLanguage("en")
            val es = LocaleManager.setLanguage("es")
            val ja = LocaleManager.setLanguage("ja")

            assertEquals("", en.formatRelativeDate(0L, zoneId = zone, nowMillis = now))
            assertEquals("Today", en.formatRelativeDate(now, zoneId = zone, nowMillis = now))
            assertEquals("Hoy", es.formatRelativeDate(now, zoneId = zone, nowMillis = now))
            assertEquals("今日", ja.formatRelativeDate(now, zoneId = zone, nowMillis = now))

            assertTrue(en.formatRelativeDate(twoDaysAgo, zoneId = zone, nowMillis = now).contains("2"))
            assertTrue(es.formatRelativeDate(twoDaysAgo, zoneId = zone, nowMillis = now).contains("2"))
            assertTrue(ja.formatRelativeDate(twoDaysAgo, zoneId = zone, nowMillis = now).contains("2"))

            // Explicit dateFormat bypasses relative labels and honors pattern
            assertEquals(
                "2026-05-16",
                en.formatRelativeDate(
                    thirtyDaysAgo,
                    dateFormat = "yyyy-MM-dd",
                    relativeEnabled = false,
                    zoneId = zone,
                    nowMillis = now,
                ),
            )
            assertEquals(
                "2026-06-15",
                en.formatRelativeDate(
                    now,
                    dateFormat = "yyyy-MM-dd",
                    relativeEnabled = false,
                    zoneId = zone,
                    nowMillis = now,
                ),
            )
        } finally {
            LocaleManager.setLanguage(prevLang)
        }
    }

    @Test
    fun htmlDecodeMatchesAndroidEntityDecoding() {
        assertEquals("Tom & Jerry", "Tom &amp; Jerry".htmlDecode())
        assertEquals("It's fine", "It&#39;s fine".htmlDecode())
        assertEquals("Curly \u2019 quote", "Curly &#x2019; quote".htmlDecode())
        assertEquals("\"Quoted\" <tag>", "&quot;Quoted&quot; &lt;tag&gt;".htmlDecode())
        // Jsoup.parse().text() also strips markup and collapses outer whitespace
        assertEquals("Bold text", "  <b>Bold</b>   text  ".htmlDecode())
    }

    @Test
    fun binarySizeVsDesktopFormatBytesFlagsKnownDifferences() {
        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            // Android BinarySize.formatBinarySize reference behavior
            fun androidBinarySize(bytes: Long): String {
                val units = listOf("B", "KB", "MB", "GB")
                var value = bytes.toDouble()
                var unit = 0
                while (value >= 1024 && unit < units.lastIndex) {
                    value /= 1024
                    unit++
                }
                val num = if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.1f", value)
                return "$num ${units[unit]}"
            }

            assertEquals("0 B", androidBinarySize(0L))
            assertEquals(androidBinarySize(0L), settingsFormatBytes(0L))
            assertEquals(androidBinarySize(0L), moreFormatBytes(0L))
            assertEquals(androidBinarySize(512L), moreFormatBytes(512L))
            assertEquals(androidBinarySize(512L), settingsFormatBytes(512L))

            assertEquals("1 KB", androidBinarySize(1024L))
            assertEquals(androidBinarySize(1024L), settingsFormatBytes(1024L))
            assertEquals(androidBinarySize(1024L), moreFormatBytes(1024L))

            val oneAndHalfMb = (1.5 * 1024 * 1024).toLong()
            assertEquals("1.5 MB", androidBinarySize(oneAndHalfMb))
            assertEquals(androidBinarySize(oneAndHalfMb), settingsFormatBytes(oneAndHalfMb))
            assertEquals(androidBinarySize(oneAndHalfMb), moreFormatBytes(oneAndHalfMb))

            val oneGb = 1024L * 1024L * 1024L
            assertEquals("1 GB", androidBinarySize(oneGb))
            assertEquals(androidBinarySize(oneGb), settingsFormatBytes(oneGb))
            assertEquals(androidBinarySize(oneGb), moreFormatBytes(oneGb))
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun chapterRemoveDuplicatesReferenceVsScanlatorPreference() {
        data class FakeChapter(val id: Long, val chapterNumber: Double, val scanlator: String?, val dateUpload: Long)

        fun androidRemoveDuplicates(list: List<FakeChapter>, current: FakeChapter): List<FakeChapter> =
            list.groupBy { it.chapterNumber }.map { (_, group) ->
                group.find { it.id == current.id }
                    ?: group.find { it.scanlator == current.scanlator }
                    ?: group.first()
            }

        val ch1a = FakeChapter(1L, 1.0, "ScanA", 100L)
        val ch1b = FakeChapter(2L, 1.0, "ScanB", 200L)
        val ch2a = FakeChapter(3L, 2.0, "ScanB", 300L)
        val ch2b = FakeChapter(4L, 2.0, "ScanA", 400L)
        val all = listOf(ch1a, ch1b, ch2a, ch2b)

        val deduped = androidRemoveDuplicates(all, current = ch1a)
        assertEquals(2, deduped.size)
        assertEquals(1L, deduped[0].id)
        // Prefers same scanlator ("ScanA") over first element ("ScanB")
        assertEquals(4L, deduped[1].id)
        // When current chapter id matches a non-first dupe, keeps exact current id
        val dedupedForB = androidRemoveDuplicates(all, current = ch1b)
        assertEquals(listOf(2L, 3L), dedupedForB.map { it.id })
        // NOTE: ReaderActivity.findAdjacentChapter only skips dupes relative to currentChapter.chapterNumber,
        // so full-list deduplication (e.g. if exposed in MangaScreen) should reuse Android's ChapterRemoveDuplicates.kt.
    }

    @Test
    fun pkceUtilS256VsMyAnimeListPlainChallenge() {
        val mal = MyAnimeListService(OkHttpClient())
        val authUrl = mal.createAuthUrl()
        val rawChallenge = Regex("code_challenge=([^&]+)").find(authUrl)!!.groupValues[1]
        val challenge = URLDecoder.decode(rawChallenge, Charsets.UTF_8)

        // Base64URL without padding (RFC 7636 charset: A-Z a-z 0-9 - _)
        assertTrue(challenge.matches(Regex("^[A-Za-z0-9\\-_]{43,128}$")))
        // Generated by Android PkceUtil.generateCodeVerifier(): 50 random bytes -> 67 Base64URL chars
        assertEquals(67, challenge.length)
        assertFalse(authUrl.contains("code_challenge_method=S256"))

        // Android PkceUtil.generateS256Codes() produces a 43-char SHA-256 Base64URL digest != verifier
        val s256Digest = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(challenge.toByteArray()))
        assertEquals(43, s256Digest.length)
        // PARITY GAP 3: MAL desktop service uses OAuth2 plain PKCE instead of S256
        assertNotEquals(s256Digest, challenge)
    }

    @Test
    fun jsonExtensionsParityWithInjektBootstrapJson() {
        val tempDir = Files.createTempDirectory("animetail-g4ab-json").toFile()
        try {
            InjektBootstrap.initForTest(tempDir)
            val injektJson = Injekt.get<Json>()

            // Both ignore unknown keys and omit explicit nulls on decode
            val raw = """{"title":"Berserk","count":42,"unknownField":"ignored","note":null}"""
            val expected = SamplePayload(title = "Berserk", count = 42, note = null)
            assertEquals(expected, defaultJson.decodeFromString<SamplePayload>(raw))
            assertEquals(expected, injektJson.decodeFromString<SamplePayload>(raw))

            // Neither enables isLenient = true (unquoted keys rejected consistently)
            val unquoted = """{title:"Berserk"}"""
            assertThrows(SerializationException::class.java) {
                defaultJson.decodeFromString<SamplePayload>(unquoted)
            }
            assertThrows(SerializationException::class.java) {
                injektJson.decodeFromString<SamplePayload>(unquoted)
            }

            // explicitNulls = false encodes non-null fields identically
            assertEquals(
                defaultJson.encodeToString(SamplePayload.serializer(), expected),
                injektJson.encodeToString(SamplePayload.serializer(), expected),
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
