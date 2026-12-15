package eu.kanade.tachiyomi.data.library

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category

/**
 * The entries a library update is checking right now, as the progress notification and banner may
 * name them: the ones in a secret category are left out, their titles would give them away.
 *
 * @param categoriesOf the categories an entry is in, followed while it's being checked so one made
 * secret meanwhile stops being named.
 * @param report called with the entries that may be named each time one starts, ends or changes.
 */
class UpdatingEntries<T : Any>(
    private val categoriesOf: (T) -> Flow<List<Category>>,
    private val report: (List<T>) -> Unit,
) {
    private val visible = mutableListOf<T>()

    /** Runs [check] on [entry], which is named meanwhile as long as none of its categories is secret. */
    suspend fun during(entry: T, check: suspend () -> Unit) = coroutineScope {
        val categoryChanges = launch {
            categoriesOf(entry)
                .map { categories -> categories.none(Category::secret) }
                .distinctUntilChanged()
                .collect { mayBeNamed -> setVisible(entry, mayBeNamed) }
        }
        check()
        categoryChanges.cancelAndJoin()
        setVisible(entry, false)
    }

    // Sources are checked in parallel: reporting inside the lock keeps an older list, which may still
    // name an entry that just became secret, from being reported last.
    @Synchronized
    private fun setVisible(entry: T, mayBeNamed: Boolean) {
        visible -= entry
        if (mayBeNamed) visible += entry
        report(visible.toList())
    }
}
