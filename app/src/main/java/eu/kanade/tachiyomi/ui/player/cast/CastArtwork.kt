package eu.kanade.tachiyomi.ui.player.cast

import java.io.File

/** The cover a cast device shows for an episode. */
sealed interface CastArtwork {

    /** What this phone's own UI loads to show the cover. */
    val localModel: String

    /** An image on the web, which the device downloads itself. */
    data class Web(val url: String) : CastArtwork {
        override val localModel get() = url
    }

    /**
     * A file or content URI only this phone can read, served to the device over the LAN.
     *
     * @property version changes whenever the image does, so the device doesn't show a cached copy
     * of the previous one.
     */
    data class OnDevice(val uri: String, val version: Long = 0) : CastArtwork {
        override val localModel get() = uri
    }

    companion object {
        /**
         * The cover to show: the one the user set for the anime when there is one, the source's
         * otherwise. Null when the anime has no cover at all.
         *
         * @param coverVersion when the source's cover last changed, for covers stored on the phone.
         */
        fun of(thumbnailUrl: String?, coverVersion: Long, customCover: OnDevice?): CastArtwork? {
            if (customCover != null) return customCover
            val url = thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return when {
                url.startsWith(
                    "http://",
                    ignoreCase = true,
                ) || url.startsWith("https://", ignoreCase = true) -> Web(url)

                // Local sources store plain paths as well as file and content URIs.
                url.startsWith("/") -> OnDevice(File(url).toURI().toString(), coverVersion)

                else -> OnDevice(url, coverVersion)
            }
        }
    }
}
