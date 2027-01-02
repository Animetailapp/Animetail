package com.animetail.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CrashLogger
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.ProvideDesktopStrings
import com.animetail.desktop.ui.AppShell
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopWindowFrame
import com.animetail.desktop.ui.components.WindowsCustomFrameController
import com.animetail.desktop.ui.isSupportedBackupFile
import com.animetail.desktop.ui.routeDisplayLabel
import com.animetail.desktop.ui.theme.AnimetailTheme
import eu.kanade.presentation.crash.CrashScreen
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.crash.GlobalExceptionHandler
import eu.kanade.tachiyomi.data.coil.AnimeCoverKeyer
import eu.kanade.tachiyomi.data.coil.AnimeImageFetcher
import eu.kanade.tachiyomi.data.coil.BufferedSourceFetcher
import eu.kanade.tachiyomi.data.coil.CoverRequestInterceptor
import eu.kanade.tachiyomi.data.coil.DesktopImageDecoder
import eu.kanade.tachiyomi.data.coil.ExtensionIconFetcher
import eu.kanade.tachiyomi.data.coil.MangaCoverFetcher
import eu.kanade.tachiyomi.data.coil.MangaCoverKeyer
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.base.delegate.ThemingDelegateImpl
import eu.kanade.tachiyomi.ui.deeplink.anime.DeepLinkAnimeActivity
import eu.kanade.tachiyomi.ui.deeplink.manga.DeepLinkMangaActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Image
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.Rectangle
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.awt.dnd.DropTargetEvent
import java.awt.dnd.DropTargetListener
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.imageio.ImageIO
import javax.swing.JOptionPane
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

private val fatalDialogShown = AtomicBoolean(false)

@Serializable
data class WindowBoundsState(
    val width: Int = DEFAULT_WIDTH,
    val height: Int = DEFAULT_HEIGHT,
    val x: Int? = null,
    val y: Int? = null,
    val maximized: Boolean = false,
) {
    companion object {
        const val MIN_WIDTH = 960
        const val MIN_HEIGHT = 640
        const val DEFAULT_WIDTH = 1360
        const val DEFAULT_HEIGHT = 860
    }
}

class WindowBoundsStore(
    private val file: File,
    private val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
) {
    fun load(): WindowBoundsState {
        if (!file.exists()) return WindowBoundsState()
        return runCatching {
            json.decodeFromString<WindowBoundsState>(file.readText(Charsets.UTF_8))
        }.getOrElse { WindowBoundsState() }
    }

    fun save(state: WindowBoundsState) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            val encoded = json.encodeToString(state)
            temp.writeText(encoded, Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(encoded, Charsets.UTF_8)
                temp.delete()
            }
        }
    }
}

internal fun availableScreenBounds(): List<Rectangle> = runCatching {
    if (GraphicsEnvironment.isHeadless()) return emptyList()
    GraphicsEnvironment.getLocalGraphicsEnvironment()
        .screenDevices
        .map { it.defaultConfiguration.bounds }
}.getOrDefault(emptyList())

internal fun sanitizeWindowBounds(
    raw: WindowBoundsState,
    screenBounds: List<Rectangle>,
): WindowBoundsState {
    val width = raw.width.coerceAtLeast(WindowBoundsState.MIN_WIDTH)
    val height = raw.height.coerceAtLeast(WindowBoundsState.MIN_HEIGHT)
    val x = raw.x
    val y = raw.y
    if (x == null || y == null) {
        return raw.copy(width = width, height = height, x = null, y = null)
    }
    if (screenBounds.isEmpty()) {
        return raw.copy(width = width, height = height)
    }
    val visibleAnchor = Rectangle(x, y, width.coerceAtMost(200), 60)
    val onAnyScreen = screenBounds.any { screen ->
        val intersection = screen.intersection(visibleAnchor)
        !intersection.isEmpty && intersection.width >= 60 && intersection.height >= 24
    }
    return if (onAnyScreen) {
        raw.copy(width = width, height = height)
    } else {
        raw.copy(width = width, height = height, x = null, y = null)
    }
}

