package tachiyomi.data.handlers.manga

import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import tachiyomi.data.subscribeToList as dbSubscribeToList
import tachiyomi.data.subscribeToOne as dbSubscribeToOne
import tachiyomi.data.subscribeToOneOrNull as dbSubscribeToOneOrNull
import java.util.concurrent.atomic.AtomicLong

class AndroidMangaDatabaseHandler(
    private val db: DesktopDatabase,
) : MangaDatabaseHandler {

    private val txSeq = AtomicLong(0L)

    override suspend fun <T> await(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T =
        if (inTransaction) {
            withContext(Dispatchers.IO + MangaTransactionContext(txSeq.incrementAndGet())) { db.block() }
        } else {
            withContext(Dispatchers.IO) { db.block() }
        }

    override suspend fun <T : Any> awaitList(inTransaction: Boolean, block: suspend DesktopDatabase.() -> List<T>): List<T> =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOne(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOneOrNull(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T?): T? =
        await(inTransaction, block)

    override fun <T : Any> subscribeToList(block: DesktopDatabase.() -> List<T>): Flow<List<T>> =
        db.dbSubscribeToList(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOne(block: DesktopDatabase.() -> T): Flow<T> =
        db.dbSubscribeToOne(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOneOrNull(block: DesktopDatabase.() -> T?): Flow<T?> =
        db.dbSubscribeToOneOrNull(block).flowOn(Dispatchers.IO)

    fun <RowType : Any> createPagingSource(
        provider: (limit: Long, offset: Long) -> List<RowType>,
    ): QueryPagingMangaSource<RowType> = QueryPagingMangaSource(provider)
}
