package eu.kanade.test

/**
 * Minimal tracker double kept for parity with Android `eu.kanade.test.DummyTracker.kt`.
 */
class DummyTracker(
    val id: Long = 0L,
    val name: String = "Dummy",
) {
    var loggedIn: Boolean = false
        private set

    fun login() {
        loggedIn = true
    }

    fun logout() {
        loggedIn = false
    }
}
