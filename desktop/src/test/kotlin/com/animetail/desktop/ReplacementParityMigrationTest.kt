package com.animetail.desktop

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.MigrationFlags
import eu.kanade.tachiyomi.ui.browse.anime.migration.AnimeMigrationFlags
import eu.kanade.tachiyomi.ui.browse.manga.migration.MangaMigrationFlags
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import mihon.domain.migration.models.MigrationFlag
import mihon.feature.migration.list.AnimeMigrationListViewModel
import mihon.feature.migration.list.MangaMigrationListViewModel
import mihon.feature.migration.list.models.MigratingAnime
import mihon.feature.migration.list.models.MigratingManga
import mihon.feature.migration.list.search.SmartAnimeSourceSearchEngine
import mihon.feature.migration.list.search.SmartSourceSearchEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Proves parity of 3C "reemplazado" migration wrappers/config/viewmodels against Android's
 * pure-JVM [MigrationFlag] and unified desktop migration stack (zero DesktopDatabase references).
 */
class ReplacementParityMigrationTest {

    @Test
    fun migrationFlagBitmaskParityAcrossAndroidAndDesktopFlags() {
        // Android MigrationFlag round-trip
        val allAndroid = setOf(
            MigrationFlag.CHAPTER,
            MigrationFlag.CATEGORY,
            MigrationFlag.CUSTOM_COVER,
            MigrationFlag.NOTES,
            MigrationFlag.REMOVE_DOWNLOAD,
        )
        val combinedBit = MigrationFlag.toBit(allAndroid)
        assertEquals(allAndroid, MigrationFlag.fromBit(combinedBit))
        assertEquals(0, MigrationFlag.toBit(emptySet()))
        assertTrue(MigrationFlag.fromBit(0).isEmpty())

        // Exact 1:1 bitmask parity across Android MigrationFlag and desktop Anime/MangaMigrationFlags
        assertEquals(MigrationFlag.CHAPTER.flag, AnimeMigrationFlags.EPISODES)
        assertEquals(MigrationFlag.CHAPTER.flag, MangaMigrationFlags.CHAPTERS)
        assertEquals(MigrationFlag.CATEGORY.flag, AnimeMigrationFlags.CATEGORIES)
        assertEquals(MigrationFlag.CATEGORY.flag, MangaMigrationFlags.CATEGORIES)
        assertEquals(0b00100, AnimeMigrationFlags.CUSTOM_BACKGROUND)
        assertEquals(MigrationFlag.CUSTOM_COVER.flag, AnimeMigrationFlags.CUSTOM_COVER)
        assertEquals(MigrationFlag.CUSTOM_COVER.flag, MangaMigrationFlags.CUSTOM_COVER)
        assertEquals(MigrationFlag.REMOVE_DOWNLOAD.flag, AnimeMigrationFlags.DELETE_DOWNLOADED)
        assertEquals(MigrationFlag.REMOVE_DOWNLOAD.flag, MangaMigrationFlags.DELETE_DOWNLOADED)
        assertEquals(MigrationFlag.NOTES.flag, AnimeMigrationFlags.NOTES)
        assertEquals(MigrationFlag.NOTES.flag, MangaMigrationFlags.NOTES)

        // Helper predicates on AnimeMigrationFlags & MangaMigrationFlags
        val animeMask = AnimeMigrationFlags.EPISODES or
            AnimeMigrationFlags.CATEGORIES or
            AnimeMigrationFlags.CUSTOM_BACKGROUND or
            AnimeMigrationFlags.NOTES
        assertTrue(AnimeMigrationFlags.hasEpisodes(animeMask))
        assertTrue(AnimeMigrationFlags.hasCategories(animeMask))
        assertTrue(AnimeMigrationFlags.hasCustomBackground(animeMask))
        assertTrue(AnimeMigrationFlags.hasNotes(animeMask))
        assertFalse(AnimeMigrationFlags.hasCustomCover(animeMask))
        assertFalse(AnimeMigrationFlags.hasDeleteDownloaded(animeMask))

        val mangaMask = MangaMigrationFlags.CHAPTERS or
            MangaMigrationFlags.CUSTOM_COVER or
            MangaMigrationFlags.DELETE_DOWNLOADED
        assertTrue(MangaMigrationFlags.hasChapters(mangaMask))
        assertTrue(MangaMigrationFlags.hasCustomCover(mangaMask))
        assertTrue(MangaMigrationFlags.hasDeleteDownloaded(mangaMask))
        assertFalse(MangaMigrationFlags.hasNotes(mangaMask))
    }

