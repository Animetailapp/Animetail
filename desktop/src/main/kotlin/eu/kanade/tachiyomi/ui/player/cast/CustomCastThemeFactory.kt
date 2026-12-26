package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM theme config factory matching Android's `CustomCastThemeFactory`.
 */
object CustomCastThemeFactory {
    data class CastDialogTheme(
        val accentHex: String = "#FF4F8FF7",
        val surfaceHex: String = "#FF12151C",
        val textHex: String = "#FFF4F7FC",
    )

    fun createDefault(): CastDialogTheme = CastDialogTheme()
}
