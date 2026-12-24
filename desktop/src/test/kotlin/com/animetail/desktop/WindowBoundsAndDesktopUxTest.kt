package com.animetail.desktop

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.classifyDroppedFiles
import com.animetail.desktop.ui.isSupportedBackupFile
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.Rectangle
import java.io.File

class WindowBoundsAndDesktopUxTest {

    @Test
    fun `window bounds store saves and reloads width height position and maximized state`(@TempDir tempDir: File) {
        val file = File(tempDir, "window-state.json")
        val store = WindowBoundsStore(file)

        store.load() shouldBe WindowBoundsState()

        val saved = WindowBoundsState(
            width = 1600,
            height = 920,
            x = 120,
            y = 80,
            maximized = true,
        )
        store.save(saved)
        store.load() shouldBe saved
    }

    @Test
    fun `window bounds store falls back to defaults on corrupted file`(@TempDir tempDir: File) {
        val file = File(tempDir, "window-state.json")
        file.writeText("{ invalid json !!!")
        val store = WindowBoundsStore(file)

        store.load() shouldBe WindowBoundsState()
    }

    @Test
    fun `sanitizeWindowBounds enforces minimum dimensions and keeps on-screen coordinates`() {
        val monitors = listOf(Rectangle(0, 0, 1920, 1080))
        val tiny = WindowBoundsState(width = 400, height = 300, x = 100, y = 100, maximized = false)

        val sanitized = sanitizeWindowBounds(tiny, monitors)
        sanitized.width shouldBe WindowBoundsState.MIN_WIDTH
        sanitized.height shouldBe WindowBoundsState.MIN_HEIGHT
        sanitized.x shouldBe 100
        sanitized.y shouldBe 100
    }

    @Test
    fun `sanitizeWindowBounds clears off-screen coordinates when monitor is disconnected`() {
        val monitors = listOf(Rectangle(0, 0, 1920, 1080))
        val offscreen = WindowBoundsState(width = 1280, height = 800, x = 2500, y = 150, maximized = false)

        val sanitized = sanitizeWindowBounds(offscreen, monitors)
        sanitized.width shouldBe 1280
        sanitized.height shouldBe 800
        sanitized.x shouldBe null
        sanitized.y shouldBe null
    }

    @Test
    fun `sanitizeWindowBounds keeps coordinates on secondary monitor`() {
        val monitors = listOf(
            Rectangle(0, 0, 1920, 1080),
            Rectangle(1920, 0, 2560, 1440),
        )
        val onSecondMonitor = WindowBoundsState(width = 1400, height = 900, x = 2100, y = 120, maximized = true)

        val sanitized = sanitizeWindowBounds(onSecondMonitor, monitors)
        sanitized shouldBe onSecondMonitor
    }

    @Test
    fun `visiblePrimaryRoutes respects hidden tabs settings`() {
        val allVisible = visiblePrimaryRoutes(AppSettings())
        allVisible shouldContainExactly listOf(
            DesktopRoute.Home,
            DesktopRoute.Library(MediaType.ANIME),
            DesktopRoute.Library(MediaType.MANGA),
            DesktopRoute.Updates,
            DesktopRoute.History,
            DesktopRoute.Browse(),
            DesktopRoute.More,
        )

        val minimal = visiblePrimaryRoutes(
            AppSettings(
                showHomeTab = false,
                showUpdatesTab = false,
                showHistoryTab = false,
            ),
        )
        minimal shouldContainExactly listOf(
            DesktopRoute.Library(MediaType.ANIME),
            DesktopRoute.Library(MediaType.MANGA),
            DesktopRoute.Browse(),
            DesktopRoute.More,
        )
    }

    @Test
    fun `classifyDroppedFiles routes apk and backup extensions accurately`(@TempDir tempDir: File) {
        val apk = File(tempDir, "aniyomi-es.apk").apply { writeText("apk") }
        val apkUpper = File(tempDir, "MANGA.APK").apply { writeText("apk") }
        val tachibk = File(tempDir, "animetail_2026.tachibk").apply { writeText("bk") }
        val protoGz = File(tempDir, "backup.proto.gz").apply { writeText("gz") }
        val txt = File(tempDir, "notes.txt").apply { writeText("txt") }
        val dir = File(tempDir, "folder").apply { mkdirs() }

        isSupportedBackupFile(tachibk) shouldBe true
        isSupportedBackupFile(protoGz) shouldBe true
        isSupportedBackupFile(txt) shouldBe false

        val result = classifyDroppedFiles(listOf(apk, apkUpper, tachibk, protoGz, txt, dir))
        result.apkFiles shouldHaveSize 2
        result.backupFiles shouldHaveSize 2
        result.unsupportedFiles shouldContainExactly listOf(txt)
    }
}
