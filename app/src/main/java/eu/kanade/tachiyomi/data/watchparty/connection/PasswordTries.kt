package eu.kanade.tachiyomi.data.watchparty.connection

/**
 * Lets each place try a few passwords, and then one from time to time, so even a short one can't be found by trying
 * them all. Those of one place don't leave the others without theirs. It can be used from any thread.
 *
 * A place is an address, or the way in of those who come without one.
 *
 * @param nowMillis a clock that only goes forward.
 */
internal class PasswordTries(private val nowMillis: () -> Long) {
    private class Tries(var left: Double, var atMillis: Long)

    private val byPlace = mutableMapOf<Any, Tries>()

    /** Takes one of the tries of [place], before knowing whether it's right. False when there are none left. */
    @Synchronized
    fun take(place: Any): Boolean {
        val now = nowMillis()
        byPlace.values.forEach {
            it.left = minOf(TRIES_AT_ONCE.toDouble(), it.left + (now - it.atMillis).toDouble() / MILLIS_PER_TRY)
            it.atMillis = now
        }
        byPlace.values.removeAll { it.left >= TRIES_AT_ONCE }
        // Those who keep changing of place wait for the others to be forgotten.
        if (place !in byPlace && byPlace.size >= MAX_PLACES) return false
        val tries = byPlace.getOrPut(place) { Tries(TRIES_AT_ONCE.toDouble(), now) }
        if (tries.left < 1) return false
        tries.left--
        return true
    }

    /** The one of [place] was right, so it doesn't count. */
    @Synchronized
    fun giveBack(place: Any) {
        byPlace[place]?.let { it.left++ }
    }

    companion object {
        const val TRIES_AT_ONCE = 10
        const val MILLIS_PER_TRY = 15_000L
        const val MAX_PLACES = 500
    }
}
