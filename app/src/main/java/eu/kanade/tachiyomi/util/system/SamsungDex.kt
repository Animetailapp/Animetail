package eu.kanade.tachiyomi.util.system

import android.content.Context
import android.content.res.Configuration

// Samsung adds these fields to Configuration without publishing them in an SDK.
private val desktopModeField = runCatching { Configuration::class.java.getField("semDesktopModeEnabled") }.getOrNull()
private val desktopModeEnabled = runCatching {
    Configuration::class.java.getField("SEM_DESKTOP_MODE_ENABLED").getInt(null)
}.getOrNull()

/** Whether this device can run Samsung DeX. */
val supportsSamsungDex: Boolean = desktopModeField != null && desktopModeEnabled != null

/** Whether this context is currently shown in Samsung DeX. */
fun Context.isInSamsungDex(): Boolean =
    supportsSamsungDex &&
        runCatching { desktopModeField?.getInt(resources.configuration) }.getOrNull() == desktopModeEnabled
