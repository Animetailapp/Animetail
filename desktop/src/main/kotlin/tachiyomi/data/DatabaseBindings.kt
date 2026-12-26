package tachiyomi.data

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Pure-JVM desktop database bindings factory wrapping [DesktopDatabase].
 */
class DatabaseBindings(val database: DesktopDatabase) {
    fun <T> observe(block: DesktopDatabase.() -> T): Flow<T> = database.changes.map { database.block() }
}
