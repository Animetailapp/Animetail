package eu.kanade.domain.base

import android.content.Context
import eu.kanade.domain.base.BasePreferences.ExtensionInstaller
import kotlinx.coroutines.CoroutineScope
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

/**
 * Pure-JVM desktop adaptation of `ExtensionInstallerPreference` (desktop loads APKs privately).
 */
class ExtensionInstallerPreference(
    @Suppress("UNUSED_PARAMETER") private val context: Context,
    preferenceStore: PreferenceStore,
) : Preference<ExtensionInstaller> {

    private val basePref = preferenceStore.getEnum(key(), defaultValue())

    override fun key() = "extension_installer"

    val entries: List<ExtensionInstaller> get() = ExtensionInstaller.entries

    override fun defaultValue(): ExtensionInstaller = ExtensionInstaller.PRIVATE

    override fun get(): ExtensionInstaller = basePref.get()

    override fun set(value: ExtensionInstaller) {
        basePref.set(value)
    }

    override fun isSet(): Boolean = basePref.isSet()

    override fun delete() = basePref.delete()

    override fun changes() = basePref.changes()

    override fun stateIn(scope: CoroutineScope) = basePref.stateIn(scope)
}
