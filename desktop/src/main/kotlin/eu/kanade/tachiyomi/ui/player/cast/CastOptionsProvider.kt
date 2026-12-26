package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM cast options configuration matching Android's `CastOptionsProvider`.
 */
object CastOptionsProvider {
    const val DEFAULT_MEDIA_RECEIVER_APP_ID = "CC1AD845"
    const val DEFAULT_PORT = 8009

    data class Options(
        val receiverAppId: String = DEFAULT_MEDIA_RECEIVER_APP_ID,
        val autoJoinEnabled: Boolean = true,
        val stopReceiverOnDisconnect: Boolean = false,
        val resumeSavedSession: Boolean = true,
    )

    fun defaultOptions(): Options = Options()
}
