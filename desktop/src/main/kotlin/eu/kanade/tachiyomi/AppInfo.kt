package eu.kanade.tachiyomi

import java.time.Instant

object AppInfo {
    const val PACKAGE_NAME: String = "com.animetail.desktop"
    const val VERSION_NAME: String = "0.21.2.0"
    const val VERSION_CODE: Int = 146
    val BUILD_TIME: String = Instant.now().toString()

    fun getVersionName(includeBuildType: Boolean = false): String =
        if (includeBuildType) "$VERSION_NAME (desktop)" else VERSION_NAME
}
