package com.animetail.desktop

import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.data.backup.BackupDecoder
import eu.kanade.tachiyomi.data.backup.BackupFileValidator
import eu.kanade.tachiyomi.data.backup.full.models.BooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.full.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.full.models.StringPreferenceValue
import eu.kanade.tachiyomi.data.backup.full.models.StringSetPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeSource
import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.backup.models.BackupSource
import eu.kanade.tachiyomi.data.backup.models.LegacyBackup
import eu.kanade.tachiyomi.data.coil.DeDupeConcurrentRequests
import eu.kanade.tachiyomi.data.connections.discord.DiscordNativeActivity
import eu.kanade.tachiyomi.data.database.models.anime.EpisodeImpl
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPOutputStream
import com.animetail.desktop.data.BackupOptions as DesktopBackupOptions
import com.animetail.desktop.data.RestoreOptions as DesktopRestoreOptions
import eu.kanade.tachiyomi.data.backup.create.BackupOptions as AndroidBackupOptions
import eu.kanade.tachiyomi.data.backup.full.models.BackupPreference as AndroidBackupPreference
import eu.kanade.tachiyomi.data.backup.models.BackupPreference as ModelsBackupPreference
import eu.kanade.tachiyomi.data.backup.models.BooleanPreferenceValue as ModelsBooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.FloatPreferenceValue as ModelsFloatPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue as ModelsIntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.LongPreferenceValue as ModelsLongPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue as ModelsStringPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringSetPreferenceValue as ModelsStringSetPreferenceValue
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions as AndroidRestoreOptions

/**
 * Proves parity of 2A "reemplazado" backup, model, coil, discord, and preference classes
 * against Android's pure-JVM counterparts (zero DesktopDatabase references).
 */
class ReplacementParityBackupModelsTest {

    private val proto = ProtoBuf { encodeDefaults = false }

    @Test
    fun modernAndLegacyBackupProtobufCrossDecodeBetweenAndroidModelsAndDesktopBackupManager() = runBlocking {
        // 1. Modern Android Backup payload (isLegacy = false, tags 501..506)
        val modernBackup = Backup(
            backupManga = listOf(
                BackupManga(
                    source = 1001L,
                    url = "/manga/berserk",
                    title = "Berserk",
                    customTitle = "Berserk Deluxe",
                    notes = "Re-read Golden Age",
                    categories = listOf(1L),
                ),
            ),
            backupCategories = listOf(BackupCategory(name = "Seinen", order = 1L, id = 1L)),
            backupSources = listOf(BackupSource(name = "MangaDex", sourceId = 1001L)),
            isLegacy = false,
            backupAnime = listOf(
                BackupAnime(
                    source = 2001L,
                    url = "/anime/bebop",
                    title = "Cowboy Bebop",
                    customTitle = "Bebop HD",
                    notes = "Session 1",
                    audioLanguage = "ja",
                    categories = listOf(2L),
                ),
            ),
            backupAnimeCategories = listOf(BackupCategory(name = "Classics", order = 2L, id = 2L)),
            backupAnimeSources = listOf(BackupAnimeSource(name = "AnimePahe", sourceId = 2001L)),
        )

        val modernGz = gzip(proto.encodeToByteArray(modernBackup))
        val modernFile = Files.createTempFile("parity-modern", ".tachibk").toFile()
        try {
            modernFile.writeBytes(modernGz)

            // Desktop BackupManager decodes Android modern protobuf 1:1
            val decoded = BackupManager.decodeBackupBytes(modernGz)
            assertEquals(1, decoded.backupManga.size)
            assertEquals("Berserk", decoded.backupManga.first().title)
            assertEquals("Berserk Deluxe", decoded.backupManga.first().customTitle)
            assertEquals("Re-read Golden Age", decoded.backupManga.first().notes)
            assertEquals(1, decoded.backupAnime.size)
            assertEquals("Cowboy Bebop", decoded.backupAnime.first().title)
            assertEquals("Bebop HD", decoded.backupAnime.first().customTitle)
            assertEquals("ja", decoded.backupAnime.first().audioLanguage)

            val preview = BackupManager.inspectBackup(modernFile)
            assertEquals(1, preview.animeCount)
            assertEquals(1, preview.mangaCount)
            assertEquals(2, preview.categoriesCount)

            // Streaming BackupDecoder & BackupFileValidator agree with BackupManager
            val decoder = BackupDecoder(proto)
            val meta = decoder.decodeMetadata(modernFile)
            assertEquals(1, meta.mangaCount)
            assertEquals(1, meta.animeCount)
            assertEquals(listOf("Berserk"), decoder.decodeMangaEntries(modernFile).toList().map { it.title })
            assertEquals(listOf("Cowboy Bebop"), decoder.decodeAnimeEntries(modernFile).toList().map { it.title })

            val validator = BackupFileValidator(
                backupDecoder = decoder,
                mangaSourceExists = { it != 1001L },
                animeSourceExists = { true },
            )
            val validation = validator.validate(modernFile)
            assertEquals(listOf("MangaDex"), validation.missingSources)
        } finally {
            modernFile.delete()
        }

        // 2. Legacy Android Backup payload (tags 3, 4, 103) auto-converts via BackupManager
        val legacyBackup = LegacyBackup(
            backupAnime = listOf(
                BackupAnime(source = 2002L, url = "/anime/samurai", title = "Samurai Champloo"),
            ),
            backupAnimeCategories = listOf(BackupCategory(name = "Action", order = 0L, id = 5L)),
            backupAnimeSources = listOf(BackupAnimeSource(name = "LegacySrc", sourceId = 2002L)),
        )
        val decodedLegacy = BackupManager.decodeBackupBytes(gzip(proto.encodeToByteArray(legacyBackup)))
        assertFalse(decodedLegacy.isLegacy)
        assertEquals(1, decodedLegacy.backupAnime.size)
        assertEquals("Samurai Champloo", decodedLegacy.backupAnime.first().title)
        assertEquals("Action", decodedLegacy.backupAnimeCategories.first().name)
    }

