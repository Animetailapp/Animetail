package eu.kanade.tachiyomi.util.system

import java.awt.SystemTray
import java.awt.TrayIcon

object DesktopNotificationHelper {
    fun notify(
        title: String,
        message: String,
        type: TrayIcon.MessageType = TrayIcon.MessageType.INFO,
    ): Boolean = runCatching {
        if (!SystemTray.isSupported()) return@runCatching false
        val trayIcon = SystemTray.getSystemTray().trayIcons.firstOrNull() ?: return@runCatching false
        trayIcon.displayMessage(title, message, type)
        true
    }.getOrDefault(false)
}
