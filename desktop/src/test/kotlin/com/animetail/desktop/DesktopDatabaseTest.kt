package com.animetail.desktop

import com.animetail.desktop.core.HosterNameCodec
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.ui.DesktopAppState
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DesktopDatabaseTest {

    @Test
    fun `crud for entries, categories, episodes, history and tracks`(@TempDir tempDir: File) {
        DesktopDatabase(File(tempDir, "test.db")).use { db ->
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
            db.setEntryCategories(animeId, listOf(catId))

            db.upsertEpisodes(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/ep/1", name = "Episodio 1", episodeNumber = 1.0),
                    EpisodeItem(animeId = animeId, url = "/ep/2", name = "Episodio 2", episodeNumber = 2.0),
                ),
            )

            val eps = db.getEpisodes(animeId)
            eps shouldHaveSize 2

            val ep1 = db.getEpisodeByUrl(animeId, "/ep/1")!!
            db.updateEpisodeProgress(ep1.id, lastSecondSeen = 420, totalSeconds = 1440, seen = false)

            val library = db.getLibraryEntries(MediaType.ANIME)
            library shouldHaveSize 1
            library.first().unreadOrUnseenCount shouldBe 2
            library.first().categoryIds shouldBe listOf(catId)

            val history = db.getHistory(10)
            history shouldHaveSize 1
            history.first().entryTitle shouldBe "Frieren"
            history.first().progressCurrent shouldBe 420
            history.first().progressTotal shouldBe 1440

            db.upsertTrack(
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
            val tracks = db.getTracks(animeId)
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
            db.getExtensionRepos(MediaType.ANIME) shouldHaveSize 1

            val mangaId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 456L,
                    url = "/manga/berserk",
                    title = "Berserk",
                    favorite = true,
                ),
            )
            db.upsertChapters(
                mangaId,
                listOf(ChapterItem(mangaId = mangaId, url = "/ch/1", name = "Capítulo 1", chapterNumber = 1.0)),
            )
            val ch1 = db.getChapterByUrl(mangaId, "/ch/1")
            ch1 shouldNotBe null
            db.updateChapterProgress(ch1!!.id, lastPageRead = 12, read = true)
            db.getLibraryEntries(MediaType.MANGA).first().unreadOrUnseenCount shouldBe 0
        }
    }

    @Test
    fun `custom buttons crud and clear non library entries`(@TempDir tempDir: File) {
        DesktopDatabase(File(tempDir, "extra.db")).use { db ->
            val btnId = db.upsertCustomButton(
                CustomButtonItem(
                    name = "Intro",
                    isFavorite = false,
                    sortIndex = 1L,
                    content = "seek 85 relative",
                    onStartup = "show-text ready",
                ),
            )
            db.getCustomButtons() shouldHaveSize 1
            db.getCustomButtons().first().isFavorite shouldBe false

            db.toggleCustomButtonFavorite(btnId)
            db.getCustomButtons().first().isFavorite shouldBe true

            db.deleteCustomButton(btnId)
            db.getCustomButtons() shouldHaveSize 0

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

            val deleted = db.deleteNonLibraryEntries(MediaType.ANIME, listOf(10L))
            deleted shouldBe 1
            db.getLibraryEntries(MediaType.ANIME) shouldHaveSize 1
            db.getNonLibrarySourceCounts(MediaType.ANIME) shouldHaveSize 1
            db.getNonLibrarySourceCounts(MediaType.ANIME).first().sourceId shouldBe 20L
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
        DesktopDatabase(File(tempDir, "airing.db")).use { db ->
            val animeId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 55L,
                    url = "/anime/a",
                    title = "Show A",
                    favorite = true,
                ),
            )
            db.upsertEpisodes(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/e1", name = "Ep 1", episodeNumber = 1.0, dateFetch = 1000L),
                    EpisodeItem(animeId = animeId, url = "/e2", name = "Ep 2", episodeNumber = 2.0, dateFetch = 5000L),
                ),
            )
            db.updateEntryAiringTime(animeId, nextAiringEpisode = 3, nextAiringTime = 99999L)
            db.getEntryAiringTime(animeId)?.nextAiringEpisode shouldBe 3
            db.getEntryAiringTime(animeId)?.nextAiringTime shouldBe 99999L
            db.getAllAiringTimes()[animeId]?.nextAiringTime shouldBe 99999L
            db.getLatestFetchDates(MediaType.ANIME)[animeId] shouldBe 5000L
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
        DesktopDatabase(File(tempDir, "wave2.db")).use { db ->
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
            db.upsertChapters(
                readId,
                listOf(ChapterItem(mangaId = readId, url = "/c1", name = "Ch 1", chapterNumber = 1.0, read = true)),
            )

            db.getSourceEntryCounts(MediaType.MANGA).single().count shouldBe 2

            val deletedKeepingRead = db.clearEntriesBySource(
                MediaType.MANGA,
                listOf(300L),
                excludeWithReadOrHistory = true,
            )
            deletedKeepingRead shouldBe 1
            db.getEntryById(unreadId) shouldBe null
            db.getEntryById(readId) shouldNotBe null

            val deletedAll = db.clearEntriesBySource(
                MediaType.MANGA,
                listOf(300L),
                excludeWithReadOrHistory = false,
            )
            deletedAll shouldBe 1
            db.getEntryById(readId) shouldBe null

            // resetAllViewerFlags succeeds cleanly even when rows are 0
            db.resetAllViewerFlags() shouldBe 0
        }
    }
}
