package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.Av1Detection
import eu.kanade.tachiyomi.animesource.model.Video

/**
 * Pure JVM codec compatibility probe for cast receivers matching Android's `CastCodecProbe`.
 */
object CastCodecProbe {
    fun isLikelyUnsupported(video: Video, skipAv1: Boolean = true): Boolean =
        skipAv1 && Av1Detection.isLikelyAv1Video(video)

    fun filterCastable(videos: List<Video>, skipAv1: Boolean = true): List<Video> =
        if (!skipAv1) videos else videos.filterNot { isLikelyUnsupported(it, skipAv1 = true) }
}
