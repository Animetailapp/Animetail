package eu.kanade.tachiyomi.util.system

import android.content.Context
import com.animetail.desktop.i18n.LocaleManager
import dev.icerock.moko.resources.StringResource
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * Desktop toast notification dispatcher matching Android `Context.toast` extensions.
 */
object DesktopToastHost {
    const val LENGTH_SHORT: Int = 0
    const val LENGTH_LONG: Int = 1

    @Volatile
    var handler: ((message: String, duration: Int) -> Unit)? = null

    fun show(message: String, duration: Int = LENGTH_SHORT) {
        val current = handler
        if (current != null) {
            current(message, duration)
        } else {
            logcat(LogPriority.INFO) { "[Toast] $message" }
        }
    }
}

fun Context.toast(
    resource: StringResource,
    duration: Int = DesktopToastHost.LENGTH_SHORT,
) {
    toast(LocaleManager.currentStrings.value.get(resource.key), duration)
}

fun Context.toast(
    text: String?,
    duration: Int = DesktopToastHost.LENGTH_SHORT,
) {
    DesktopToastHost.show(text.orEmpty(), duration)
}
