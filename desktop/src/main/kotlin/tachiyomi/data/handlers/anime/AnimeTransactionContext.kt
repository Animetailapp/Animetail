package tachiyomi.data.handlers.anime

import kotlin.coroutines.CoroutineContext

class AnimeTransactionContext(
    val transactionId: Long,
) : CoroutineContext.Element {
    override val key: CoroutineContext.Key<AnimeTransactionContext> = Key

    companion object Key : CoroutineContext.Key<AnimeTransactionContext>
}
