package eu.kanade.tachiyomi.data.download.anime

import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED

/**
 * When queued downloads may run. "Only on Wi-Fi" applies to every download; the auto-download
 * restrictions apply on top of it to episodes queued automatically.
 */
data class AnimeDownloadConditions(
    val onlyOnWifi: Boolean,
    val autoDownloadRestrictions: Set<String>,
) {
    data class DeviceState(
        val isOnline: Boolean,
        val isWifi: Boolean,
        val isUnmetered: Boolean,
        val isCharging: Boolean,
    )

    enum class Hold { NO_NETWORK, NO_WIFI, METERED_NETWORK, NOT_CHARGING }

    data class Requirements(val wifi: Boolean, val unmetered: Boolean, val charging: Boolean)

    data class Holds(val manual: Hold?, val automatic: Hold?) {
        fun of(automatic: Boolean): Hold? = if (automatic) this.automatic else manual

        companion object {
            val NONE = Holds(manual = null, automatic = null)
        }
    }

    fun requirements(automatic: Boolean) = Requirements(
        wifi = onlyOnWifi,
        unmetered = automatic && DEVICE_NETWORK_NOT_METERED in autoDownloadRestrictions,
        charging = automatic && DEVICE_CHARGING in autoDownloadRestrictions,
    )

    fun hold(automatic: Boolean, state: DeviceState): Hold? {
        val requirements = requirements(automatic)
        return when {
            !state.isOnline -> Hold.NO_NETWORK
            requirements.wifi && !state.isWifi -> Hold.NO_WIFI
            requirements.unmetered && !state.isUnmetered -> Hold.METERED_NETWORK
            requirements.charging && !state.isCharging -> Hold.NOT_CHARGING
            else -> null
        }
    }

    fun holds(state: DeviceState) = Holds(manual = hold(false, state), automatic = hold(true, state))

    fun resumeRequirements(pendingAutomatic: Collection<Boolean>): Requirements? {
        if (pendingAutomatic.isEmpty()) return null
        return requirements(automatic = pendingAutomatic.all { it })
    }
}
