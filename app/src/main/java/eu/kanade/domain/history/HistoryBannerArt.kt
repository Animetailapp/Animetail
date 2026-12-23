package eu.kanade.domain.history

/** Artwork behind a title: its wide background when there is one, else the cover, which has to be blurred to fill. */
sealed interface HistoryBannerArt {
    val data: Any

    data class Backdrop(override val data: Any) : HistoryBannerArt

    data class BlurredCover(override val data: Any) : HistoryBannerArt
}

val HistoryEntry.bannerArt: HistoryBannerArt
    get() = backdropData?.let { HistoryBannerArt.Backdrop(it) } ?: HistoryBannerArt.BlurredCover(coverData)
