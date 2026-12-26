package eu.kanade.tachiyomi.util.system

import java.awt.Desktop
import java.io.File

object DesktopIntentHelper {
    fun openFile(file: File): Boolean = runCatching {
        if (!file.exists() || !Desktop.isDesktopSupported()) return@runCatching false
        Desktop.getDesktop().open(file)
        true
    }.getOrDefault(false)

    fun revealFolder(folder: File): Boolean = runCatching {
        val dir = if (folder.isDirectory) folder else folder.parentFile ?: return@runCatching false
        if (!dir.exists() || !Desktop.isDesktopSupported()) return@runCatching false
        Desktop.getDesktop().open(dir)
        true
    }.getOrDefault(false)
}