    @Test
    fun smartSourceSearchEngineMatchesRegularAndDeepQueriesIdenticallyForAnimeAndManga() = runBlocking {
        val mangaEngine = SmartSourceSearchEngine()
        val animeEngine = SmartAnimeSourceSearchEngine()

        val cowboyAnime =
            MediaEntry(id = 1, mediaType = MediaType.ANIME, sourceId = 20L, url = "/a/1", title = "Cowboy Bebop")
        val trigunAnime =
            MediaEntry(id = 2, mediaType = MediaType.ANIME, sourceId = 20L, url = "/a/2", title = "Trigun")
        val berserkManga =
            MediaEntry(id = 3, mediaType = MediaType.MANGA, sourceId = 30L, url = "/m/1", title = "Berserk")
        val claymoreManga =
            MediaEntry(id = 4, mediaType = MediaType.MANGA, sourceId = 30L, url = "/m/2", title = "Claymore")

        val regularAnime = animeEngine.searchRegular({ listOf(trigunAnime, cowboyAnime) }, "Cowboy Bebop")
        val regularManga = mangaEngine.searchRegular({ listOf(claymoreManga, berserkManga) }, "Berserk")
        assertEquals(cowboyAnime, regularAnime)
        assertEquals(berserkManga, regularManga)

        // Deep search strips bracketed tags like "(TV)" / "[Uncensored]"
        val deepAnime = animeEngine.searchDeep(
            { query ->
                if (query.contains("cowboy", ignoreCase = true)) listOf(cowboyAnime, trigunAnime) else emptyList()
            },
            "Cowboy Bebop (TV) [1080p]",
        )
        val deepManga = mangaEngine.searchDeep(
            { query ->
                if (query.contains("berserk", ignoreCase = true)) listOf(berserkManga, claymoreManga) else emptyList()
            },
            "Berserk [Official]",
        )
        assertEquals(cowboyAnime, deepAnime)
        assertEquals(berserkManga, deepManga)

        // Unrelated candidates fail the similarity threshold
        val noMatch = mangaEngine.searchRegular({ listOf(claymoreManga, berserkManga) }, "Completely Different Series")
        assertNull(noMatch)
    }