internal fun captureWindowBounds(
    windowState: WindowState,
    lastFloating: WindowBoundsState,
): WindowBoundsState {
    val placement = windowState.placement
    if (placement == WindowPlacement.Floating) {
        val w = windowState.size.width.value.roundToInt().coerceAtLeast(WindowBoundsState.MIN_WIDTH)
        val h = windowState.size.height.value.roundToInt().coerceAtLeast(WindowBoundsState.MIN_HEIGHT)
        val pos = windowState.position
        val x = if (pos.isSpecified) pos.x.value.roundToInt() else lastFloating.x
        val y = if (pos.isSpecified) pos.y.value.roundToInt() else lastFloating.y
        return WindowBoundsState(width = w, height = h, x = x, y = y, maximized = false)
    }
    return lastFloating.copy(maximized = placement == WindowPlacement.Maximized)
}

internal fun visiblePrimaryRoutes(settings: AppSettings): List<DesktopRoute> = buildList {
    if (settings.showHomeTab) add(DesktopRoute.Home)
    add(DesktopRoute.Library(MediaType.ANIME))
    add(DesktopRoute.Library(MediaType.MANGA))
    if (settings.showUpdatesTab) add(DesktopRoute.Updates)
    if (settings.showHistoryTab) add(DesktopRoute.History)
    add(DesktopRoute.Browse())
    add(DesktopRoute.More)
}

internal fun handleGlobalShortcutEvent(
    event: KeyEvent,
    appState: DesktopAppState,
    settings: AppSettings,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (appState.isAppLocked.value) return false

    if (event.key == Key.Escape) {
        if (appState.showShortcutsDialog.value) {
            appState.setShowShortcutsDialog(false)
            return true
        }
        if (appState.pendingBackupRestore.value != null) {
            appState.dismissPendingBackupRestore()
            return true
        }
        return false
    }

    val route = appState.currentRoute.value
    val isFullscreenContent = route is DesktopRoute.Player || route is DesktopRoute.Reader
    if (isFullscreenContent) return false

    val primaryMod = event.isCtrlPressed || event.isMetaPressed
    if (event.key == Key.F1 && !primaryMod && !event.isAltPressed) {
        appState.toggleShortcutsDialog()
        return true
    }
    if (primaryMod && !event.isAltPressed && event.key == Key.Slash) {
        appState.toggleShortcutsDialog()
        return true
    }
    if (primaryMod && !event.isAltPressed && !event.isShiftPressed && event.key == Key.Comma) {
        if (route !is DesktopRoute.Settings) {
            appState.push(DesktopRoute.Settings())
        }
        return true
    }
    if (event.isAltPressed && !primaryMod && !event.isShiftPressed && event.key == Key.DirectionLeft) {
        if (appState.canPop) {
            appState.pop()
            return true
        }
        return false
    }
    if (primaryMod && !event.isAltPressed && !event.isShiftPressed) {
        val tabIndex = when (event.key) {
            Key.One, Key.NumPad1 -> 0
            Key.Two, Key.NumPad2 -> 1
            Key.Three, Key.NumPad3 -> 2
            Key.Four, Key.NumPad4 -> 3
            Key.Five, Key.NumPad5 -> 4
            Key.Six, Key.NumPad6 -> 5
            Key.Seven, Key.NumPad7 -> 6
            else -> -1
        }
        if (tabIndex >= 0) {
            val routes = visiblePrimaryRoutes(settings)
            routes.getOrNull(tabIndex)?.let { target ->
                appState.navigateRoot(target)
                return true
            }
        }
    }
    return false
}

private fun extractDroppedFiles(transferable: java.awt.datatransfer.Transferable): List<File> {
    if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return emptyList()
    return runCatching {
        @Suppress("UNCHECKED_CAST")
        (transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<*>)
            ?.filterIsInstance<File>()
            .orEmpty()
    }.getOrDefault(emptyList())
}

private fun hasSupportedDropCandidate(files: List<File>): Boolean = files.any { file ->
    file.extension.equals("apk", ignoreCase = true) || isSupportedBackupFile(file)
}

internal fun buildWindowTitle(strings: DesktopStrings, route: DesktopRoute): String {
    val appTitle = strings.getOrDefault("desktop_app_title", "Animetail Desktop")
    val section = routeDisplayLabel(route, strings)
    return if (section.isBlank()) appTitle else "$appTitle — $section"
}

