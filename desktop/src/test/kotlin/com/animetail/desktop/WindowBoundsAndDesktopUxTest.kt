package com.animetail.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntRect
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.classifyDroppedFiles
import com.animetail.desktop.ui.components.HTCAPTION
import com.animetail.desktop.ui.components.HTCLIENT
import com.animetail.desktop.ui.components.HTMAXBUTTON
import com.animetail.desktop.ui.components.HTTOP
import com.animetail.desktop.ui.components.HTTOPLEFT
import com.animetail.desktop.ui.components.HTTOPRIGHT
import com.animetail.desktop.ui.components.ResizeEdge
import com.animetail.desktop.ui.components.computeNcCalcSizeTop
import com.animetail.desktop.ui.components.computeResizedBounds
import com.animetail.desktop.ui.components.computeUsableMonitorBounds
import com.animetail.desktop.ui.components.resolveTitleBarHitTest
import com.animetail.desktop.ui.components.toWin32ColorRef
import com.animetail.desktop.ui.components.unpackSignedHighWord
import com.animetail.desktop.ui.components.unpackSignedLowWord
import com.animetail.desktop.ui.isSupportedBackupFile
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.Insets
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

    @Test
    fun `computeUsableMonitorBounds subtracts taskbar insets and enforces minimum size`() {
        val bottomTaskbar = computeUsableMonitorBounds(
            monitorBounds = Rectangle(0, 0, 1920, 1080),
            screenInsets = Insets(0, 0, 48, 0),
        )
        bottomTaskbar shouldBe Rectangle(0, 0, 1920, 1032)

        val leftTaskbarSecondary = computeUsableMonitorBounds(
            monitorBounds = Rectangle(1920, 0, 2560, 1440),
            screenInsets = Insets(24, 60, 0, 0),
        )
        leftTaskbarSecondary shouldBe Rectangle(1980, 24, 2500, 1416)

        val clampedMin = computeUsableMonitorBounds(
            monitorBounds = Rectangle(0, 0, 800, 600),
            screenInsets = Insets(0, 0, 40, 0),
        )
        clampedMin shouldBe Rectangle(0, 0, WindowBoundsState.MIN_WIDTH, WindowBoundsState.MIN_HEIGHT)
    }

    @Test
    fun `computeResizedBounds supports all eight edges and anchors opposite edge at min size`() {
        val start = Rectangle(200, 150, 1200, 800)

        computeResizedBounds(start, dx = -50, dy = 0, edge = ResizeEdge.LEFT) shouldBe
            Rectangle(150, 150, 1250, 800)
        computeResizedBounds(start, dx = 80, dy = 0, edge = ResizeEdge.RIGHT) shouldBe
            Rectangle(200, 150, 1280, 800)
        computeResizedBounds(start, dx = 0, dy = -40, edge = ResizeEdge.TOP) shouldBe
            Rectangle(200, 110, 1200, 840)
        computeResizedBounds(start, dx = 0, dy = 60, edge = ResizeEdge.BOTTOM) shouldBe
            Rectangle(200, 150, 1200, 860)

        computeResizedBounds(start, dx = -30, dy = -20, edge = ResizeEdge.TOP_LEFT) shouldBe
            Rectangle(170, 130, 1230, 820)
        computeResizedBounds(start, dx = 30, dy = -20, edge = ResizeEdge.TOP_RIGHT) shouldBe
            Rectangle(200, 130, 1230, 820)
        computeResizedBounds(start, dx = -30, dy = 20, edge = ResizeEdge.BOTTOM_LEFT) shouldBe
            Rectangle(170, 150, 1230, 820)
        computeResizedBounds(start, dx = 30, dy = 20, edge = ResizeEdge.BOTTOM_RIGHT) shouldBe
            Rectangle(200, 150, 1230, 820)

        // Shrinking beyond minWidth/minHeight from TOP_LEFT keeps right (1400) and bottom (950) fixed
        val clamped = computeResizedBounds(start, dx = 500, dy = 400, edge = ResizeEdge.TOP_LEFT)
        clamped.width shouldBe WindowBoundsState.MIN_WIDTH
        clamped.height shouldBe WindowBoundsState.MIN_HEIGHT
        (clamped.x + clamped.width) shouldBe (start.x + start.width)
        (clamped.y + clamped.height) shouldBe (start.y + start.height)
    }

    @Test
    fun `toWin32ColorRef packs RGB into 0x00BBGGRR format`() {
        toWin32ColorRef(Color(0xFF123456)) shouldBe 0x00563412
        toWin32ColorRef(Color.White) shouldBe 0x00FFFFFF
        toWin32ColorRef(Color.Black) shouldBe 0x00000000
    }

    @Test
    fun `unpackSignedLowWord and unpackSignedHighWord handle positive and negative monitor coordinates`() {
        val posPacked = (240 shl 16) or (1280 and 0xFFFF)
        unpackSignedLowWord(posPacked.toLong()) shouldBe 1280
        unpackSignedHighWord(posPacked.toLong()) shouldBe 240

        val negX = -120
        val negY = -45
        val negPacked = (negY shl 16) or (negX and 0xFFFF)
        unpackSignedLowWord(negPacked.toLong()) shouldBe -120
        unpackSignedHighWord(negPacked.toLong()) shouldBe -45
    }

    @Test
    fun `computeNcCalcSizeTop removes titlebar when floating and preserves work area when maximized`() {
        computeNcCalcSizeTop(origLeft = 100, origTop = 50, defLeft = 108, isMaximized = false) shouldBe 50
        computeNcCalcSizeTop(origLeft = -8, origTop = -8, defLeft = 0, isMaximized = true) shouldBe 0
        computeNcCalcSizeTop(origLeft = 0, origTop = 0, defLeft = 0, isMaximized = true) shouldBe 0
    }

    @Test
    fun `resolveTitleBarHitTest handles borders snap layouts interactive buttons and caption drag`() {
        val maxRect = IntRect(left = 1260, top = 0, right = 1304, bottom = 40)
        val interactive = listOf(
            IntRect(left = 1216, top = 0, right = 1260, bottom = 40), // minimize
            IntRect(left = 1304, top = 0, right = 1348, bottom = 40), // close
            IntRect(left = 1100, top = 5, right = 1130, bottom = 35), // pin
        )

        // Floating top resize edges & corners
        resolveTitleBarHitTest(600, 2, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTTOP
        resolveTitleBarHitTest(4, 2, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTTOPLEFT
        resolveTitleBarHitTest(1344, 2, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTTOPRIGHT

        // Maximized disables top resize edge (Fitts's law at y = 0)
        resolveTitleBarHitTest(600, 0, 1348, true, false, 96, 40, maxRect, interactive) shouldBe HTCAPTION
        resolveTitleBarHitTest(1280, 0, 1348, true, false, 96, 40, maxRect, interactive) shouldBe HTMAXBUTTON

        // Maximize button -> HTMAXBUTTON (triggers Win11 Snap Layouts)
        resolveTitleBarHitTest(1280, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTMAXBUTTON

        // Interactive controls -> HTCLIENT
        resolveTitleBarHitTest(1240, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCLIENT
        resolveTitleBarHitTest(1320, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCLIENT
        resolveTitleBarHitTest(1115, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCLIENT

        // Brand/breadcrumb/empty caption area -> HTCAPTION
        resolveTitleBarHitTest(50, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCAPTION
        resolveTitleBarHitTest(600, 20, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCAPTION

        // Below title bar -> HTCLIENT
        resolveTitleBarHitTest(600, 41, 1348, false, false, 96, 40, maxRect, interactive) shouldBe HTCLIENT

        // Fullscreen -> HTCLIENT
        resolveTitleBarHitTest(600, 10, 1348, false, true, 96, 40, maxRect, interactive) shouldBe HTCLIENT
    }
}
