package eu.kanade.tachiyomi.extension.anime.util

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ApkExtensionLoader
import com.animetail.desktop.extensions.LoadedApkExtension
import java.io.File

class AnimeExtensionLoader(dexCacheDir: File) {

    private val delegate = ApkExtensionLoader(dexCacheDir)

    fun loadExtension(apkFile: File): LoadedApkExtension =
        delegate.loadApk(apkFile = apkFile, preferredType = MediaType.ANIME)
}