private fun showStartupErrorDialog(logFile: File, error: Throwable) {
    if (!fatalDialogShown.compareAndSet(false, true)) return
    val show = Runnable {
        runCatching {
            val detail = "${error::class.simpleName}: ${error.message}"
            val message = LocaleManager.trOrDefault(
                "desktop_startup_error_message",
                "Failed to start Animetail Desktop:\n%1\$s\n\nLog: %2\$s",
                detail,
                logFile.absolutePath,
            )
            val title = LocaleManager.trOrDefault(
                "desktop_startup_error_title",
                "Animetail Desktop — Error",
            )
            JOptionPane.showMessageDialog(
                null,
                message,
                title,
                JOptionPane.ERROR_MESSAGE,
            )
        }
    }
    if (SwingUtilities.isEventDispatchThread()) {
        show.run()
    } else {
        SwingUtilities.invokeLater(show)
    }
}

internal data class StartupArgs(
    val deepLinks: List<String> = emptyList(),
    val files: List<File> = emptyList(),
)

internal fun parseStartupArgs(args: Array<String>): StartupArgs {
    val deepLinks = mutableListOf<String>()
    val files = mutableListOf<File>()
    for (raw in args) {
        val trimmed = raw.trim().trim('"')
        if (trimmed.isEmpty()) continue
        if (trimmed.startsWith("animetail://", ignoreCase = true) ||
            trimmed.startsWith("app.animetail:", ignoreCase = true)
        ) {
            deepLinks.add(trimmed)
        } else {
            val candidate = File(trimmed)
            if (candidate.isFile && (
                    candidate.extension.equals("apk", ignoreCase = true) ||
                        isSupportedBackupFile(candidate)
                    )
            ) {
                files.add(candidate)
            }
        }
    }
    return StartupArgs(deepLinks = deepLinks, files = files)
}

