package tachiyomi.data

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Reactive query helpers over [DesktopDatabase.changes].
 */
fun <T> DesktopDatabase.subscribeToList(block: DesktopDatabase.() -> List<T>): Flow<List<T>> =
    changes.map { block() }

fun <T : Any> DesktopDatabase.subscribeToOne(block: DesktopDatabase.() -> T): Flow<T> =
    changes.map { block() }

fun <T : Any> DesktopDatabase.subscribeToOneOrNull(block: DesktopDatabase.() -> T?): Flow<T?> =
    changes.map { block() }
