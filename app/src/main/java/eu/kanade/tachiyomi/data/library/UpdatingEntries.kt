package eu.kanade.tachiyomi.data.library

import tachiyomi.domain.category.model.Category
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The entries a library update is checking right now, as the progress notification and banner may
 * name them: the ones in a secret category are left out, their titles would give them away.
 *
 * @param categoriesOf the categories an entry is in, looked up as its check starts so one made
 * secret during the update counts too.
 */
class UpdatingEntries<T : Any>(private val categoriesOf: suspend (T) -> List<Category>) {
    private val entries = CopyOnWriteArrayList<T>()

    val visible: List<T> get() = entries.toList()

    suspend fun start(entry: T) {
        if (categoriesOf(entry).none(Category::secret)) entries += entry
    }

    fun finish(entry: T) {
        entries -= entry
    }
}
