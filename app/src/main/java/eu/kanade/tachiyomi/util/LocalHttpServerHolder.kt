package eu.kanade.tachiyomi.util

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class LocalHttpServerHolder(
    private val preferenceStore: PreferenceStore,
) {
    fun port() = preferenceStore.getString("pref_cast_server_port", "8181")

    /** Stops the server after a few minutes without streaming; casting a download starts it again. */
    fun autoStop() = preferenceStore.getBoolean("pref_cast_server_auto_stop", true)
}
