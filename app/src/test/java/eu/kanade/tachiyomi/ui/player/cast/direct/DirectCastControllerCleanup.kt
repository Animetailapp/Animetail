package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Ends the session and waits for it. A connection still open once [main] is gone reports its last
 * status to a missing dispatcher, and that error shows up in whichever test runs next.
 */
internal fun DirectCastController.closeWith(main: CoroutineDispatcher) = runBlocking {
    val open = session.value
    endSession()
    withTimeoutOrNull(5.seconds) { open?.awaitEnd() }
    withContext(main) {}
}