    @Test
    fun backupPreferenceWireFormatMatchesAndroidSealedValueOneToOne() {
        val legacyFullPrefs = listOf(
            AndroidBackupPreference("pref_str", StringPreferenceValue("hello")),
            AndroidBackupPreference("pref_int", IntPreferenceValue(42)),
            AndroidBackupPreference("pref_bool", BooleanPreferenceValue(true)),
            AndroidBackupPreference("pref_set", StringSetPreferenceValue(setOf("a", "b"))),
        )
        val legacyRoundTripped = legacyFullPrefs.map {
            proto.decodeFromByteArray<AndroidBackupPreference>(proto.encodeToByteArray(it))
        }
        assertEquals(legacyFullPrefs, legacyRoundTripped)

        // Desktop BackupManager now uses Android's exact sealed eu.kanade.tachiyomi.data.backup.models.BackupPreference
        val canonicalPrefs = listOf(
            ModelsBackupPreference("pref_str", ModelsStringPreferenceValue("hello")),
            ModelsBackupPreference("pref_int", ModelsIntPreferenceValue(42)),
            ModelsBackupPreference("pref_long", ModelsLongPreferenceValue(9_000_000_000L)),
            ModelsBackupPreference("pref_float", ModelsFloatPreferenceValue(1.5f)),
            ModelsBackupPreference("pref_bool", ModelsBooleanPreferenceValue(true)),
            ModelsBackupPreference("pref_set", ModelsStringSetPreferenceValue(setOf("a", "b"))),
        )
        val backup = Backup(isLegacy = false, backupPreferences = canonicalPrefs)
        val encoded = gzip(proto.encodeToByteArray(backup))
        val decoded = BackupManager.decodeBackupBytes(encoded)
        assertEquals(canonicalPrefs, decoded.backupPreferences)
    }

