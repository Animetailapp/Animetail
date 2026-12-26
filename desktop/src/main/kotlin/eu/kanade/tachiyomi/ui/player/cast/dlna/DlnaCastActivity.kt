package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM desktop DLNA session host matching Android's `DlnaCastActivity`.
 */
class DlnaCastActivity(
    val playback: DlnaPlayback = DlnaPlayback(),
) {
    fun close() {
        playback.reset()
    }
}
