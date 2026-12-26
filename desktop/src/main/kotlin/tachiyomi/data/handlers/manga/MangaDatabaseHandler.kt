package tachiyomi.data.handlers.manga

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.Flow

interface MangaDatabaseHandler {
    suspend fun <T> await(inTransaction: Boolean = false, block: suspend DesktopDatabase.() -> T): T
    suspend fun <T : Any> awaitList(inTransaction: Boolean = false, block: suspend DesktopDatabase.() -> List<T>): List<T>
    suspend fun <T : Any> awaitOne(inTransaction: Boolean = false, block: suspend DesktopDatabase.() -> T): T
    suspend fun <T : Any> awaitOneOrNull(inTransaction: Boolean = false, block: suspend DesktopDatabase.() -> T?): T?
    fun <T : Any> subscribeToList(block: DesktopDatabase.() -> List<T>): Flow<List<T>>
    fun <T : Any> subscribeToOne(block: DesktopDatabase.() -> T): Flow<T>
    fun <T : Any> subscribeToOneOrNull(block: DesktopDatabase.() -> T?): Flow<T?>
}
