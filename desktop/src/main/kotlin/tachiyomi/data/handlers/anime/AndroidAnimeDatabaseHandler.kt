package tachiyomi.data.handlers.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import tachiyomi.data.subscribeToList as dbSubscribeToList
import tachiyomi.data.subscribeToOne as dbSubscribeToOne
import tachiyomi.data.subscribeToOneOrNull as dbSubscribeToOneOrNull

class AndroidAnimeDatabaseHandler(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
) : AnimeDatabaseHandler {

    private val txSeq = AtomicLong(0L)

    override suspend fun <T> await(inTransaction: Boolean, block: suspend AndroidSqlDelightStore.() -> T): T =
        if (inTransaction) {
            withContext(Dispatchers.IO + AnimeTransactionContext(txSeq.incrementAndGet())) { sqlDelight.block() }
        } else {
            withContext(Dispatchers.IO) { sqlDelight.block() }
        }

    override suspend fun <T : Any> awaitList(
        inTransaction: Boolean,
        block: suspend AndroidSqlDelightStore.() -> List<T>,
    ): List<T> =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOne(inTransaction: Boolean, block: suspend AndroidSqlDelightStore.() -> T): T =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOneOrNull(
        inTransaction: Boolean,
        block: suspend AndroidSqlDelightStore.() -> T?,
    ): T? =
        await(inTransaction, block)

    override fun <T : Any> subscribeToList(block: AndroidSqlDelightStore.() -> List<T>): Flow<List<T>> =
        sqlDelight.dbSubscribeToList(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOne(block: AndroidSqlDelightStore.() -> T): Flow<T> =
        sqlDelight.dbSubscribeToOne(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOneOrNull(block: AndroidSqlDelightStore.() -> T?): Flow<T?> =
        sqlDelight.dbSubscribeToOneOrNull(block).flowOn(Dispatchers.IO)

    fun <RowType : Any> createPagingSource(
        provider: (limit: Long, offset: Long) -> List<RowType>,
    ): QueryPagingAnimeSource<RowType> = QueryPagingAnimeSource(provider)
}
