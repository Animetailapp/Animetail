package com.animetail.desktop

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DesktopParityFinalTest {

    @Test
    fun `app settings defaults and legacy onboarding migration`(@TempDir tempDir: File) {
        val defaults = AppSettings()
        defaults.onboardingCompleted shouldBe false
        defaults.minimizeToTray shouldBe false
        defaults.desktopNotifications shouldBe true

        val freshFile = File(tempDir, "fresh-settings.json")
        val freshStore = SettingsStore(freshFile)
        freshStore.current.onboardingCompleted shouldBe false
        freshStore.current.minimizeToTray shouldBe false
        freshStore.current.desktopNotifications shouldBe true

        val legacyFile = File(tempDir, "legacy-settings.json")
        legacyFile.writeText("""{"appLanguage":"es","showHomeTab":true}""", Charsets.UTF_8)
        val legacyStore = SettingsStore(legacyFile)
        legacyStore.current.onboardingCompleted shouldBe true
        legacyStore.current.appLanguage shouldBe "es"
    }

    @Test
    fun `tracker startDate finishDate isPrivate and appSettings round-trip through db and backup`(
        @TempDir tempDir: File,
    ) {
        val backupFile = File(tempDir, "parity.tachibk")
        val sourceSettingsFile = File(tempDir, "source-settings.json")
        val sourceSettingsStore = SettingsStore(sourceSettingsFile)
        sourceSettingsStore.update {
            it.copy(
                onboardingCompleted = true,
                minimizeToTray = true,
                desktopNotifications = false,
                themeMode = DesktopThemeMode.DARK,
                appLanguage = "es",
            )
        }

        val startMs = 1704067200000L
        val finishMs = 1706745600000L

        val srcDbDir = File(tempDir, "source_db").apply { mkdirs() }
        val sourceExtras = DesktopExtrasStore(File(srcDbDir, "desktop_extras.db"))
        AndroidSqlDelightStore(srcDbDir).use { sourceDb ->
            sourceExtras.use {
                val animeId = sourceDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 101L,
                        url = "/anime/frieren",
                        title = "Frieren",
                        favorite = true,
                    ),
                )
                sourceDb.upsertTrack(
                    101L,
                    "/anime/frieren",
                    TrackItem(
                        mediaType = MediaType.ANIME,
                        entryId = animeId,
                        trackerId = TrackerIds.ANILIST,
                        remoteId = 154587L,
                        title = "Sousou no Frieren",
                        status = 2L,
                        progress = 28.0,
                        totalCount = 28L,
                        score = 9.5,
                        startDate = startMs,
                        finishDate = finishMs,
                        isPrivate = true,
                    ),
                )

                val savedTracks = sourceDb.getTracksByEntryId(MediaType.ANIME, animeId)
                savedTracks shouldHaveSize 1
                savedTracks.first().startDate shouldBe startMs
                savedTracks.first().finishDate shouldBe finishMs
                savedTracks.first().isPrivate shouldBe true

                BackupManager.exportBackup(
                    targetFile = backupFile,
                    sqlDelight = sourceDb,
                    extrasStore = sourceExtras,
                    options = BackupOptions(appSettings = true),
                    settingsStore = sourceSettingsStore,
                )
            }
        }

        val targetSettingsFile = File(tempDir, "target-settings.json")
        val targetSettingsStore = SettingsStore(targetSettingsFile)
        val tgtDbDir = File(tempDir, "target_db").apply { mkdirs() }
        val targetExtras = DesktopExtrasStore(File(tgtDbDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tgtDbDir).use { targetDb ->
            targetExtras.use {
                BackupManager.importBackup(
                    file = backupFile,
                    sqlDelight = targetDb,
                    extrasStore = targetExtras,
                    options = RestoreOptions(appSettings = true),
                    settingsStore = targetSettingsStore,
                )

                val entries = targetDb.getLibraryEntries(MediaType.ANIME, targetExtras)
                entries shouldHaveSize 1
                val restoredTracks = targetDb.getTracksByEntryId(MediaType.ANIME, entries.first().id)
                restoredTracks shouldHaveSize 1
                restoredTracks.first().startDate shouldBe startMs
                restoredTracks.first().finishDate shouldBe finishMs
                restoredTracks.first().isPrivate shouldBe true
            }
        }

        targetSettingsStore.current.minimizeToTray shouldBe true
        targetSettingsStore.current.desktopNotifications shouldBe false
        targetSettingsStore.current.themeMode shouldBe DesktopThemeMode.DARK
        targetSettingsStore.current.appLanguage shouldBe "es"
    }
}
