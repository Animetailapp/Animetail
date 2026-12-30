package com.animetail.desktop

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CategoryDisplayOverride
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibrarySortMode
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.presentation.library.anime.SecretCategoryLock
import eu.kanade.presentation.library.anime.filterLibraryEntriesByQuery
import eu.kanade.presentation.library.anime.resolveCategoryDisplay
import eu.kanade.presentation.updates.anime.computeUpcomingReleases
import eu.kanade.presentation.updates.anime.groupUpcomingByDay
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

class LibrarySearchEngineTest {

    private val entries = listOf(
        MediaEntry(
            id = 1,
            mediaType = MediaType.ANIME,
            sourceId = 1,
            url = "/1",
            title = "Frieren: Beyond Journey's End",
            author = "Kanehito Yamada",
            genres = listOf("Fantasy", "Adventure", "Drama"),
            status = MediaStatus.COMPLETED,
            totalCount = 28,
            unreadOrUnseenCount = 0,
            notes = "masterpiece",
        ),
        MediaEntry(
            id = 2,
            mediaType = MediaType.ANIME,
            sourceId = 2,
            url = "/2",
            title = "Dandadan",
            author = "Yukinobu Tatsu",
            genres = listOf("Action", "Sci-Fi", "Comedy"),
            status = MediaStatus.ONGOING,
            totalCount = 12,
            unreadOrUnseenCount = 4,
        ),
        MediaEntry(
            id = 3,
            mediaType = MediaType.MANGA,
            sourceId = 3,
            url = "/3",
            title = "Berserk",
            author = "Kentaro Miura",
            genres = listOf("Action", "Drama", "Dark Fantasy"),
            status = MediaStatus.ONGOING,
            totalCount = 376,
            unreadOrUnseenCount = 10,
        ),
    )

    private val srcNames = mapOf(1L to "AnimeFLV", 2L to "Cuevana", 3L to "MangaDex")

    @Test
    fun `supports field prefixes, negation, boolean ops and numeric comparisons`() {
        val byGenre = filterLibraryEntriesByQuery(entries, "genre:drama") { srcNames[it.sourceId].orEmpty() }
        byGenre shouldHaveSize 2

        val negated = filterLibraryEntriesByQuery(entries, "genre:action -title:berserk") {
            srcNames[it.sourceId].orEmpty()
        }
        negated shouldHaveSize 1
        negated.first().title shouldBe "Dandadan"

        val orQuery = filterLibraryEntriesByQuery(entries, "title:frieren || source:mangadex") {
            srcNames[it.sourceId].orEmpty()
        }
        orQuery shouldHaveSize 2

        val numeric = filterLibraryEntriesByQuery(entries, "total>20 unseen>=5") {
            srcNames[it.sourceId].orEmpty()
        }
        numeric shouldHaveSize 1
        numeric.first().title shouldBe "Berserk"

        val notes = filterLibraryEntriesByQuery(entries, "notes:masterpiece") { srcNames[it.sourceId].orEmpty() }
        notes shouldHaveSize 1
        notes.first().id shouldBe 1L
    }

    @Test
    fun `supports Android field-only source_id, language, id and quoted literals`() {
        val srcLangs = mapOf(1L to "en", 2L to "es", 3L to "ja")
        val byLang = filterLibraryEntriesByQuery(
            entries = entries,
            query = "language:es",
            sourceLanguageResolver = { srcLangs[it.sourceId].orEmpty() },
        ) { srcNames[it.sourceId].orEmpty() }
        byLang shouldHaveSize 1
        byLang.first().title shouldBe "Dandadan"

        val bySourceId = filterLibraryEntriesByQuery(entries, "source_id:3") { srcNames[it.sourceId].orEmpty() }
        bySourceId shouldHaveSize 1
        bySourceId.first().title shouldBe "Berserk"

        val byId = filterLibraryEntriesByQuery(entries, "id=1") { srcNames[it.sourceId].orEmpty() }
        byId shouldHaveSize 1
        byId.first().id shouldBe 1L

        val quotedLiteral =
            filterLibraryEntriesByQuery(entries, "\"title:Frieren\"") { srcNames[it.sourceId].orEmpty() }
        quotedLiteral.shouldBeEmpty()
    }

