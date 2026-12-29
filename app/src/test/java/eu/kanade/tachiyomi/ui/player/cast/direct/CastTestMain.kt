package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.test.setMain
import kotlin.coroutines.EmptyCoroutineContext

/**
 * The main thread all direct cast tests share. A connection may report its end once its test is over,
 * and that fails, in whichever test runs then, if the main dispatcher is missing or being replaced.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal object CastTestMain {
    private val dispatcher = newSingleThreadContext("main")

    /** Sets it unless it already is: other tests remove the main dispatcher when they end. */
    fun install() {
        val missing = runCatching { Dispatchers.Main.isDispatchNeeded(EmptyCoroutineContext) }.isFailure
        if (missing) Dispatchers.setMain(dispatcher)
    }
}
