package com.animetail.desktop

import com.animetail.desktop.core.AppExtraSettings
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryExtraSettings
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.findLibraryDuplicateEntries
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LibraryUpdater
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FinalWiringParityTest {

    @Test
    fun `findLibraryDuplicates matches favorite titles across sources and excludes self`(@TempDir tempDir: File) {
        val dbDir = File(tempDir, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        try {
            val existingFavId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 100L,
                    url = "/anime/1",
                    title = "Frieren",
                    favorite = true,
                ),
            )
            val nonFavId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 200L,
                    url = "/anime/2",
                    title = "frieren",
                    favorite = false,
                ),
            )
            val mangaFavId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 300L,
                    url = "/manga/1",
                    title = "Frieren",
                    favorite = true,
                ),
            )
            val candidateId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 400L,
                    url = "/anime/4",
                    title = "  FRIEREN  ",
                    favorite = false,
                ),
            )

            val dups = db.findLibraryDuplicateEntries(
                MediaType.ANIME,
                "  frieren ",
                excludeId = candidateId,
                extrasStore = extras,
            )
            dups.map { it.id } shouldContainExactly listOf(existingFavId)

            val selfExcluded = db.findLibraryDuplicateEntries(
                MediaType.ANIME,
                "Frieren",
                excludeId = existingFavId,
                extrasStore = extras,
            )
            selfExcluded shouldHaveSize 0

            val mangaDups = db.findLibraryDuplicateEntries(
                MediaType.MANGA,
                "Frieren",
                excludeId = nonFavId,
                extrasStore = extras,
            )
            mangaDups.map { it.id } shouldContainExactly listOf(mangaFavId)
        } finally {
            db.close()
            extras.close()
        }
    }

    @Test
    fun `updateFeedItemOrder persists new sort order`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        try {
            val idA = extras.upsertFeedItem(
                FeedSavedSearchItem(
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    name = "A",
                    query = "alpha",
                    sortOrder = 0,
                ),
            )
            val idB = extras.upsertFeedItem(
                FeedSavedSearchItem(
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    name = "B",
                    query = "beta",
                    sortOrder = 1,
                ),
            )
            val idC = extras.upsertFeedItem(
                FeedSavedSearchItem(
                    mediaType = MediaType.MANGA,
                    sourceId = 2L,
                    name = "C",
                    query = "gamma",
                    sortOrder = 2,
                ),
            )

            extras.updateFeedItemOrder(listOf(idC, idA, idB))
            val reordered = extras.getFeedItems()
            reordered.map { it.id } shouldContainExactly listOf(idC, idA, idB)
            reordered.map { it.sortOrder } shouldContainExactly listOf(0, 1, 2)
        } finally {
            extras.close()
        }
    }

    @Test
    fun `library updater applyRestrictions honors included and excluded categories`(@TempDir tempDir: File) {
        val paths = AppPaths(tempDir)
        paths.ensureDirectories()
        val dbDir = File(tempDir, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val extManager = ExtensionManager(
                paths = paths,
                sqlDelight = db,
                extrasStore = extras,
                localAnimeDirProvider = { paths.localAnimeDir },
                localMangaDirProvider = { paths.localMangaDir },
            )
            val entries = listOf(
                MediaEntry(
                    id = 1L,
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/1",
                    title = "One",
                    categoryIds = listOf(10L),
                ),
                MediaEntry(
                    id = 2L,
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/2",
                    title = "Two",
                    categoryIds = listOf(20L),
                ),
                MediaEntry(
                    id = 3L,
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/3",
                    title = "Three",
                    categoryIds = listOf(10L, 30L),
                ),
                MediaEntry(
                    id = 4L,
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/4",
                    title = "Four",
                    categoryIds = emptyList(),
                ),
            )
            var currentSettings = AppSettings(
                libraryUpdateIncludedCategories = setOf(10L),
                libraryExtra = LibraryExtraSettings(libraryUpdateExcludedCategories = setOf(30L)),
            )
            val updater = LibraryUpdater(
                scope = scope,
                sqlDelight = db,
                extrasStore = extras,
                extensionManager = extManager,
                settingsProvider = { currentSettings },
            )
            updater.applyRestrictions(entries).map { it.id } shouldContainExactly listOf(1L)

            currentSettings = AppSettings(
                libraryUpdateIncludedCategories = emptySet(),
                libraryExtra = LibraryExtraSettings(libraryUpdateExcludedCategories = setOf(20L, 30L)),
            )
            updater.applyRestrictions(entries).map { it.id } shouldContainExactly listOf(1L, 4L)
        } finally {
            scope.cancel()
            db.close()
            extras.close()
        }
    }

    @Test
    fun `final wiring app settings defaults and persistence round-trip`(@TempDir tempDir: File) {
        val defaults = AppSettings()
        defaults.startScreen shouldBe "HOME"
        defaults.confirmExit shouldBe false
        defaults.downloadAheadEpisodes shouldBe 0
        defaults.downloadAheadChapters shouldBe 0
        defaults.libraryUpdateIncludedCategories shouldBe emptySet()
        defaults.libraryUpdateExcludedCategories shouldBe emptySet()
        defaults.autoDownloadIncludedCategories shouldBe emptySet()
        defaults.autoDownloadExcludedCategories shouldBe emptySet()
        defaults.perEntryAutoDownload shouldBe emptyMap()

        val file = File(tempDir, "settings.json")
        val store = SettingsStore(file)
        store.update {
            it.copy(
                startScreen = "ANIME",
                confirmExit = true,
                downloadAheadEpisodes = 3,
                downloadAheadChapters = 5,
                libraryUpdateIncludedCategories = setOf(1L, 2L),
                libraryExtra = it.libraryExtra.copy(libraryUpdateExcludedCategories = setOf(9L)),
                appExtra = it.appExtra.copy(
                    autoDownloadIncludedCategories = setOf(4L),
                    autoDownloadExcludedCategories = setOf(7L),
                ),
                perEntryAutoDownload = mapOf(42L to 1, 99L to 2),
            )
        }

        val reloaded = SettingsStore(file).current
        reloaded.startScreen shouldBe "ANIME"
        reloaded.confirmExit shouldBe true
        reloaded.downloadAheadEpisodes shouldBe 3
        reloaded.downloadAheadChapters shouldBe 5
        reloaded.libraryUpdateIncludedCategories shouldBe setOf(1L, 2L)
        reloaded.libraryUpdateExcludedCategories shouldBe setOf(9L)
        reloaded.autoDownloadIncludedCategories shouldBe setOf(4L)
        reloaded.autoDownloadExcludedCategories shouldBe setOf(7L)
        reloaded.perEntryAutoDownload shouldBe mapOf(42L to 1, 99L to 2)
    }
}
