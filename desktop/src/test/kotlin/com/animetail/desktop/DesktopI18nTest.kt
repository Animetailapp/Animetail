package com.animetail.desktop

import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.formatDateWithPattern
import com.animetail.desktop.i18n.supportedAppLanguages
import com.animetail.desktop.ui.DesktopRoute
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class DesktopI18nTest {

    @Test
    fun `switching between English Spanish and Japanese updates core navigation and window titles`() {
        val en = LocaleManager.forLanguage("en")
        val es = LocaleManager.forLanguage("es")
        val ja = LocaleManager.forLanguage("ja")

        en.get("label_settings") shouldBe "Settings"
        es.get("label_settings") shouldNotBe "Settings"
        ja.get("label_settings") shouldNotBe "Settings"

        en.get("desktop_shortcuts") shouldBe "Keyboard shortcuts"
        es.get("desktop_shortcuts") shouldBe "Atajos de teclado"
        ja.get("desktop_shortcuts") shouldNotBe "Keyboard shortcuts"

        val enTitle = buildWindowTitle(en, DesktopRoute.Settings())
        val esTitle = buildWindowTitle(es, DesktopRoute.Settings())
        val jaTitle = buildWindowTitle(ja, DesktopRoute.Settings())

        enTitle shouldContain "Animetail Desktop"
        enTitle shouldContain en.get("label_settings")
        esTitle shouldContain es.get("label_settings")
        jaTitle shouldContain ja.get("label_settings")
        esTitle shouldNotBe enTitle
        jaTitle shouldNotBe enTitle
    }

    @Test
    fun `supportedAppLanguages includes System Default first and all 15 core desktop locales`() {
        val options = supportedAppLanguages(Locale.ENGLISH)
        options.first().langTag shouldBe ""

        val tags = options.map { it.langTag }
        tags shouldContainAll listOf(
            "en",
            "es",
            "pt-BR",
            "fr",
            "de",
            "it",
            "ja",
            "ko",
            "zh-CN",
            "ru",
            "in",
            "tr",
            "pl",
            "ar",
            "vi",
        )
    }

    @Test
    fun `all 72 Android locale folders are discovered and load without error`() {
        val folders = LocaleManager.discoveredAndroidLocaleFolders()
        folders.size shouldBeGreaterThanOrEqual 72

        val tags = LocaleManager.availableLanguageTags()
        tags.size shouldBeGreaterThanOrEqual 70

        val failed = mutableListOf<String>()
        tags.forEach { tag ->
            runCatching {
                val loaded = LocaleManager.forLanguage(tag)
                loaded.hasKey("label_settings").shouldBeTrue()
                loaded.get("label_settings").isNotBlank().shouldBeTrue()
            }.onFailure { err ->
                failed.add("$tag: ${err.message}")
            }
        }
        failed.shouldBeEmpty()
    }

    @Test
    fun `live language switching updates LocaleManager tr and trOrDefault immediately`() {
        val prev = LocaleManager.currentStrings.value.languageTag
        try {
            LocaleManager.setLanguage("en")
            LocaleManager.tr("label_settings") shouldBe "Settings"
            LocaleManager.tr("desktop_confirm_exit") shouldBe "Exit Animetail Desktop?"
            LocaleManager.trOrDefault("nonexistent_live_key", "Fallback") shouldBe "Fallback"

            LocaleManager.setLanguage("es")
            LocaleManager.tr("desktop_confirm_exit") shouldBe "¿Salir de Animetail Desktop?"
            LocaleManager.tr("desktop_tray_exit") shouldBe "Salir"

            LocaleManager.setLanguage("ar")
            LocaleManager.currentStrings.value.isRtl.shouldBeTrue()
            LocaleManager.tr("desktop_tray_exit") shouldNotBe "Exit"
        } finally {
            LocaleManager.setLanguage(prev)
        }
    }

    @Test
    fun `desktop_confirm_exit is distinct from Android confirm_exit horizontal seek key`() {
        val en = LocaleManager.forLanguage("en")
        en.get("desktop_confirm_exit") shouldBe "Exit Animetail Desktop?"
        en.get("confirm_exit") shouldNotBe en.get("desktop_confirm_exit")
    }

    @Test
    fun `unknown locale falls back cleanly to English base resources`() {
        val fallback = LocaleManager.forLanguage("zz-ZZ")
        fallback.get("label_settings") shouldBe "Settings"
        fallback.get("desktop_shortcuts") shouldBe "Keyboard shortcuts"
        fallback.getOrDefault("nonexistent_key_12345", "FallbackText") shouldBe "FallbackText"
    }

    @Test
    fun `rtl detection for ar he iw fa ur sdh and indonesian alias normalization work correctly`() {
        listOf("ar", "he", "iw", "fa", "ur", "sdh").forEach { tag ->
            LocaleManager.forLanguage(tag).isRtl.shouldBeTrue()
        }
        listOf("en", "es", "fr", "de", "ja", "ko", "zh-CN").forEach { tag ->
            LocaleManager.forLanguage(tag).isRtl.shouldBeFalse()
        }

        val idStrings = LocaleManager.forLanguage("id")
        val inStrings = LocaleManager.forLanguage("in")
        idStrings.languageTag shouldBe "in"
        inStrings.languageTag shouldBe "in"
        idStrings.get("desktop_shortcuts") shouldBe inStrings.get("desktop_shortcuts")
    }

    @Test
    fun `no missing i18n keys referenced across desktop source tree`() {
        val en = LocaleManager.forLanguage("en")
        val srcRoot = listOf(
            File("src/main/kotlin"),
            File("desktop/src/main/kotlin"),
        ).firstOrNull { it.isDirectory }
            ?: error("Could not locate desktop/src/main/kotlin from ${File(".").absolutePath}")

        val lookupPattern = Regex(
            """\b(?:tr|stringRes|trOrDefault|LocaleManager\.tr|LocaleManager\.trOrDefault|""" +
                """strings\.get|strings\.getOrDefault|activeStrings\.get|activeStrings\.getOrDefault|""" +
                """currentStrings\.value\.get|currentStrings\.value\.getOrDefault)\s*\(\s*"([^"]+)"""",
        )
        val pluralPattern = Regex(
            """\b(?:pluralRes|LocaleManager\.plural|strings\.plural|activeStrings\.plural)\s*\(\s*"([^"]+)"""",
        )

        val missing = sortedSetOf<String>()
        srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText(Charsets.UTF_8)
                lookupPattern.findAll(text).forEach { match ->
                    val key = match.groupValues[1]
                    if (!en.hasKey(key)) {
                        val line = text.take(match.range.first).count { it == '\n' } + 1
                        missing.add("$key (${file.name}:$line)")
                    }
                }
                pluralPattern.findAll(text).forEach { match ->
                    val key = match.groupValues[1]
                    val formatted = en.plural(key, 2, 2)
                    if (formatted == "2" && key != "unknown") {
                        val line = text.take(match.range.first).count { it == '\n' } + 1
                        missing.add("plural:$key (${file.name}:$line)")
                    }
                }
            }

        missing.shouldBeEmpty()
    }

    @Test
    fun `parseStartupArgs recognizes animetail deep links and existing apk or backup files`() {
        val tmpApk = File.createTempFile("ext-test-", ".apk").apply { deleteOnExit() }
        val tmpBackup = File.createTempFile("bk-test-", ".tachibk").apply { deleteOnExit() }
        val parsed = parseStartupArgs(
            arrayOf(
                "animetail://library/manga",
                tmpApk.absolutePath,
                tmpBackup.absolutePath,
                "animetail://stream?url=https%3A%2F%2Fexample.com%2Fv.m3u8",
                "not-a-real-file.txt",
            ),
        )
        parsed.deepLinks.size shouldBe 2
        parsed.files.map { it.name } shouldBe listOf(tmpApk.name, tmpBackup.name)
    }

    @Test
    fun `formatTime respects 12h 24h default and global preferredTimeFormat`() {
        val zone = ZoneOffset.UTC
        val afternoon = ZonedDateTime.of(2026, 6, 15, 14, 5, 0, 0, zone).toInstant().toEpochMilli()
        val en = LocaleManager.forLanguage("en")
        val prevFormat = LocaleManager.preferredTimeFormat
        try {
            LocaleManager.setTimeFormat("")
            en.formatTime(afternoon, zone, "24h") shouldBe "14:05"
            en.formatTime(afternoon, zone, "12h").lowercase(Locale.ENGLISH) shouldContain "2:05"
            en.formatTime(afternoon, zone, "").isNotBlank().shouldBeTrue()
            en.formatTime(0L, zone, "24h") shouldBe ""

            LocaleManager.setTimeFormat("24h")
            en.formatTime(afternoon, zone) shouldBe "14:05"
            LocaleManager.formatTime(afternoon, zone) shouldBe "14:05"
            en.formatTime(afternoon, zone, "12h").lowercase(Locale.ENGLISH) shouldContain "2:05"

            LocaleManager.setTimeFormat("12h")
            en.formatTime(afternoon, zone).lowercase(Locale.ENGLISH) shouldContain "2:05"
            en.formatTime(afternoon, zone, "system").isNotBlank().shouldBeTrue()

            LocaleManager.formatTimePreview("24h", Locale.ENGLISH) shouldBe "14:30"
            LocaleManager.formatTimePreview("12h", Locale.ENGLISH).lowercase(Locale.ENGLISH) shouldContain "2:30"
        } finally {
            LocaleManager.setTimeFormat(prevFormat)
        }
    }

    @Test
    fun `formatRelativeDate respects relative timestamps and custom patterns across locales`() {
        val zone = ZoneOffset.UTC
        val now = ZonedDateTime.of(2026, 6, 15, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
        val sameDay = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val twoDaysAgo = ZonedDateTime.of(2026, 6, 13, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val oldDate = ZonedDateTime.of(2025, 11, 5, 12, 0, 0, 0, zone).toInstant().toEpochMilli()

        val en = LocaleManager.forLanguage("en")
        val es = LocaleManager.forLanguage("es")

        val enToday = en.formatRelativeDate(
            sameDay,
            dateFormat = "yyyy-MM-dd",
            relativeEnabled = true,
            zoneId = zone,
            nowMillis = now,
        )
        val esToday = es.formatRelativeDate(
            sameDay,
            dateFormat = "yyyy-MM-dd",
            relativeEnabled = true,
            zoneId = zone,
            nowMillis = now,
        )
        enToday shouldBe "Today"
        esToday shouldNotBe "Today"

        val enRelative = en.formatRelativeDate(
            twoDaysAgo,
            dateFormat = "yyyy-MM-dd",
            relativeEnabled = true,
            zoneId = zone,
            nowMillis = now,
        )
        enRelative shouldContain "2"

        val enExact = en.formatRelativeDate(
            sameDay,
            dateFormat = "dd/MM/yyyy",
            relativeEnabled = false,
            zoneId = zone,
            nowMillis = now,
        )
        enExact shouldBe "15/06/2026"

        val oldIso = en.formatRelativeDate(
            oldDate,
            dateFormat = "yyyy-MM-dd",
            relativeEnabled = true,
            zoneId = zone,
            nowMillis = now,
        )
        oldIso shouldBe "2025-11-05"

        formatDateWithPattern(oldDate, "MM/dd/yyyy", Locale.ENGLISH) shouldNotBe ""
    }

    @Test
    fun `spanish theme style fallbacks never leak the English base labels`() {
        val en = LocaleManager.forLanguage("en")
        val es = LocaleManager.forLanguage("es")
        val styleKeys = listOf(
            "pref_theme_cover_based_style_tonalspot",
            "pref_theme_cover_based_style_neutral",
            "pref_theme_cover_based_style_vibrant",
            "pref_theme_cover_based_style_expressive",
            "pref_theme_cover_based_style_rainbow",
            "pref_theme_cover_based_style_fruitsalad",
            "pref_theme_cover_based_style_monochrome",
            "pref_theme_cover_based_style_fidelity",
            "pref_theme_cover_based_style_content",
        )

        styleKeys.forEach { key ->
            es.get(key) shouldNotBe en.get(key)
        }
        es.get("pref_theme_cover_based_style_tonalspot") shouldBe "Punto tonal"
        es.get("pref_panorama_cover") shouldBe "Portada panorámica"
        es.get("pref_top_align_cover") shouldBe "Alinear portada arriba"
        es.get("pref_player_subtitle_black_bars_summary") shouldBe
            "Mostrar los subtítulos en las barras negras cuando sea posible"
    }

    @Test
    fun `spanish desktop fallbacks cover extension download and category labels`() {
        val en = LocaleManager.forLanguage("en")
        val es = LocaleManager.forLanguage("es")
        val keys = listOf(
            "action_audio_language",
            "action_web_view",
            "content_warnings_info",
            "download_state_queued",
            "download_summary_queued",
            "ext_content_warning_mixed",
            "ext_content_warning_nsfw",
            "ext_content_warning_safe",
            "ext_not_loaded_dialog",
            "extensionStores",
            "extensionStoresScreen.addStore.title",
            "extensionStoresScreen.addStoreInput.inputLabel",
            "extensionStoresScreen.deleteStore.body",
            "extensionStoresScreen.deleteStore.title",
            "extensionStoresScreen.emptyLabel",
            "latest",
            "player_gesture_seek_indicator",
            "pref_allowed_content_warnings",
            "pref_apply_content_warnings_to_installed",
            "pref_apply_content_warnings_to_installed_summary",
            "pref_category_extensions",
            "pref_enable_chapter_name_hash_details",
            "pref_filter_update_categories_details",
            "pref_player_torrents_proxy_url_dialog",
            "refresh_tracker_profile",
            "secret_categories_unlock_title",
            "upcoming",
        )
        val technicalValues = setOf(
            "action_web_view",
            "ext_content_warning_nsfw",
            "player_gesture_seek_indicator",
        )

        keys.forEach { key ->
            if (key in technicalValues) {
                es.get(key) shouldBe en.get(key)
            } else {
                es.get(key) shouldNotBe en.get(key)
            }
        }
        es.get("extensionStoresScreen.deleteStore.body") shouldContain "tienda de extensiones"
    }

    @Test
    fun `DesktopSettings enum localized labels adapt to active locale`() {
        val en = LocaleManager.forLanguage("en")
        val es = LocaleManager.forLanguage("es")

        DesktopThemeMode.DARK.localizedLabel(en) shouldNotBe DesktopThemeMode.DARK.localizedLabel(es)
        SkipMode.AUTO.localizedLabel(en) shouldBe "Auto skip"
        SkipMode.AUTO.localizedLabel(es) shouldBe "Automático"
        LibraryDisplayMode.LIST.localizedLabel(en) shouldNotBe ""
        buildWindowTitle(en, DesktopRoute.Library(MediaType.ANIME)) shouldContain "Anime"
    }
}
