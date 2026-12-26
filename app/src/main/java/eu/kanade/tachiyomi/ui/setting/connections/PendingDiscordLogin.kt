package eu.kanade.tachiyomi.ui.setting.connections

/** Tells a login the user left from one Discord already answered. The answer may come from any thread. */
internal class PendingDiscordLogin {

    private var hasOpened = false

    @Volatile
    private var isAnswered = false

    fun onAnswer() {
        isAnswered = true
    }

    /** Returns true when the user came back to the app without answering. */
    fun onScreenShown(): Boolean {
        val isAbandoned = hasOpened && !isAnswered
        hasOpened = true
        return isAbandoned
    }
}
