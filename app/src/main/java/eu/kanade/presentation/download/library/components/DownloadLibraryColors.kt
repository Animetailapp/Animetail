package eu.kanade.presentation.download.library.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Colors of the downloads library that are drawn over cover artwork or on dark panels. Artwork is always dark, so
 * these can't follow the light or dynamic theme: they stay the same on every theme, with anime and manga each having
 * their own tint.
 */
internal object DownloadLibraryColors {
    val foreground = Color(0xFFF8F7FC)

    fun ink(anime: Boolean): Color = if (anime) Color(0xFF09131E) else Color(0xFF1B1123)

    fun accent(anime: Boolean): Color = if (anime) Color(0xFFAFE3FC) else Color(0xFFE5CEF9)

    val animeAccent = Color(0xFFAFE3FC)

    /** Panel under the artwork: the Anime/Manga tabs and the text of a gallery card, which the artwork fades into. */
    fun panel(anime: Boolean): Color = lerp(ink(anime), accent(anime), 0.09f)

    /** Dark base behind images that haven't loaded, and behind thumbnails. */
    val imagePlaceholder = Color(0xFF101722)

    val titleSizeBadge = Color(0xE9131724)
    val playBadge = Color(0xBD0B1422)
    val durationBadge = Color(0xD90B1422)
    val progressTrack = Color(0x70000000)

    val artworkScrim = Color(0x400B1420)
    val artworkDurationBadge = Color(0xA6080D16)
    val artworkMenuBackground = Color(0x8C080D16)
    val artworkPlayBackground = Color(0x99080D16)

    val storageInk = Color(0xFF111522)
    val storageNeutral = Color(0xFF727D9D)
    val storageFree = Color(0xFF343E55)
    val storageMuted = Color(0xFFC4CDDF)

    fun storageAccent(anime: Boolean): Color = if (anime) Color(0xFF96DFFF) else Color(0xFFDCC1FA)

    fun storageGradientStart(anime: Boolean): Color = if (anime) Color(0xFF163448) else Color(0xFF352344)
}