    @Test
    fun `smart update schedule honors tracker next airing time in seconds and millis`() {
        val zone = ZoneOffset.UTC
        val now = LocalDate.of(2026, 12, 24).atStartOfDay(zone).toInstant().toEpochMilli()
        val twoDaysLaterMillis = now + 2L * 86_400_000L
        val twoDaysLaterSeconds = twoDaysLaterMillis / 1000L
        val oneHourAgoMillis = now - 3_600_000L

        val anime = entries[1].copy(lastUpdatedAt = now - 7L * 86_400_000L)

        // Future airing time in seconds (AniList convention) -> skip until it airs
        SmartUpdateSchedule.shouldSkipOutsideInterval(
            entry = anime,
            uploadTimestampsMillis = emptyList(),
            trackerAiringTimeRaw = twoDaysLaterSeconds,
            smartAiringEnabled = true,
            nowMillis = now,
            zoneId = zone,
        ) shouldBe true

        // Same airing time with smart airing disabled falls back to lastUpdatedAt + 7 days
        SmartUpdateSchedule.computeNextExpectedUpdateMillis(
            entry = anime,
            uploadTimestampsMillis = emptyList(),
            trackerAiringTimeRaw = twoDaysLaterMillis,
            smartAiringEnabled = true,
            nowMillis = now,
            zoneId = zone,
        ) shouldBe twoDaysLaterMillis

        // Episode already aired 1h ago (after lastUpdatedAt) -> do NOT skip
        SmartUpdateSchedule.shouldSkipOutsideInterval(
            entry = anime,
            uploadTimestampsMillis = emptyList(),
            trackerAiringTimeRaw = oneHourAgoMillis,
            smartAiringEnabled = true,
            nowMillis = now,
            zoneId = zone,
        ) shouldBe false
    }

    @Test
    fun `smart update schedule anchors on newest release when lastUpdatedAt is missing`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val now = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val releases = listOf(
            today.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli(),
            today.minusDays(9).atStartOfDay(zone).toInstant().toEpochMilli(),
            today.minusDays(16).atStartOfDay(zone).toInstant().toEpochMilli(),
        )
        val manga = entries[2].copy(lastUpdatedAt = 0L)

        SmartUpdateSchedule.estimateIntervalDays(releases, zone) shouldBe 7
        val expected = today.plusDays(5).atStartOfDay(zone).toInstant().toEpochMilli()
        SmartUpdateSchedule.computeNextExpectedUpdateMillis(
            entry = manga,
            uploadTimestampsMillis = releases,
            trackerAiringTimeRaw = 0L,
            smartAiringEnabled = false,
            nowMillis = now,
            zoneId = zone,
        ) shouldBe expected

