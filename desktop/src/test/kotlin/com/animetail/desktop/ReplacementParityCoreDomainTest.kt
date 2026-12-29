package com.animetail.desktop

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.core.util.addOrRemove
import eu.kanade.core.util.fastFilterNot
import eu.kanade.core.util.insertSeparators
import eu.kanade.core.util.insertSeparatorsReversed
import eu.kanade.domain.items.chapter.model.applyFilters
import eu.kanade.domain.items.episode.model.applyFilters
import eu.kanade.tachiyomi.data.preference.SharedPreferencesDataStore
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.StatsRoute
import mihon.core.navigation.StorageRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.service.calculateChapterGap
import tachiyomi.domain.items.chapter.service.missingChaptersCount
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.service.calculateEpisodeGap
import tachiyomi.domain.items.episode.service.missingEntriesCount
import tachiyomi.domain.library.service.isExpectedReleaseDay as domainIsExpectedReleaseDay
import tachiyomi.domain.library.service.isNothingDue as domainIsNothingDue
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Parity tests verifying Group 4 core/domain/util/preference/navigation/i18n
 * replacements against real Android domain/core implementations (zero DesktopDatabase).
 */
class ReplacementParityCoreDomainTest {

    @Test
    fun desktopSmartUpdateScheduleMatchesAndroidDomainReleaseDayAndNothingDue() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 29)
        val cases = listOf(
            0L to 7,
            today.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli() to 7,
            today.minusDays(8).atStartOfDay(zone).toInstant().toEpochMilli() to 7,
            today.minusDays(5).atStartOfDay(zone).toInstant().toEpochMilli() to 7,
            today.minusDays(14).atStartOfDay(zone).toInstant().toEpochMilli() to 7,
            today.minusDays(10).atStartOfDay(zone).toInstant().toEpochMilli() to 0,
        )
        for ((uploadMillis, interval) in cases) {
            val androidRes = domainIsExpectedReleaseDay(uploadMillis, interval, today, zone)
            val desktopRes = SmartUpdateSchedule.isExpectedReleaseDay(uploadMillis, interval, today, zone)
            assertEquals(androidRes, desktopRes, "Mismatch for upload=$uploadMillis interval=$interval")
        }

        for (queued in 0..2) {
            for (skipped in 0..3) {
                assertEquals(
                    domainIsNothingDue(queued, skipped),
                    SmartUpdateSchedule.isNothingDue(queued, skipped),
                    "Mismatch for queued=$queued skipped=$skipped",
                )
            }
        }
    }

    @Test
    fun domainMissingChaptersAndMissingEpisodesGapMathMatchesExpectations() {
        assertEquals(0, emptyList<Double>().missingChaptersCount())
        assertEquals(0, listOf(-1.0, 1.0, 2.0, 2.5, 3.0).missingChaptersCount())
        assertEquals(2, listOf(1.0, 2.0, 5.0).missingChaptersCount())
        assertEquals(2, calculateChapterGap(5.0, 2.0))
        assertEquals(0, calculateChapterGap(-1.0, 2.0))

        assertEquals(0, emptyList<Double>().missingEntriesCount())
        assertEquals(1, listOf(1.0, 2.0, 4.0).missingEntriesCount())
        assertEquals(1, calculateEpisodeGap(4.0, 2.0))
        assertEquals(0, calculateEpisodeGap(4.0, -1.0))

        val ch2 = Chapter.create().copy(id = 1L, chapterNumber = 2.0)
        val ch5 = Chapter.create().copy(id = 2L, chapterNumber = 5.0)
        assertEquals(2, calculateChapterGap(ch5, ch2))

        val ep2 = Episode.create().copy(id = 1L, episodeNumber = 2.0)
        val ep4 = Episode.create().copy(id = 2L, episodeNumber = 4.0)
        assertEquals(1, calculateEpisodeGap(ep4, ep2))
    }

    @Test
    fun domainChapterFilterAndEpisodeFilterRespectReadSeenAndBookmarkFlags() {
        val manga = Manga.create().copy(
            id = 1L,
            source = 10L,
            ogTitle = "Berserk",
            chapterFlags = Manga.CHAPTER_SHOW_UNREAD or Manga.CHAPTER_SHOW_BOOKMARKED,
        )
        val chapters = listOf(
            Chapter.create().copy(id = 1L, name = "Ch 1", read = true, bookmark = true),
            Chapter.create().copy(id = 2L, name = "Ch 2", read = false, bookmark = true),
            Chapter.create().copy(id = 3L, name = "Ch 3", read = false, bookmark = false),
        )
        val filteredCh = chapters.applyFilters(manga = manga, downloadedOnly = false)
        assertEquals(listOf(2L), filteredCh.map { it.id })

        val anime = Anime.create().copy(
            id = 2L,
            source = 20L,
            ogTitle = "Cowboy Bebop",
            episodeFlags = Anime.EPISODE_SHOW_UNSEEN or Anime.EPISODE_SHOW_BOOKMARKED,
        )
        val episodes = listOf(
            Episode.create().copy(id = 10L, name = "Ep 1", seen = true, bookmark = true),
            Episode.create().copy(id = 11L, name = "Ep 2", seen = false, bookmark = true),
            Episode.create().copy(id = 12L, name = "Ep 3", seen = false, bookmark = false),
        )
        val filteredEp = episodes.applyFilters(anime = anime, downloadedOnly = false)
        assertEquals(listOf(11L), filteredEp.map { it.id })
    }

    @Test
    fun androidPreferenceStoreAndSharedPreferencesDataStoreMatchInMemoryPreferenceStore() {
        val tempDir = Files.createTempDirectory("animetail-pref-parity-").toFile()
        try {
            val diskStore = AndroidPreferenceStore(File(tempDir, "prefs.json"))
            val memStore = InMemoryPreferenceStore()
            val adapter = SharedPreferencesDataStore(diskStore)

            // Default values match between disk-backed AndroidPreferenceStore and InMemoryPreferenceStore
            assertEquals(memStore.getString("missing", "def").get(), diskStore.getString("missing", "def").get())
            assertEquals(memStore.getInt("n", 42).get(), diskStore.getInt("n", 42).get())
            assertEquals(memStore.getBoolean("b", true).get(), diskStore.getBoolean("b", true).get())

            // Round-trip through SharedPreferencesDataStore persists to diskStore
            adapter.putString("token", "abc123")
            adapter.putBoolean("enabled", true)
            adapter.putInt("retries", 3)
            adapter.putLong("ts", 999999L)
            adapter.putFloat("scale", 1.5f)
            adapter.putStringSet("tags", setOf("a", "b"))

            assertEquals("abc123", adapter.getString("token"))
            assertTrue(adapter.getBoolean("enabled"))
            assertEquals(3, adapter.getInt("retries"))
            assertEquals(999999L, adapter.getLong("ts"))
            assertEquals(1.5f, adapter.getFloat("scale"))
            assertEquals(setOf("a", "b"), adapter.getStringSet("tags"))

            // Reload from disk verifies persistence
            val reloaded = SharedPreferencesDataStore(AndroidPreferenceStore(File(tempDir, "prefs.json")))
            assertEquals("abc123", reloaded.getString("token"))
            assertEquals(setOf("a", "b"), reloaded.getStringSet("tags"))

            adapter.putString("token", null)
            assertNull(adapter.getString("token", null))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun navigatorAndCollectionUtilsMatchAndroidStackAndListSemantics() {
        // Navigator back-stack parity
        val stack = androidx.compose.runtime.mutableStateListOf<NavKey>(HomeRoute)
        val nav = Navigator(stack)
        assertEquals(HomeRoute, nav.current)
        assertFalse(nav.canPop)

        nav.push(CategoryRoute)
        nav.push(CategoryRoute) // duplicate top ignored
        assertEquals(2, nav.routes.size)
        nav.push(StatsRoute)
        assertEquals(StatsRoute, nav.current)
        assertEquals(CategoryRoute, nav.previous)
        assertTrue(nav.canPop)

        nav.replace(StorageRoute)
        assertEquals(StorageRoute, nav.current)
        assertEquals(3, nav.routes.size)

        assertTrue(nav.popTo { it == CategoryRoute })
        assertEquals(CategoryRoute, nav.current)
        nav.popToRoot()
        assertEquals(HomeRoute, nav.current)
        assertFalse(nav.pop())

        // CollectionUtils parity
        val sep = listOf("a1", "a2", "b1").insertSeparators { before, after ->
            if (before != null && after != null && before.first() != after.first()) "---" else null
        }
        assertEquals(listOf("a1", "a2", "---", "b1"), sep)

        val sepRev = listOf("a1", "a2", "b1").insertSeparatorsReversed { before, after ->
            if (before != null && after != null && before.first() != after.first()) "---" else null
        }
        assertEquals(listOf("a1", "a2", "---", "b1"), sepRev)

        val set = hashSetOf("x")
        set.addOrRemove("y", true)
        set.addOrRemove("x", false)
        assertEquals(setOf("y"), set)
        assertEquals(listOf(2, 4), listOf(1, 2, 3, 4).fastFilterNot { it % 2 == 1 })
    }

    @Test
    fun desktopExtraStringsSpanishFallbacksAndPluralsWorkWithoutBreakingAndroidStrings() {
        val es = LocaleManager.forLanguage("es")
        val en = LocaleManager.forLanguage("en")

        // Spanish fallback keys added for Android base keys absent from values-es/strings.xml
        assertEquals("Tema de la ficha", es.get("pref_anime_info"))
        assertEquals("Opciones de TorrServer", es.get("pref_player_torrents_summary"))
        assertEquals("Desconectado", es.get("desktop_cast_status_disconnected"))
        assertEquals("Disconnected", en.get("desktop_cast_status_disconnected"))

        // Spanish plural fallback for missing_items
        assertEquals("Falta 1 episodio", es.plural("missing_items", 1, 1))
        assertEquals("Faltan 3 episodios", es.plural("missing_items", 3, 3))

        // Android's existing Spanish plural (missing_chapters) remains untouched
        assertEquals("Falta 1 capítulo", es.plural("missing_chapters", 1, 1))
        assertEquals("Faltan 2 capítulos", es.plural("missing_chapters", 2, 2))
    }
}
