package tachiyomi.data.handlers.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import kotlinx.coroutines.flow.Flow

interface MangaDatabaseHandler {
    suspend fun <T> await(inTransaction: Boolean = false, block: suspend AndroidSqlDelightStore.() -> T): T
    suspend fun <T : Any> awaitList(
        inTransaction: Boolean = false,
        block: suspend AndroidSqlDelightStore.() -> List<T>,
    ): List<T>
    suspend fun <T : Any> awaitOne(inTransaction: Boolean = false, block: suspend AndroidSqlDelightStore.() -> T): T
    suspend fun <T : Any> awaitOneOrNull(
        inTransaction: Boolean = false,
        block: suspend AndroidSqlDelightStore.() -> T?,
    ): T?
    fun <T : Any> subscribeToList(block: AndroidSqlDelightStore.() -> List<T>): Flow<List<T>>
    fun <T : Any> subscribeToOne(block: AndroidSqlDelightStore.() -> T): Flow<T>
    fun <T : Any> subscribeToOneOrNull(block: AndroidSqlDelightStore.() -> T?): Flow<T?>
}