    @Test
    fun backupOptionsAndRestoreOptionsParityMatchesAndroidDefaultsOneToOne() {
        // Android BackupOptions (12 flags) round-trips through boolean array
        val androidBackup = AndroidBackupOptions(
            libraryEntries = true,
            categories = false,
            chapters = true,
            tracking = false,
            history = true,
            readEntries = false,
            appSettings = true,
            extensionStores = true,
            customButton = false,
            sourceSettings = true,
            privateSettings = true,
            extensions = true,
        )
        val backupArr = androidBackup.asBooleanArray()
        assertEquals(12, backupArr.size)
        assertEquals(androidBackup, AndroidBackupOptions.fromBooleanArray(backupArr))
        assertTrue(androidBackup.canCreate())
        assertFalse(
            AndroidBackupOptions(
                libraryEntries = false,
                categories = false,
                appSettings = false,
                extensionStores = false,
                customButton = false,
                sourceSettings = false,
            ).canCreate(),
        )

        // Android RestoreOptions (7 flags) round-trips through boolean array
        val androidRestore = AndroidRestoreOptions(
            libraryEntries = true,
            categories = true,
            appSettings = false,
            extensionStores = true,
            customButtons = false,
            sourceSettings = true,
            extensions = true,
        )
        val restoreArr = androidRestore.asBooleanArray()
        assertEquals(7, restoreArr.size)
        assertEquals(androidRestore, AndroidRestoreOptions.fromBooleanArray(restoreArr))
        assertTrue(androidRestore.canRestore())

        // 1:1 parity achieved: Desktop BackupOptions/RestoreOptions match Android's 12/7 defaults and flags
        assertEquals(AndroidBackupOptions(), DesktopBackupOptions().toAndroid())
        assertTrue(AndroidBackupOptions().asBooleanArray().contentEquals(DesktopBackupOptions().asBooleanArray()))
        assertEquals(AndroidRestoreOptions(), DesktopRestoreOptions().toAndroid())
        assertTrue(AndroidRestoreOptions().asBooleanArray().contentEquals(DesktopRestoreOptions().asBooleanArray()))
        assertTrue(DesktopBackupOptions().appSettings)
        assertTrue(DesktopBackupOptions().readEntries)
        assertFalse(DesktopBackupOptions().privateSettings)
        assertFalse(DesktopBackupOptions().extensions)
        assertTrue(DesktopRestoreOptions().appSettings)
        assertFalse(DesktopRestoreOptions().extensions)
    }

    @Test
    fun episodeImplAndMediaEntryCustomMetadataEffectiveFieldsParity() {
        // Android EpisodeImpl equality is keyed on (url, id)
        val epA = EpisodeImpl().apply {
            id = 5L
            url = "/ep/1"
            name = "Episode 1"
            seen = false
        }
        val epB = EpisodeImpl().apply {
            id = 5L
            url = "/ep/1"
            name = "Renamed Episode 1"
            seen = true
        }
        val epC = EpisodeImpl().apply {
            id = 6L
            url = "/ep/1"
            name = "Episode 1"
        }
        assertEquals(epA, epB)
        assertEquals(epA.hashCode(), epB.hashCode())
        assertNotEquals(epA, epC)

        // Desktop EpisodeItem / ChapterItem models & MediaEntry custom metadata precedence
        val item = EpisodeItem(id = 5L, animeId = 1L, url = "/ep/1", name = "Episode 1", seen = true)
        val ch = ChapterItem(id = 7L, mangaId = 2L, url = "/ch/1", name = "Chapter 1", read = true, lastPageRead = 14)
        assertTrue(item.seen)
        assertEquals(14L, ch.lastPageRead)

        val plain = MediaEntry(
            mediaType = MediaType.ANIME,
            sourceId = 1L,
            url = "/a/1",
            title = "Original Title",
            author = "Orig Author",
            artist = "Orig Artist",
            description = "Orig Desc",
            genres = listOf("Action"),
            thumbnailUrl = "https://example.invalid/cover.jpg",
            backgroundUrl = "https://example.invalid/bg.jpg",
        )
        assertFalse(plain.hasCustomMetadata)
        assertEquals("Original Title", plain.effectiveTitle)
        assertEquals("https://example.invalid/cover.jpg", plain.effectiveCoverUrl)

        val customized = plain.copy(
            customTitle = "Custom Title",
            customAuthor = "Custom Author",
            customGenres = listOf("Sci-Fi", "Drama"),
            customCoverPath = "C:/covers/custom.png",
        )
        assertTrue(customized.hasCustomMetadata)
        assertEquals("Custom Title", customized.effectiveTitle)
        assertEquals("Custom Author", customized.effectiveAuthor)
        assertEquals("Orig Artist", customized.effectiveArtist)
        assertEquals(listOf("Sci-Fi", "Drama"), customized.effectiveGenres)
        assertEquals("C:/covers/custom.png", customized.effectiveCoverUrl)
    }