    @Test
    fun animeMigrationListViewModelSearchesSkipsAndMigratesEntriesEndToEnd() = runBlocking {
        val src1 =
            MediaEntry(id = 10, mediaType = MediaType.ANIME, sourceId = 1L, url = "/old/1", title = "Steins;Gate")
        val src2 =
            MediaEntry(id = 11, mediaType = MediaType.ANIME, sourceId = 1L, url = "/old/2", title = "Missing Show")
        val src3 =
            MediaEntry(id = 12, mediaType = MediaType.ANIME, sourceId = 1L, url = "/old/3", title = "Mob Psycho 100")
        val dst1 =
            MediaEntry(id = 20, mediaType = MediaType.ANIME, sourceId = 2L, url = "/new/1", title = "Steins;Gate")
        val dst3 =
            MediaEntry(id = 22, mediaType = MediaType.ANIME, sourceId = 2L, url = "/new/3", title = "Mob Psycho 100")

        val migrated = mutableListOf<Triple<Long, Long, Boolean>>()
        val vm = AnimeMigrationListViewModel(
            searchAction = { q ->
                when {
                    q.contains("Steins", ignoreCase = true) -> listOf(dst1)
                    q.contains("Mob", ignoreCase = true) -> listOf(dst3)
                    else -> emptyList()
                }
            },
            sourceNameResolver = { id -> "Source-$id" },
            statsResolver = { entry -> if (entry.sourceId == 2L) 24 to 24.0 else 12 to 12.0 },
            onMigrateItem = { source, target, copy -> migrated.add(Triple(source.id, target.id, copy)) },
        )
        try {
            vm.startSearch(listOf(src1, src2, src3))
            waitUntil { vm.state.value.isMigrationComplete }

            assertEquals(3, vm.state.value.finishedCount)
            val byId = vm.state.value.items.associateBy { it.anime.id }
            val r1 = byId.getValue(10L).searchResult.value as? MigratingAnime.SearchResult.Success
            assertNotNull(r1)
            assertEquals(dst1.id, r1!!.anime.id)
            assertEquals(24, r1.episodeCount)
            assertEquals("Source-2", r1.source)
            assertEquals(MigratingAnime.SearchResult.NotFound, byId.getValue(11L).searchResult.value)

            // Skip missing entry, migrateSingle(copy=true) on src1, then migrateAll(copy=false) for src3
            vm.skipEntry(11L)
            assertEquals(2, vm.state.value.items.size)

            vm.migrateSingle(10L, copy = true)
            waitUntil { migrated.size == 1 && vm.state.value.items.size == 1 }
            assertEquals(Triple(10L, 20L, true), migrated.first())

            vm.migrateAll(copy = false)
            waitUntil { migrated.size == 2 && vm.state.value.items.isEmpty() }
            assertEquals(Triple(12L, 22L, false), migrated[1])
            assertFalse(vm.state.value.isMigrating)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun mangaMigrationListViewModelSearchesSkipsAndMigratesEntriesEndToEnd() = runBlocking {
        val src1 = MediaEntry(id = 30, mediaType = MediaType.MANGA, sourceId = 3L, url = "/old/m1", title = "Vagabond")
        val src2 =
            MediaEntry(id = 31, mediaType = MediaType.MANGA, sourceId = 3L, url = "/old/m2", title = "Vinland Saga")
        val dst1 = MediaEntry(id = 40, mediaType = MediaType.MANGA, sourceId = 4L, url = "/new/m1", title = "Vagabond")
        val dst2 =
            MediaEntry(id = 41, mediaType = MediaType.MANGA, sourceId = 4L, url = "/new/m2", title = "Vinland Saga")

        val migrated = mutableListOf<Triple<Long, Long, Boolean>>()
        val vm = MangaMigrationListViewModel(
            searchAction = { q ->
                when {
                    q.contains("Vagabond", ignoreCase = true) -> listOf(dst1)
                    q.contains("Vinland", ignoreCase = true) -> listOf(dst2)
                    else -> emptyList()
                }
            },
            sourceNameResolver = { id -> "MangaSrc-$id" },
            statsResolver = { 100 to 100.0 },
            onMigrateItem = { source, target, copy -> migrated.add(Triple(source.id, target.id, copy)) },
        )
        try {
            vm.startSearch(listOf(src1, src2))
            waitUntil { vm.state.value.isMigrationComplete }

            val r1 = vm.state.value.items.first {
                it.manga.id == 30L
            }.searchResult.value as? MigratingManga.SearchResult.Success
            assertNotNull(r1)
            assertEquals(dst1.id, r1!!.manga.id)
            assertEquals(100, r1.chapterCount)

            vm.migrateAll(copy = true)
            waitUntil { migrated.size == 2 && vm.state.value.items.isEmpty() }
            assertTrue(migrated.all { it.third })
            assertEquals(setOf(30L to 40L, 31L to 41L), migrated.map { it.first to it.second }.toSet())
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun migrationFlagsDefaultsMatchCoreAndroidBehavior() {
        val defaults = MigrationFlags()
        assertTrue(defaults.copyProgress)
        assertTrue(defaults.copyCategories)
        assertTrue(defaults.copyCustomCover)
        assertTrue(defaults.copyNotes)
        assertTrue(defaults.removeOriginal)

        val copyOnly = defaults.copy(removeOriginal = false)
        assertFalse(copyOnly.removeOriginal)
    }

    private suspend fun waitUntil(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            delay(15)
        }
        assertTrue(predicate(), "Condition was not met within ${timeoutMs}ms")
    }
}
