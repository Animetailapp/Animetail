package tachiyomi.data.handlers.anime

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AndroidAnimeDatabaseHandler(
    private val db: DesktopDatabase,
) : AnimeDatabaseHandler {
    override suspend fun <T> await(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T =
        withContext(Dispatchers.IO) { db.block() }

    override suspend fun <T : Any> awaitList(inTransaction: Boolean, block: suspend DesktopDatabase.() -> List<T>): List<T> =
        withContext(Dispatchers.IO) { db.block() }

    override suspend fun <T : Any> awaitOne(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T =
        withContext(Dispatchers.IO) { db.block() }

    override suspend fun <T : Any> awaitOneOrNull(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T?): T? =
        withContext(Dispatchers.IO) { db.block() }

    override fun <T : Any> subscribeToList(block: DesktopDatabase.() -> List<T>): Flow<List<T>> =
        db.changes.map { db.block() }.flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOne(block: DesktopDatabase.() -> T): Flow<T> =
        db.changes.map { db.block() }.flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOneOrNull(block: DesktopDatabase.() -> T?): Flow<T?> =
        db.changes.map { db.block() }.flowOn(Dispatchers.IO)
}