        // Never checked entries without a future tracker airing time are allowed to update immediately
        SmartUpdateSchedule.shouldSkipOutsideInterval(
            entry = manga,
            uploadTimestampsMillis = releases,
            trackerAiringTimeRaw = 0L,
            smartAiringEnabled = false,
            nowMillis = now,
            zoneId = zone,
        ) shouldBe false
    }

    @Test
    fun `upcoming schedule places anime on exact tracker airing days and caps at total`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val until = today.plusDays(21)
        val anime = entries[1]
        val airingMillis = today.plusDays(1).atTime(18, 30).toInstant(zone).toEpochMilli()

        val scheduled = computeUpcomingReleases(
            entry = anime,
            releases = listOf(10.0 to today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()),
            total = 12,
            today = today,
            until = until,
            zoneId = zone,
            nowMillis = today.atStartOfDay(zone).toInstant().toEpochMilli(),
            trackerAiringTimeRaw = airingMillis / 1000L,
            trackerNextEpisode = 11,
        )

        scheduled shouldHaveSize 2
        scheduled[0].releaseDate shouldBe today.plusDays(1)
        scheduled[0].episodeNumber shouldBe 11
        scheduled[0].isFromTracker shouldBe true
        scheduled[1].releaseDate shouldBe today.plusDays(8)
        scheduled[1].episodeNumber shouldBe 12

        val grouped = groupUpcomingByDay(scheduled)
        grouped shouldHaveSize 2
        grouped[0].first shouldBe today.plusDays(1)
        grouped[1].first shouldBe today.plusDays(8)
    }

    @Test
    fun `upcoming schedule shows finished entries only on the day their finale released`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val until = today.plusDays(14)
        val finished = entries[0]

        val releasedToday = computeUpcomingReleases(
            entry = finished,
            releases = listOf(28.0 to today.atTime(12, 0).toInstant(zone).toEpochMilli()),
            total = 28,
            today = today,
            until = until,
            zoneId = zone,
        )
        releasedToday shouldHaveSize 1
        releasedToday[0].releaseDate shouldBe today
        releasedToday[0].episodeNumber shouldBe 28

        val releasedYesterday = computeUpcomingReleases(
            entry = finished,
            releases = listOf(28.0 to today.minusDays(1).atTime(12, 0).toInstant(zone).toEpochMilli()),
            total = 28,
            today = today,
            until = until,
            zoneId = zone,
        )
        releasedYesterday.shouldBeEmpty()
    }

    @Test
    fun `upcoming schedule repeats weekly from median release gap ignoring batch uploads`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val until = today.plusDays(14)
        val ongoingManga = entries[2]
        val releases = listOf(
            100.0 to today.minusDays(3).atStartOfDay(zone).toInstant().toEpochMilli(),
            99.0 to today.minusDays(4).atStartOfDay(zone).toInstant().toEpochMilli(), // batch upload gap=1
            98.0 to today.minusDays(11).atStartOfDay(zone).toInstant().toEpochMilli(), // gap=7
            97.0 to today.minusDays(18).atStartOfDay(zone).toInstant().toEpochMilli(), // gap=7
        )

        val scheduled = computeUpcomingReleases(
            entry = ongoingManga,
            releases = releases,
            total = null,
            today = today,
            until = until,
            zoneId = zone,
        )

        scheduled shouldHaveSize 2
        scheduled[0].releaseDate shouldBe today.plusDays(4)
        scheduled[0].episodeNumber shouldBe 101
        scheduled[1].releaseDate shouldBe today.plusDays(11)
        scheduled[1].episodeNumber shouldBe 102
    }

    @Test
    fun `detects duplicate seen episodes and duplicate read chapters`() {
        val episodes = listOf(
            EpisodeItem(id = 1, animeId = 1, url = "/e1a", name = "Ep 1 (Sub)", episodeNumber = 1.0, seen = true),
            EpisodeItem(id = 2, animeId = 1, url = "/e1b", name = "Ep 1 (Dub)", episodeNumber = 1.0, seen = false),
            EpisodeItem(id = 3, animeId = 1, url = "/e2", name = "Ep 2", episodeNumber = 2.0, seen = false),
            EpisodeItem(id = 4, animeId = 1, url = "/sp1", name = "Special A", episodeNumber = -1.0, seen = true),
            EpisodeItem(id = 5, animeId = 1, url = "/sp2", name = "Special B", episodeNumber = -1.0, seen = false),
        )
        SmartUpdateSchedule.computeDuplicateSeenEpisodeIds(episodes) shouldBe setOf(2L)

        val chapters = listOf(
            ChapterItem(id = 10, mangaId = 3, url = "/c1a", name = "Ch 1", chapterNumber = 1.0, read = true),
            ChapterItem(id = 11, mangaId = 3, url = "/c1b", name = "Ch 1 Alt", chapterNumber = 1.0, read = false),
            ChapterItem(id = 12, mangaId = 3, url = "/c2", name = "Ch 2", chapterNumber = 2.0, read = false),
        )
        SmartUpdateSchedule.computeDuplicateReadChapterIds(chapters) shouldBe setOf(11L)
    }

    @Test
    fun `orders entries grouped by category and source when enabled`() {
        val list = listOf(
            entries[0].copy(categoryIds = listOf(2L), sourceId = 5L),
            entries[1].copy(categoryIds = listOf(1L), sourceId = 9L),
            entries[2].copy(categoryIds = listOf(1L), sourceId = 2L),
        )
        val ordered = SmartUpdateSchedule.orderEntriesForUpdate(list, groupByCategoryOrSource = true)
        ordered.map { it.id } shouldBe listOf(3L, 2L, 1L)
    }

    @Test
    fun `resolves per-category display overrides and inherits global defaults`() {
        val settings = AppSettings(
            libraryDisplayMode = LibraryDisplayMode.COMPACT_GRID,
            librarySortMode = LibrarySortMode.ALPHABETICAL,
            librarySortAsc = true,
            libraryColumns = 4,
            categorizedDisplaySettings = mapOf(
                42L to CategoryDisplayOverride(
                    displayMode = LibraryDisplayMode.LIST,
                    sortMode = LibrarySortMode.AIRING_TIME,
                    sortAsc = false,
                    columns = 2,
                ),
            ),
        )

        val global = resolveCategoryDisplay(settings, null)
        global.hasOverride shouldBe false
        global.displayMode shouldBe LibraryDisplayMode.COMPACT_GRID
        global.sortMode shouldBe LibrarySortMode.ALPHABETICAL
        global.sortAsc shouldBe true
        global.columns shouldBe 4

        val custom = resolveCategoryDisplay(settings, 42L)
        custom.hasOverride shouldBe true
        custom.displayMode shouldBe LibraryDisplayMode.LIST
        custom.sortMode shouldBe LibrarySortMode.AIRING_TIME
        custom.sortAsc shouldBe false
        custom.columns shouldBe 2
    }

    @Test
    fun `formats time respecting 12h and 24h preferences`() {
        val zone = ZoneOffset.UTC
        val ts = LocalDate.of(2026, 12, 24).atTime(18, 30).toInstant(zone).toEpochMilli()
        val strings = LocaleManager.forLanguage("en")

        strings.formatTime(ts, zoneId = zone, timeFormat = "24h") shouldBe "18:30"
        val formatted12 = strings.formatTime(ts, zoneId = zone, timeFormat = "12h")
        formatted12 shouldContain "6:30"
    }

    @Test
    fun `expected release day grants plus one day grace window`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val sevenDaysAgo = today.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val eightDaysAgo = today.minusDays(8).atStartOfDay(zone).toInstant().toEpochMilli()
        val fiveDaysAgo = today.minusDays(5).atStartOfDay(zone).toInstant().toEpochMilli()

        SmartUpdateSchedule.isExpectedReleaseDay(sevenDaysAgo, 7, today, zone) shouldBe true
        SmartUpdateSchedule.isExpectedReleaseDay(eightDaysAgo, 7, today, zone) shouldBe true
        SmartUpdateSchedule.isExpectedReleaseDay(fiveDaysAgo, 7, today, zone) shouldBe false
        SmartUpdateSchedule.isExpectedReleaseDay(0L, 7, today, zone) shouldBe false
        SmartUpdateSchedule.isExpectedReleaseDay(sevenDaysAgo, 0, today, zone) shouldBe false
    }

    @Test
    fun `isNothingDue only triggers when release period empties queue`() {
        SmartUpdateSchedule.isNothingDue(queuedCount = 0, skippedByReleasePeriod = 5) shouldBe true
        SmartUpdateSchedule.isNothingDue(queuedCount = 0, skippedByReleasePeriod = 0) shouldBe false
        SmartUpdateSchedule.isNothingDue(queuedCount = 1, skippedByReleasePeriod = 5) shouldBe false
        SmartUpdateSchedule.shouldSkipOnlyFetchOnce(updateStrategy = 1, totalItemCount = 12) shouldBe true
        SmartUpdateSchedule.shouldSkipOnlyFetchOnce(updateStrategy = 1, totalItemCount = 0) shouldBe false
        SmartUpdateSchedule.shouldSkipOnlyFetchOnce(updateStrategy = 0, totalItemCount = 12) shouldBe false
    }

    @Test
    fun `secret category lock requires 5 rapid taps and auto-locks on tab switch`() {
        SecretCategoryLock.lock()
        SecretCategoryLock.onHomeTabShown("LIBRARY_ANIME")
        SecretCategoryLock.registerTap(nowMs = 1000L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 1200L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 1400L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 1600L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 1800L) shouldBe true

        SecretCategoryLock.unlock()
        SecretCategoryLock.unlocked.value shouldBe true
        val secretEntry = entries[0].copy(categoryIds = listOf(99L))
        SecretCategoryLock.isEntryLocked(secretEntry, setOf(99L)) shouldBe false

        // Same tab keeps unlocked
        SecretCategoryLock.onHomeTabShown("LIBRARY_ANIME")
        SecretCategoryLock.unlocked.value shouldBe true

        // Switching tab auto-locks
        SecretCategoryLock.onHomeTabShown("UPDATES")
        SecretCategoryLock.unlocked.value shouldBe false
        SecretCategoryLock.isEntryLocked(secretEntry, setOf(99L)) shouldBe true

        // Too slow resets counter
        SecretCategoryLock.registerTap(nowMs = 5000L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 5200L) shouldBe false
        SecretCategoryLock.registerTap(nowMs = 8000L) shouldBe false
        SecretCategoryLock.unlocked.value shouldBe false
    }

    @Test
    fun `search query evaluates Android AST grouped expressions and read-count comparisons`() {
        val grouped = filterLibraryEntriesByQuery(
            entries = entries,
            query = "(genre:drama || genre:comedy) -title:berserk",
        ) { srcNames[it.sourceId].orEmpty() }
        grouped.map { it.id } shouldBe listOf(1L, 2L)

        val byRead = filterLibraryEntriesByQuery(
            entries = entries,
            query = "read>=28",
        ) { srcNames[it.sourceId].orEmpty() }
        byRead.map { it.id } shouldBe listOf(1L, 3L)

        val byAuthor = filterLibraryEntriesByQuery(
            entries = entries,
            query = "author:\"Kentaro Miura\"",
        ) { srcNames[it.sourceId].orEmpty() }
        byAuthor.map { it.id } shouldBe listOf(3L)
    }

    @Test
    fun `duplicate detection recognizes numbers from titles when metadata number is unset`() {
        val eps = listOf(
            EpisodeItem(id = 1, animeId = 2, url = "/a", name = "Dandadan Ep. 5", episodeNumber = -1.0, seen = true),
            EpisodeItem(
                id = 2,
                animeId = 2,
                url = "/b",
                name = "Dandadan Episode 5",
                episodeNumber = -1.0,
                seen = false,
            ),
            EpisodeItem(
                id = 3,
                animeId = 2,
                url = "/c",
                name = "Dandadan Episode 6",
                episodeNumber = -1.0,
                seen = false,
            ),
        )
        SmartUpdateSchedule.computeDuplicateSeenEpisodeIds(eps, animeTitle = "Dandadan") shouldBe setOf(2L)

        val chs = listOf(
            ChapterItem(id = 10, mangaId = 3, url = "/a", name = "Berserk Ch. 12", chapterNumber = -1.0, read = true),
            ChapterItem(
                id = 11,
                mangaId = 3,
                url = "/b",
                name = "Berserk Chapter 12",
                chapterNumber = -1.0,
                read = false,
            ),
            ChapterItem(
                id = 12,
                mangaId = 3,
                url = "/c",
                name = "Berserk Chapter 13",
                chapterNumber = -1.0,
                read = false,
            ),
        )
        SmartUpdateSchedule.computeDuplicateReadChapterIds(chs, mangaTitle = "Berserk") shouldBe setOf(11L)
    }
}