    @Test
    fun deDupeConcurrentRequestsCoalescesLeadersAndRetriesAfterFailure() = runBlocking {
        // 1. Success path: follower waits for leader to finish before executing
        val dedupe = DeDupeConcurrentRequests<String>(isSuccess = { it.isNotEmpty() })
        val leaderEntered = CompletableDeferred<Unit>()
        val releaseLeader = CompletableDeferred<Unit>()
        val order = mutableListOf<String>()

        coroutineScope {
            val first = async {
                dedupe.apply("cover-key") {
                    order.add("leader-start")
                    leaderEntered.complete(Unit)
                    releaseLeader.await()
                    order.add("leader-end")
                    "cached"
                }
            }
            leaderEntered.await()
            val second = async {
                dedupe.apply("cover-key") {
                    order.add("follower-read-cache")
                    "cached"
                }
            }
            releaseLeader.complete(Unit)
            assertEquals("cached", first.await())
            assertEquals("cached", second.await())
        }
        assertEquals(listOf("leader-start", "leader-end", "follower-read-cache"), order)

        // 2. Failure path: when leader returns non-success, follower takes over cleanly
        val attempts = AtomicInteger(0)
        val retryDedupe = DeDupeConcurrentRequests<Boolean>(isSuccess = { it })
        val gate = CompletableDeferred<Unit>()
        val finishFail = CompletableDeferred<Unit>()
        coroutineScope {
            val failingLeader = async {
                retryDedupe.apply("retry-key") {
                    attempts.incrementAndGet()
                    gate.complete(Unit)
                    finishFail.await()
                    false
                }
            }
            gate.await()
            val follower = async {
                retryDedupe.apply("retry-key") {
                    attempts.incrementAndGet()
                    true
                }
            }
            finishFail.complete(Unit)
            assertFalse(failingLeader.await())
            assertTrue(follower.await())
        }
        assertEquals(2, attempts.get())
    }

    @Test
    fun discordNativeActivityConstantsAndInMemoryPreferenceStoreParity() {
        val activity = DiscordNativeActivity(
            name = "Animetail",
            state = "Episode 5",
            details = "Cowboy Bebop",
            largeImage = "cover",
            largeText = "Cowboy Bebop",
            smallImage = "logo",
            smallText = "Animetail",
        )
        assertEquals(DiscordNativeActivity.TYPE_WATCHING, activity.activityType)
        assertEquals(0, DiscordNativeActivity.TYPE_PLAYING)
        assertEquals(3, DiscordNativeActivity.TYPE_WATCHING)

        val store = InMemoryPreferenceStore(
            sequenceOf(
                InMemoryPreferenceStore.InMemoryPreference("theme", "DARK", "SYSTEM"),
                InMemoryPreferenceStore.InMemoryPreference("count", 7, 0),
                InMemoryPreferenceStore.InMemoryPreference("enabled", true, false),
            ),
        )
        val themePref = store.getString("theme", "SYSTEM")
        assertTrue(themePref.isSet())
        assertEquals("DARK", themePref.get())
        themePref.set("LIGHT")
        assertEquals("LIGHT", themePref.get())
        themePref.delete()
        assertFalse(themePref.isSet())
        assertEquals("SYSTEM", themePref.get())

        assertEquals(7, store.getInt("count", 0).get())
        assertTrue(store.getBoolean("enabled", false).get())
        assertEquals(setOf("x"), store.getStringSet("missing_set", setOf("x")).get())
    }

    private fun gzip(raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(raw) }
        return out.toByteArray()
    }
}
