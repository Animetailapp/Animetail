package eu.kanade.tachiyomi.data.coil

import coil3.key.Keyer
import coil3.request.Options
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType

class AnimeCoverKeyer : Keyer<MediaEntry> {
    override fun key(data: MediaEntry, options: Options): String? {
        if (data.mediaType != MediaType.ANIME) return null
        val cover = data.effectiveCoverUrl?.takeIf { it.isNotBlank() } ?: return null
        return "anime:${data.id}:$cover:${data.lastModifiedAt}"
    }
}
