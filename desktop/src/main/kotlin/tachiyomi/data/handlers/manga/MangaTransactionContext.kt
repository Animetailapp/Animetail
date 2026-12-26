package tachiyomi.data.handlers.manga

import kotlin.coroutines.CoroutineContext

class MangaTransactionContext(
    val transactionId: Long,
) : CoroutineContext.Element {
    override val key: CoroutineContext.Key<MangaTransactionContext> = Key

    companion object Key : CoroutineContext.Key<MangaTransactionContext>
}
