package com.animetail.desktop.core

import java.io.File

class AppPaths(val rootDir: File = defaultRootDir()) {

    val databaseFile: File = File(rootDir, "animetail.db")
    val settingsFile: File = File(rootDir, "settings.json")
    val animeExtensionsDir: File = File(rootDir, "extensions/anime")
    val mangaExtensionsDir: File = File(rootDir, "extensions/manga")
    val dexCacheDir: File = File(rootDir, "cache/dex")
    val extensionPrefsDir: File = File(rootDir, "prefs")
    val imageCacheDir: File = File(rootDir, "cache/images")
    val networkCacheDir: File = File(rootDir, "cache/network")
    val localAnimeDir: File = File(rootDir, "local/anime")
    val localMangaDir: File = File(rootDir, "local/manga")
    val logsDir: File = File(rootDir, "logs")

    fun ensureDirectories() {
        listOf(
            rootDir,
            animeExtensionsDir,
            mangaExtensionsDir,
            dexCacheDir,
            extensionPrefsDir,
            imageCacheDir,
            networkCacheDir,
            localAnimeDir,
            localMangaDir,
            logsDir,
        ).forEach { it.mkdirs() }
    }

    companion object {
        fun defaultRootDir(): File {
            val os = System.getProperty("os.name").lowercase()
            val home = System.getProperty("user.home")
            return when {
                os.contains("win") -> {
                    val localAppData = System.getenv("LOCALAPPDATA")
                    if (!localAppData.isNullOrBlank()) {
                        File(localAppData, "Animetail")
                    } else {
                        File(home, "AppData/Local/Animetail")
                    }
                }

                os.contains("mac") -> File(home, "Library/Application Support/Animetail")

                else -> {
                    val xdgDataHome = System.getenv("XDG_DATA_HOME")
                    if (!xdgDataHome.isNullOrBlank()) {
                        File(xdgDataHome, "animetail")
                    } else {
                        File(home, ".local/share/animetail")
                    }
                }
            }
        }
    }
}
