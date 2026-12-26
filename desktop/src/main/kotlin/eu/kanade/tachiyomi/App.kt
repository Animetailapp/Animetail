package eu.kanade.tachiyomi

import com.animetail.desktop.core.AppPaths

/**
 * Desktop application metadata holder corresponding to Android `App.kt`.
 */
object DesktopApp {
    val paths: AppPaths by lazy { AppPaths() }
    val startedAtMillis: Long = System.currentTimeMillis()
}
