package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.BooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.FloatPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.LongPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringSetPreferenceValue

class PreferenceRestorer {
    fun decodePreferences(backupPreferences: List<BackupPreference>): Map<String, Any> {
        return buildMap {
            for (pref in backupPreferences) {
                when (val v = pref.value) {
                    is IntPreferenceValue -> put(pref.key, v.value)
                    is LongPreferenceValue -> put(pref.key, v.value)
                    is FloatPreferenceValue -> put(pref.key, v.value)
                    is StringPreferenceValue -> put(pref.key, v.value)
                    is BooleanPreferenceValue -> put(pref.key, v.value)
                    is StringSetPreferenceValue -> put(pref.key, v.value)
                }
            }
        }
    }

    fun restoreApp(
        backupPreferences: List<BackupPreference>,
        onApply: (key: String, value: Any) -> Unit,
    ) {
        decodePreferences(backupPreferences).forEach { (key, value) ->
            onApply(key, value)
        }
    }
}
