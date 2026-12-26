package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.BooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.FloatPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.LongPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringSetPreferenceValue

class PreferenceBackupCreator {
    fun createApp(
        preferences: Map<String, Any?>,
        includePrivateSettings: Boolean = false,
        privateKeys: Set<String> = emptySet(),
    ): List<BackupPreference> {
        return preferences.entries
            .filter { (key, _) -> includePrivateSettings || key !in privateKeys }
            .mapNotNull { (key, value) ->
                val encoded = when (value) {
                    is Int -> IntPreferenceValue(value)
                    is Long -> LongPreferenceValue(value)
                    is Float -> FloatPreferenceValue(value)
                    is String -> StringPreferenceValue(value)
                    is Boolean -> BooleanPreferenceValue(value)
                    is Set<*> -> StringSetPreferenceValue(value.filterIsInstance<String>().toSet())
                    else -> null
                } ?: return@mapNotNull null
                BackupPreference(key = key, value = encoded)
            }
            .sortedBy { it.key }
    }
}