internal fun parseQueryParams(rawQuery: String?): Map<String, String> {
    if (rawQuery.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    for (pair in rawQuery.split('&')) {
        if (pair.isBlank()) continue
        val idx = pair.indexOf('=')
        if (idx < 0) {
            result[URLDecoder.decode(pair, Charsets.UTF_8)] = ""
        } else {
            val k = URLDecoder.decode(pair.substring(0, idx), Charsets.UTF_8)
            val v = URLDecoder.decode(pair.substring(idx + 1), Charsets.UTF_8)
            result[k] = v
        }
    }
    return result
}

internal fun handleDeepLinkUri(rawUri: String, appState: DesktopAppState): Boolean {
    if (com.animetail.desktop.track.TrackerOAuthHelper.isOAuthCallbackUri(rawUri)) {
        return com.animetail.desktop.track.TrackerOAuthHelper.handleOAuthCallback(rawUri, appState)
    }
    val uri = runCatching { URI(rawUri) }.getOrNull() ?: return false
    if (!uri.scheme.equals("animetail", ignoreCase = true)) return false
    val host = uri.host.orEmpty().lowercase()
    val pathSegments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
    val params = parseQueryParams(uri.rawQuery)

    return when (host) {
        "home" -> {
            appState.navigateRoot(DesktopRoute.Home)
            true
        }

        "library" -> {
            val type = when (pathSegments.firstOrNull()?.lowercase()) {
                "manga" -> MediaType.MANGA
                else -> MediaType.ANIME
            }
            appState.navigateRoot(DesktopRoute.Library(type))
            true
        }

        "anime" -> {
            if (DeepLinkAnimeActivity.extractQuery(rawUri).isNotBlank()) {
                DeepLinkAnimeActivity.handle(rawUri, appState)
            } else {
                appState.navigateRoot(DesktopRoute.Library(MediaType.ANIME))
                true
            }
        }

        "manga" -> {
            if (DeepLinkMangaActivity.extractQuery(rawUri).isNotBlank()) {
                DeepLinkMangaActivity.handle(rawUri, appState)
            } else {
                appState.navigateRoot(DesktopRoute.Library(MediaType.MANGA))
                true
            }
        }

        "updates" -> {
            appState.navigateRoot(DesktopRoute.Updates)
            true
        }

        "history" -> {
            appState.navigateRoot(DesktopRoute.History)
            true
        }

        "browse" -> {
            appState.navigateRoot(DesktopRoute.Browse())
            true
        }

        "more" -> {
            appState.navigateRoot(DesktopRoute.More)
            true
        }

        "settings" -> {
            appState.push(DesktopRoute.Settings())
            true
        }

        "downloads" -> {
            appState.push(DesktopRoute.DownloadsLibrary)
            true
        }

        "stream", "play" -> {
            val url = params["url"].orEmpty()
            if (url.isNotBlank()) {
                appState.openDirectStream(
                    title = params["title"].orEmpty().ifBlank { url },
                    url = url,
                )
                true
            } else {
                appState.navigateRoot(DesktopRoute.More)
                true
            }
        }

        "search" -> {
            appState.navigateRoot(DesktopRoute.Browse(initialQuery = params["q"].orEmpty()))
            true
        }

        else -> false
    }
}

private val UNSUPPORTED_ANDROID_CLASS_PREFIXES = listOf(
    "android/webkit/",
    "android.webkit.",
    "android/view/",
    "android.view.",
    "android/widget/",
    "android.widget.",
)

private fun rootMissingClassMessage(throwable: Throwable): String {
    var cur: Throwable? = throwable
    var depth = 0
    while (cur != null && depth < 8) {
        if (cur is NoClassDefFoundError || cur is ClassNotFoundException) {
            return cur.message?.trim().orEmpty().ifBlank { cur::class.java.simpleName }
        }
        cur = cur.cause
        depth++
    }
    return throwable.message?.trim().orEmpty().ifBlank { throwable::class.java.simpleName }
}

private fun isNonFatalExtensionAndroidApiError(throwable: Throwable): Boolean {
    val threadName = Thread.currentThread().name.orEmpty()
    if (threadName.startsWith("AWT-EventQueue") || threadName == "main") return false
    var cur: Throwable? = throwable
    var depth = 0
    while (cur != null && depth < 8) {
        if (cur is NoClassDefFoundError || cur is ClassNotFoundException) {
            val msg = cur.message.orEmpty()
            if (UNSUPPORTED_ANDROID_CLASS_PREFIXES.any { msg.contains(it) }) {
                return true
            }
        }
        cur = cur.cause
        depth++
    }
    return false
}

fun main(args: Array<String>) {
    val paths = AppPaths()
    paths.ensureDirectories()
    CrashLogger.configure(paths)
    logcat.LogcatBridge.configure(paths, logcat.LogPriority.INFO)
    eu.kanade.tachiyomi.data.torrent.service.TorrentServerService.configure(paths)
    val startupArgs = parseStartupArgs(args)
    if (com.animetail.desktop.core.WindowsProtocolHandler.forwardToRunningInstance(startupArgs.deepLinks)) {
        return
    }
    val activeAppState = AtomicReference<DesktopAppState?>(null)

    GlobalExceptionHandler.install(paths) { throwable ->
        val appState = activeAppState.get()
        if (appState != null) {
            if (isNonFatalExtensionAndroidApiError(throwable)) {
                runCatching {
                    appState.showMessage(
                        LocaleManager.trOrDefault(
                            "desktop_ext_android_api_unsupported",
                            "An extension tried to use an unavailable Android API (%s). See crash.log.",
                            rootMissingClassMessage(throwable),
                        ),
                    )
                }
                return@install
            }
            appState.reportCrash(throwable)
            runCatching {
                appState.showMessage(
                    LocaleManager.trOrDefault(
                        "desktop_unexpected_error",
                        "Unexpected error (%s): check crash.log",
                        throwable.formattedMessage,
                    ),
                )
            }
        } else {
            val logFile = File(paths.logsDir, "crash.log")
            SwingUtilities.invokeLater {
                showStartupErrorDialog(logFile, throwable)
            }
        }
    }

    try {
        InjektBootstrap.init(paths)

        val network = Injekt.get<NetworkHelper>()
        val settingsStore = SettingsStore(paths.settingsFile)
        logcat.LogcatBridge.configure(
            paths,
            if (settingsStore.settings.value.verboseLogging) {
                logcat.LogPriority.VERBOSE
            } else {
                logcat.LogPriority.INFO
            },
        )
        val dbDir = paths.databaseFile.parentFile ?: paths.rootDir
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        sqlDelight.migrateFromLegacySqliteFile(paths.databaseFile, extrasStore)
        val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)

        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components {
                    add(CoverRequestInterceptor())
                    add(AnimeCoverKeyer())
                    add(MangaCoverKeyer())
                    add(AnimeImageFetcher.Factory(appState.animeCoverCache))
                    add(MangaCoverFetcher.Factory(appState.mangaCoverCache))
                    add(ExtensionIconFetcher.Factory())
                    add(BufferedSourceFetcher.Factory())
                    add(OkHttpNetworkFetcherFactory(callFactory = { network.client }))
                }
                .build()
        }
        val windowBoundsStore = WindowBoundsStore(File(paths.rootDir, "window-state.json"))
        val initialBounds = sanitizeWindowBounds(windowBoundsStore.load(), availableScreenBounds())
        activeAppState.set(appState)
        com.animetail.desktop.core.WindowsProtocolHandler.registerWindowsSchemesIfPackaged()
        com.animetail.desktop.core.WindowsProtocolHandler.startListener { incomingUri ->
            handleDeepLinkUri(incomingUri, appState)
        }

        // Dispatch CLI deep links (animetail://...) and file arguments (.apk, .tachibk, .aniyomibk)
        if (startupArgs.files.isNotEmpty()) {
            appState.handleDroppedFiles(startupArgs.files)
        }
        startupArgs.deepLinks.forEach { link ->
            handleDeepLinkUri(link, appState)
        }

        Runtime.getRuntime().addShutdownHook(
            Thread {
                com.animetail.desktop.core.WindowsProtocolHandler.stopListener()
                activeAppState.set(null)
                appState.shutdown()
            },
        )

        application {
            val windowState = rememberWindowState(
                placement = if (initialBounds.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
                position = if (initialBounds.x != null && initialBounds.y != null) {
                    WindowPosition.Absolute(initialBounds.x.dp, initialBounds.y.dp)
                } else {
                    WindowPosition.Aligned(Alignment.Center)
                },
                size = DpSize(initialBounds.width.dp, initialBounds.height.dp),
            )
            var lastFloatingBounds by remember { mutableStateOf(initialBounds.copy(maximized = false)) }
            var placementBeforeFullscreen by remember {
                mutableStateOf(if (initialBounds.maximized) WindowPlacement.Maximized else WindowPlacement.Floating)
            }
            val settings by remember { settingsStore.settings }.collectAsState()
            val currentRoute by remember { appState.currentRoute }.collectAsState()
            val isFullscreen by remember { appState.isFullscreen }.collectAsState()
            val alwaysOnTop by remember { appState.alwaysOnTop }.collectAsState()
            val activeStrings = remember(settings.appLanguage) {
                LocaleManager.setLanguage(settings.appLanguage)
            }
            LaunchedEffect(settings.timeFormat) {
                LocaleManager.setTimeFormat(settings.timeFormat)
            }
            val windowTitle = remember(activeStrings, currentRoute) {
                buildWindowTitle(activeStrings, currentRoute)
            }
            val windowIconImage: Image? = remember {
                runCatching {
                    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")
                    stream?.let { DesktopImageDecoder.decode(it) }
                }.getOrNull()
            }
            val windowIcon = remember(windowIconImage) {
                runCatching {
                    (windowIconImage as? java.awt.image.BufferedImage)?.let {
                        BitmapPainter(it.toComposeImageBitmap())
                    }
                }.getOrNull()
            }
            var isWindowVisible by remember { mutableStateOf(true) }
            var trayRegistered by remember { mutableStateOf(false) }
            var showExitConfirm by remember { mutableStateOf(false) }
            var trayOpenItem by remember { mutableStateOf<MenuItem?>(null) }
            var trayExitItem by remember { mutableStateOf<MenuItem?>(null) }

            val performExit = {
                val finalBounds = if (windowState.placement == WindowPlacement.Fullscreen) {
                    lastFloatingBounds.copy(maximized = placementBeforeFullscreen == WindowPlacement.Maximized)
                } else {
                    captureWindowBounds(windowState, lastFloatingBounds)
                }
                windowBoundsStore.save(finalBounds)
                activeAppState.set(null)
                appState.setDesktopNotificationSink(null)
                appState.shutdown()
                exitApplication()
            }

            LaunchedEffect(activeStrings, trayOpenItem, trayExitItem) {
                trayOpenItem?.label = activeStrings.getOrDefault("desktop_tray_open", "Open Animetail")
                trayExitItem?.label = activeStrings.getOrDefault("desktop_tray_exit", "Exit")
            }

            DisposableEffect(windowIconImage) {
                var registeredTrayIcon: TrayIcon? = null
                if (SystemTray.isSupported() && windowIconImage != null) {
                    runCatching {
                        val tray = SystemTray.getSystemTray()
                        val popup = PopupMenu()
                        val openItem = MenuItem(
                            activeStrings.getOrDefault("desktop_tray_open", "Open Animetail"),
                        ).apply {
                            addActionListener {
                                isWindowVisible = true
                                windowState.isMinimized = false
                            }
                        }
                        val exitItem = MenuItem(
                            activeStrings.getOrDefault("desktop_tray_exit", "Exit"),
                        ).apply {
                            addActionListener { performExit() }
                        }
                        trayOpenItem = openItem
                        trayExitItem = exitItem
                        popup.add(openItem)
                        popup.addSeparator()
                        popup.add(exitItem)

                        val icon = TrayIcon(
                            windowIconImage,
                            activeStrings.getOrDefault("desktop_app_title", "Animetail Desktop"),
                            popup,
                        ).apply {
                            isImageAutoSize = true
                            addActionListener {
                                isWindowVisible = true
                                windowState.isMinimized = false
                            }
                        }
                        tray.add(icon)
                        registeredTrayIcon = icon
                        trayRegistered = true
                        appState.setDesktopNotificationSink { title, message ->
                            SwingUtilities.invokeLater {
                                runCatching {
                                    icon.displayMessage(title, message, TrayIcon.MessageType.INFO)
                                }
                            }
                        }
                    }
                }
                onDispose {
                    trayOpenItem = null
                    trayExitItem = null
                    appState.setDesktopNotificationSink(null)
                    registeredTrayIcon?.let { icon ->
                        runCatching { SystemTray.getSystemTray().remove(icon) }
                    }
                    trayRegistered = false
                }
            }

            LaunchedEffect(isFullscreen) {
                if (isFullscreen) {
                    if (windowState.placement != WindowPlacement.Fullscreen) {
                        placementBeforeFullscreen = windowState.placement
                    }
                    windowState.placement = WindowPlacement.Fullscreen
                } else if (windowState.placement == WindowPlacement.Fullscreen) {
                    windowState.placement = placementBeforeFullscreen
                }
            }

            LaunchedEffect(windowState) {
                snapshotFlow {
                    Triple(windowState.placement, windowState.size, windowState.position)
                }.collectLatest { (placement, _, _) ->
                    if (placement == WindowPlacement.Fullscreen) return@collectLatest
                    val captured = captureWindowBounds(windowState, lastFloatingBounds)
                    if (placement == WindowPlacement.Floating) {
                        lastFloatingBounds = captured
                    }
                    delay(400L)
                    windowBoundsStore.save(captured)
                }
            }

            val useNativeWindowsFrame = remember { WindowsCustomFrameController.isSupported }

            val handleCloseRequest = {
                when {
                    settings.minimizeToTray && trayRegistered -> isWindowVisible = false
                    settings.confirmExit -> showExitConfirm = true
                    else -> performExit()
                }
            }

            Window(
                onCloseRequest = handleCloseRequest,
                visible = isWindowVisible,
                title = windowTitle,
                icon = windowIcon,
                state = windowState,
                undecorated = !useNativeWindowsFrame,
                alwaysOnTop = alwaysOnTop,
                onPreviewKeyEvent = { keyEvent ->
                    handleGlobalShortcutEvent(keyEvent, appState, settings)
                },
            ) {
                window.minimumSize = Dimension(WindowBoundsState.MIN_WIDTH, WindowBoundsState.MIN_HEIGHT)

                LaunchedEffect(isWindowVisible) {
                    if (isWindowVisible) {
                        runCatching {
                            window.toFront()
                            window.requestFocus()
                        }
                    }
                }

                DisposableEffect(window) {
                    val dropListener = object : DropTargetListener {
                        override fun dragEnter(dtde: DropTargetDragEvent) {
                            if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                                appState.setDraggingFile(true)
                            } else {
                                dtde.rejectDrag()
                            }
                        }

                        override fun dragOver(dtde: DropTargetDragEvent) {
                            if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                            } else {
                                dtde.rejectDrag()
                            }
                        }

                        override fun dropActionChanged(dtde: DropTargetDragEvent) = Unit

                        override fun dragExit(dte: DropTargetEvent) {
                            appState.setDraggingFile(false)
                        }

                        override fun drop(dtde: DropTargetDropEvent) {
                            appState.setDraggingFile(false)
                            if (!dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.rejectDrop()
                                return
                            }
                            dtde.acceptDrop(DnDConstants.ACTION_COPY)
                            val dropped = extractDroppedFiles(dtde.transferable)
                            dtde.dropComplete(true)
                            if (dropped.isNotEmpty() || hasSupportedDropCandidate(dropped)) {
                                appState.handleDroppedFiles(dropped)
                            }
                        }
                    }
                    val target = DropTarget(window, DnDConstants.ACTION_COPY, dropListener, true)
                    window.dropTarget = target
                    onDispose {
                        appState.setDraggingFile(false)
                        if (window.dropTarget === target) {
                            window.dropTarget = null
                        }
                    }
                }

                ProvideDesktopStrings(languageTag = settings.appLanguage) {
                    val themingDelegate = remember { ThemingDelegateImpl() }
                    val domainMode = when (settings.themeMode) {
                        com.animetail.desktop.core.DesktopThemeMode.LIGHT -> eu.kanade.domain.ui.model.ThemeMode.LIGHT
                        com.animetail.desktop.core.DesktopThemeMode.DARK -> eu.kanade.domain.ui.model.ThemeMode.DARK
                        com.animetail.desktop.core.DesktopThemeMode.SYSTEM -> eu.kanade.domain.ui.model.ThemeMode.SYSTEM
                    }
                    val isDarkTheme = themingDelegate.resolveDarkTheme(domainMode, isSystemInDarkTheme())
                    val lastCrash by remember { appState.lastCrash }.collectAsState()
                    AnimetailTheme(
                        colorTheme = settings.colorTheme,
                        themeMode = settings.themeMode,
                        amoledDark = settings.amoledDark,
                        customThemeColorHex = settings.customThemeColorHex,
                        systemIsDark = isSystemInDarkTheme(),
                    ) {
                        val activeCrash = lastCrash
                        if (activeCrash != null) {
                            val stackText = remember(activeCrash) {
                                activeCrash.formattedMessage + "\n\n" + activeCrash.stackTraceToString().take(8000)
                            }
                            DesktopWindowFrame(
                                window = window,
                                windowState = windowState,
                                appState = appState,
                                settings = settings,
                                isDarkTheme = isDarkTheme,
                                isFullscreen = isFullscreen,
                                isWindowVisible = isWindowVisible,
                                lastFloatingBounds = lastFloatingBounds,
                                useNativeWindowsFrame = useNativeWindowsFrame,
                                onCloseRequest = handleCloseRequest,
                            ) {
                                CrashScreen(
                                    exceptionText = stackText,
                                    onRestartClick = {
                                        appState.clearCrash()
                                        appState.navigateRoot(DesktopRoute.Home)
                                    },
                                    onCopyClick = {
                                        runCatching {
                                            java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                                java.awt.datatransfer.StringSelection(stackText),
                                                null,
                                            )
                                        }
                                    },
                                )
                            }
                        } else {
                            DesktopWindowFrame(
                                window = window,
                                windowState = windowState,
                                appState = appState,
                                settings = settings,
                                isDarkTheme = isDarkTheme,
                                isFullscreen = isFullscreen,
                                isWindowVisible = isWindowVisible,
                                lastFloatingBounds = lastFloatingBounds,
                                useNativeWindowsFrame = useNativeWindowsFrame,
                                onCloseRequest = handleCloseRequest,
                            ) {
                                AppShell(appState)
                            }
                        }
                        if (showExitConfirm) {
                            AlertDialog(
                                onDismissRequest = { showExitConfirm = false },
                                title = {
                                    Text(activeStrings.getOrDefault("desktop_confirm_exit", "Exit Animetail Desktop?"))
                                },
                                text = {
                                    Text(
                                        activeStrings.getOrDefault(
                                            "desktop_confirm_exit_msg",
                                            "Do you want to close Animetail Desktop?",
                                        ),
                                    )
                                },
                                dismissButton = {
                                    TextButton(onClick = { showExitConfirm = false }) {
                                        Text(activeStrings.getOrDefault("action_cancel", "Cancel"))
                                    }
                                },
                                confirmButton = {
                                    Button(onClick = { performExit() }) {
                                        Text(activeStrings.getOrDefault("desktop_tray_exit", "Exit"))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    } catch (t: Throwable) {
        val logFile = CrashLogger.log(paths, "MainFatal", t)
        showStartupErrorDialog(logFile, t)
    }
}
