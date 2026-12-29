package tachiyomi.data

import com.animetail.desktop.data.AndroidSqlDelightStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Reactive query helpers over [AndroidSqlDelightStore.changes].
 */
fun <T> AndroidSqlDelightStore.subscribeToList(block: AndroidSqlDelightStore.() -> List<T>): Flow<List<T>> =
    changes.map { block() }

fun <T : Any> AndroidSqlDelightStore.subscribeToOne(block: AndroidSqlDelightStore.() -> T): Flow<T> =
    changes.map { block() }

fun <T : Any> AndroidSqlDelightStore.subscribeToOneOrNull(block: AndroidSqlDelightStore.() -> T?): Flow<T?> =
    changes.map { block() }
