package com.animetail.desktop

import com.animetail.desktop.core.HosterNameCodec
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EntryExtrasRecord
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.ui.DesktopAppState
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.domain.items.chapter.service.ChapterRecognition
import tachiyomi.domain.items.episode.service.EpisodeRecognition
import java.io.File

class DesktopDatabaseTest {

    @Test
    fun `crud for entries, categories, episodes, history and tracks`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tempDir).use { db ->
            extras.use {
                val catId = db.upsertCategory(MediaType.ANIME, "Favoritos", 0)
                val animeId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 123L,
                        url = "/anime/frieren",
                        title = "Frieren",
                        genres = listOf("Fantasy", "Adventure"),
                        favorite = true,
                    ),
                )
                db.setEntryCategoriesById(MediaType.ANIME, animeId, listOf(catId))

                db.upsertEpisodesByAnimeId(
                    animeId,
                    listOf(
                        EpisodeItem(animeId = animeId, url = "/ep/1", name = "Episodio 1", episodeNumber = 1.0),
                        EpisodeItem(animeId = animeId, url = "/ep/2", name = "Episodio 2", episodeNumber = 2.0),
                    ),
                )

                val eps = db.getEpisodeItems(animeId)
                eps shouldHaveSize 2

                val ep1 = eps.first { it.url == "/ep/1" }
                db.updateEpisodeProgressById(ep1.id, lastSecondSeen = 420, totalSeconds = 1440, seen = false)

                val library = db.getLibraryEntries(MediaType.ANIME, extras)
                library shouldHaveSize 1
                library.first().unreadOrUnseenCount shouldBe 2
                library.first().categoryIds shouldBe listOf(catId)

                val history = db.getHistory(null, 10, extras)
                history shouldHaveSize 1
                history.first().entryTitle shouldBe "Frieren"
                history.first().progressCurrent shouldBe 420
                history.first().progressTotal shouldBe 1440

                db.upsertTrack(
                    123L,
                    "/anime/frieren",
                    TrackItem(
                        mediaType = MediaType.ANIME,
                        entryId = animeId,
                        trackerId = TrackerIds.ANILIST,
                        remoteId = 154587,
                        title = "Sousou no Frieren",
                        progress = 1.0,
                        totalCount = 28,
                    ),
                )
                val tracks = db.getTracksByEntryId(MediaType.ANIME, animeId)
                tracks shouldHaveSize 1
                tracks.first().remoteId shouldBe 154587

                db.upsertExtensionRepo(
                    ExtensionRepo(
                        mediaType = MediaType.ANIME,
                        name = "Demo",
                        baseUrl = "https://example.com",
                        indexUrl = "https://example.com/index.min.json",
                    ),
                )
                db.getExtensionRepos(MediaType.ANIME, extras) shouldHaveSize 1

                val mangaId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 456L,
                        url = "/manga/berserk",
                        title = "Berserk",
                        favorite = true,
                    ),
                )
                db.upsertChaptersByMangaId(
                    mangaId,
                    listOf(ChapterItem(mangaId = mangaId, url = "/ch/1", name = "Capítulo 1", chapterNumber = 1.0)),
                )
                val ch1 = db.getChapterItems(mangaId).firstOrNull { it.url == "/ch/1" }
                ch1 shouldNotBe null
                db.updateChapterProgress(ch1!!.id, lastPageRead = 12, read = true)
                db.getLibraryEntries(MediaType.MANGA, extras).first().unreadOrUnseenCount shouldBe 0
            }
        }
    }

    @Test
    fun `custom buttons crud and clear non library entries`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tempDir).use { db ->
            extras.use {
                val initialCount = db.getCustomButtons().size
                val btnId = db.upsertCustomButton(
                    CustomButtonItem(
                        name = "Intro",
                        isFavorite = false,
                        sortIndex = 1L,
                        content = "seek 85 relative",
                        onStartup = "show-text ready",
                    ),
                )
                db.getCustomButtons() shouldHaveSize (initialCount + 1)
                db.getCustomButtons().first { it.id == btnId }.isFavorite shouldBe false

                db.toggleCustomButtonFavoriteByName("Intro")
                db.getCustomButtons().first { it.id == btnId }.isFavorite shouldBe true

                db.deleteCustomButtonById(btnId)
                db.getCustomButtons() shouldHaveSize initialCount

                // Non-library cleanup preserves favorite entries
                db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 10L,
                        url = "/keep",
                        title = "Keep Fav",
                        favorite = true,
                    ),
                )
                db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 10L,
                        url = "/drop-1",
                        title = "Temp 1",
                        favorite = false,
                    ),
                )
                db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 20L,
                        url = "/drop-2",
                        title = "Temp 2",
                        favorite = false,
                    ),
                )

                val counts = db.getNonLibrarySourceCounts(MediaType.ANIME)
                counts shouldHaveSize 2

                val deleted = db.clearEntriesBySource(MediaType.ANIME, listOf(10L), excludeWithReadOrHistory = false)
                deleted shouldBe 1
                db.getLibraryEntries(MediaType.ANIME, extras) shouldHaveSize 1
                db.getNonLibrarySourceCounts(MediaType.ANIME) shouldHaveSize 1
                db.getNonLibrarySourceCounts(MediaType.ANIME).first().sourceId shouldBe 20L
            }
        }
    }

    @Test
    fun `pin hashing and version comparison helpers`() {
        val hashA = DesktopAppState.hashPin("1234")
        val hashB = DesktopAppState.hashPin("1234")
        val hashC = DesktopAppState.hashPin("9999")
        hashA shouldBe hashB
        hashA shouldNotBe hashC
        hashA.length shouldBe 64

        DesktopAppState.isNewerVersion("0.22.0", "0.21.2") shouldBe true
        DesktopAppState.isNewerVersion("0.21.3", "0.21.2") shouldBe true
        DesktopAppState.isNewerVersion("0.21.2", "0.21.2") shouldBe false
        DesktopAppState.isNewerVersion("0.20.9", "0.21.2") shouldBe false
    }

    @Test
    fun `airing time helpers and latest fetch dates`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tempDir).use { db ->
            extras.use {
                val animeId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 55L,
                        url = "/anime/a",
                        title = "Show A",
                        favorite = true,
                    ),
                )
                db.upsertEpisodesByAnimeId(
                    animeId,
                    listOf(
                        EpisodeItem(
                            animeId = animeId,
                            url = "/e1",
                            name = "Ep 1",
                            episodeNumber = 1.0,
                            dateFetch = 1000L,
                        ),
                        EpisodeItem(
                            animeId = animeId,
                            url = "/e2",
                            name = "Ep 2",
                            episodeNumber = 2.0,
                            dateFetch = 5000L,
                        ),
                    ),
                )
                extras.upsertEntryExtras(
                    EntryExtrasRecord(
                        mediaType = MediaType.ANIME,
                        sourceId = 55L,
                        url = "/anime/a",
                        nextAiringEpisode = 3,
                        nextAiringTime = 99999L,
                    ),
                )
                val airing = extras.getEntryExtras(MediaType.ANIME, 55L, "/anime/a")
                airing?.nextAiringEpisode shouldBe 3
                airing?.nextAiringTime shouldBe 99999L
                extras.getAllAiringTimes().first().nextAiringTime shouldBe 99999L
                db.getLatestFetchDates(MediaType.ANIME)[animeId] shouldBe 5000L
            }
        }
    }

    @Test
    fun `hoster name codec keeps commas and legacy backslashes`() {
        val names = listOf("SUB Voe", "- Ryderjet: 720p (1280x720) - 1,20 Mbps", """C:\path""")
        HosterNameCodec.parseNames(HosterNameCodec.joinNames(names)) shouldBe names
        HosterNameCodec.parseNames("Voe, Byse,HD-1, ") shouldBe listOf("Voe", "Byse", "HD-1")
        HosterNameCodec.parseNames("""C:\path, Voe\""") shouldBe listOf("""C:\path""", """Voe\""")
    }

    @Test
    fun `wave 2 source counts, clearEntriesBySource exclude read, and resetAllViewerFlags`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tempDir).use { db ->
            extras.use {
                val unreadId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 300L,
                        url = "/m/unread",
                        title = "Unread Manga",
                        favorite = false,
                    ),
                )
                val readId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 300L,
                        url = "/m/read",
                        title = "Read Manga",
                        favorite = false,
                    ),
                )
                db.upsertChaptersByMangaId(
                    readId,
                    listOf(ChapterItem(mangaId = readId, url = "/c1", name = "Ch 1", chapterNumber = 1.0, read = true)),
                )

                db.getNonLibrarySourceCounts(MediaType.MANGA).single().count shouldBe 2

                val deletedKeepingRead = db.clearEntriesBySource(
                    MediaType.MANGA,
                    listOf(300L),
                    excludeWithReadOrHistory = true,
                )
                deletedKeepingRead shouldBe 1
                db.getEntryById(unreadId, MediaType.MANGA, extras) shouldBe null
                db.getEntryById(readId, MediaType.MANGA, extras) shouldNotBe null

                val deletedAll = db.clearEntriesBySource(
                    MediaType.MANGA,
                    listOf(300L),
                    excludeWithReadOrHistory = false,
                )
                deletedAll shouldBe 1
                db.getEntryById(readId, MediaType.MANGA, extras) shouldBe null

                // resetAllViewerFlags succeeds cleanly even when rows are 0
                db.resetAllViewerFlags()
            }
        }
    }

    @Test
    fun `phase 2 update_strategy, secret categories, viewer_flags, and parent_id helpers`(@TempDir tempDir: File) {
        val extras = DesktopExtrasStore(File(tempDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tempDir).use { db ->
            extras.use {
                val normalCat = db.upsertCategory(MediaType.ANIME, "Normal", 0)
                val secretCat = db.upsertCategory(MediaType.ANIME, "Secret", 1)
                db.setCategorySecretById(MediaType.ANIME, secretCat, true)
                db.getSecretCategoryIds(MediaType.ANIME) shouldBe setOf(secretCat)
                db.getSecretCategoryIds(MediaType.MANGA) shouldBe emptySet()
                db.setCategorySecretById(MediaType.ANIME, secretCat, false)
                db.getSecretCategoryIds(MediaType.ANIME) shouldBe emptySet()

                val parentId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 1L,
                        url = "/p",
                        title = "Parent",
                        favorite = true,
                    ),
                )
                val childId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 1L,
                        url = "/c",
                        title = "Child",
                        favorite = true,
                    ),
                )
                db.updateEntryUpdateStrategy(MediaType.ANIME, 1L, "/p", 1)
                db.getEntryUpdateStrategies(MediaType.ANIME) shouldBe mapOf(parentId to 1)

                db.updateEntryViewerFlags(MediaType.ANIME, 1L, "/p", 5L)
                db.getAnimeById(parentId)?.viewer shouldBe 5L
                db.resetAllViewerFlags()
                db.getAnimeById(parentId)?.viewer shouldBe 0L

                db.updateAnimeParentId(childId, parentId)
                db.getEntryById(childId, MediaType.ANIME, extras)?.parentId shouldBe parentId
                db.updateAnimeParentId(childId, null)
                db.getEntryById(childId, MediaType.ANIME, extras)?.parentId shouldBe null

                normalCat shouldNotBe secretCat
            }
        }
    }

    @Test
    fun `chapter and episode recognition match android behavior`() {
        ChapterRecognition.parseChapterNumber(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation",
        ) shouldBe
            4.0
        ChapterRecognition.parseChapterNumber("Bleach", "Bleach 567: Down With Snowwhite") shouldBe 567.0
        ChapterRecognition.parseChapterNumber(
            "Prison School",
            "Prison School 12 v.1 vol004 version1243 volume64",
        ) shouldBe
            12.0
        ChapterRecognition.parseChapterNumber("One Piece", "One Piece 12 special") shouldBe 12.97
        ChapterRecognition.parseChapterNumber("One Piece", "One Piece 12 omake") shouldBe 12.98
        ChapterRecognition.parseChapterNumber("One Piece", "One Piece 12 extra") shouldBe 12.99
        ChapterRecognition.parseChapterNumber("Test", "Test Ch. 5.a") shouldBe 5.1
        ChapterRecognition.parseChapterNumber("Test", "Test Ch. 5", chapterNumber = 42.0) shouldBe 42.0

        EpisodeRecognition.parseEpisodeNumber(
            "kaguya-sama wa kokurasetai",
            "[flugel] kaguya-sama wa kokurasetai - s01e01v2 (BD 1080p HEVC) [multi audio] [80ac7b2e]",
        ) shouldBe 1.0
        EpisodeRecognition.parseEpisodeNumber("Frieren", "Frieren Episode 12 (1080p)") shouldBe 12.0
        EpisodeRecognition.parseEpisodeNumber("Frieren", "Frieren Ep 07.5") shouldBe 7.5
        EpisodeRecognition.parseEpisodeNumber("Show", "Show 03 extra") shouldBe 3.99
        EpisodeRecognition.parseEpisodeNumber("Show", "Show 03", episodeNumber = -2.0) shouldBe -2.0
        EpisodeRecognition.parseEpisodeNumber("Show", "Unnumbered OVA") shouldBe -1.0
    }
}
