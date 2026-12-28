package tachiyomi.data

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.mi.data.AnimeDatabase

/**
 * Pure-JVM desktop database bindings factory exposing Android SQLDelight databases alongside
 * [DesktopDatabase] and optional [DesktopExtrasStore] sidecar.
 */
class DatabaseBindings(
    val database: DesktopDatabase,
    val extrasStore: DesktopExtrasStore? = null,
) {
    val animeDatabase: AnimeDatabase get() = database.animeDatabase
    val mangaDatabase: Database get() = database.mangaDatabase

    fun <T> observe(block: DesktopDatabase.() -> T): Flow<T> = database.changes.map { database.block() }
}
