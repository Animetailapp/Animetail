package tachiyomi.data.handlers.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import tachiyomi.data.subscribeToList as dbSubscribeToList
import tachiyomi.data.subscribeToOne as dbSubscribeToOne
import tachiyomi.data.subscribeToOneOrNull as dbSubscribeToOneOrNull
import java.util.concurrent.atomic.AtomicLong

class AndroidAnimeDatabaseHandler(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : AnimeDatabaseHandler {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private val txSeq = AtomicLong(0L)

    private fun requireLegacyDb(): DesktopDatabase =
        legacyDb ?: error("Legacy DesktopDatabase lambda called on pure SQLDelight handler; use awaitSqlDelight.")

    suspend fun <T> awaitSqlDelight(inTransaction: Boolean = false, block: suspend AndroidSqlDelightStore.() -> T): T =
        if (inTransaction) {
            withContext(Dispatchers.IO + AnimeTransactionContext(txSeq.incrementAndGet())) { sqlDelight.block() }
        } else {
            withContext(Dispatchers.IO) { sqlDelight.block() }
        }

    fun <T : Any> subscribeToSqlDelightList(block: AndroidSqlDelightStore.() -> List<T>): Flow<List<T>> =
        sqlDelight.changes.map { sqlDelight.block() }.flowOn(Dispatchers.IO)

    override suspend fun <T> await(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T {
        val db = requireLegacyDb()
        return if (inTransaction) {
            withContext(Dispatchers.IO + AnimeTransactionContext(txSeq.incrementAndGet())) { db.block() }
        } else {
            withContext(Dispatchers.IO) { db.block() }
        }
    }

    override suspend fun <T : Any> awaitList(inTransaction: Boolean, block: suspend DesktopDatabase.() -> List<T>): List<T> =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOne(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T): T =
        await(inTransaction, block)

    override suspend fun <T : Any> awaitOneOrNull(inTransaction: Boolean, block: suspend DesktopDatabase.() -> T?): T? =
        await(inTransaction, block)

    override fun <T : Any> subscribeToList(block: DesktopDatabase.() -> List<T>): Flow<List<T>> =
        requireLegacyDb().dbSubscribeToList(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOne(block: DesktopDatabase.() -> T): Flow<T> =
        requireLegacyDb().dbSubscribeToOne(block).flowOn(Dispatchers.IO)

    override fun <T : Any> subscribeToOneOrNull(block: DesktopDatabase.() -> T?): Flow<T?> =
        requireLegacyDb().dbSubscribeToOneOrNull(block).flowOn(Dispatchers.IO)

    fun <RowType : Any> createPagingSource(
        provider: (limit: Long, offset: Long) -> List<RowType>,
    ): QueryPagingAnimeSource<RowType> = QueryPagingAnimeSource(provider)
}
