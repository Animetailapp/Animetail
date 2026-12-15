package eu.kanade.tachiyomi.data.library

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * The entries whose last library update failed, kept across restarts. The error notification only
 * lists them until it's dismissed; this keeps each entry's last error until a later update checks
 * that entry again.
 */
@Inject
@SingleIn(AppScope::class)
class LibraryUpdateErrorLog(
    context: Context,
    private val json: Json,
) {
    private val preferences = context.getSharedPreferences("library_update_errors", Context.MODE_PRIVATE)

    private val _errors = MutableStateFlow(load())
    val errors: StateFlow<List<LibraryUpdateError>> = _errors.asStateFlow()

    /**
     * Records the outcome of an update of [type] entries.
     *
     * @param checkedIds every entry the update checked, failed or not: their old errors are dropped.
     * @param failures the entries that failed this time.
     */
    fun record(type: LibraryUpdateError.EntryType, checkedIds: Set<Long>, failures: List<LibraryUpdateError>) {
        synchronized(this) {
            _errors.value = mergeUpdateErrors(_errors.value, type, checkedIds, failures)
            save(_errors.value)
        }
    }

    fun clear() {
        synchronized(this) {
            _errors.value = emptyList()
            save(emptyList())
        }
    }

    private fun load(): List<LibraryUpdateError> {
        val stored = preferences.getString(KEY, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<LibraryUpdateError>>(stored)
        } catch (e: IllegalArgumentException) {
            logcat(LogPriority.WARN, e) { "Dropping an unreadable library update error log" }
            emptyList()
        }
    }

    private fun save(errors: List<LibraryUpdateError>) {
        preferences.edit { putString(KEY, json.encodeToString(errors)) }
    }

    private companion object {
        const val KEY = "errors"
    }
}

/**
 * Replaces the errors of the [type] entries in [checkedIds] with [failures], keeping every other
 * entry's last error. The result is sorted by title so the list doesn't jump between updates.
 */
internal fun mergeUpdateErrors(
    previous: List<LibraryUpdateError>,
    type: LibraryUpdateError.EntryType,
    checkedIds: Set<Long>,
    failures: List<LibraryUpdateError>,
): List<LibraryUpdateError> {
    val kept = previous.filterNot { it.type == type && it.entryId in checkedIds }
    return (kept + failures).sortedBy { it.title.lowercase() }
}

/**
 * The last failed library update of one entry.
 *
 * @property parentId the anime a season belongs to.
 */
@Serializable
data class LibraryUpdateError(
    val entryId: Long,
    val type: EntryType,
    val title: String,
    val sourceId: Long,
    val sourceName: String,
    val thumbnailUrl: String?,
    val coverLastModified: Long,
    val message: String,
    val time: Long,
    val parentId: Long? = null,
) {
    enum class EntryType { ANIME, MANGA }
}
