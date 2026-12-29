package tachiyomi.data

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.mi.data.AnimeDatabase

/**
 * Pure-JVM desktop database bindings exposing Android SQLDelight databases alongside
 * [DesktopExtrasStore] sidecar.
 */
class DatabaseBindings(
    val sqlDelight: AndroidSqlDelightStore,
    val extrasStore: DesktopExtrasStore,
) {
    val animeDatabase: AnimeDatabase get() = sqlDelight.animeDatabase
    val mangaDatabase: Database get() = sqlDelight.mangaDatabase

    fun <T> observe(block: AndroidSqlDelightStore.() -> T): Flow<T> =
        sqlDelight.changes.map { sqlDelight.block() }
}
