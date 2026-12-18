package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * What a renderer must be told, in the DIDL and in the HTTP answers of the server, before it
 * allows seeking: without it some TVs only offer Pause and Stop.
 */
internal object DlnaContentFeatures {
    private const val FLAGS = "DLNA.ORG_CI=0;DLNA.ORG_FLAGS=01700000000000000000000000000000"

    // A file is seeked by bytes (OP=01); a playlist only by time (OP=10), and byte seeking on one
    // makes some TVs hang until they show an error.
    private const val FILE_SEEK_MODE = "01"
    private const val PLAYLIST_SEEK_MODE = "10"

    private val HLS_MIME_TYPES = setOf("application/vnd.apple.mpegurl", "application/x-mpegurl")

    private fun seekField(mimeType: String): String {
        val mode = if (mimeType.lowercase() in HLS_MIME_TYPES) PLAYLIST_SEEK_MODE else FILE_SEEK_MODE
        return "DLNA.ORG_OP=$mode;$FLAGS"
    }

    /** The protocolInfo of a resource, with the seek mode its kind allows. */
    fun protocolInfo(mimeType: String): String = "http-get:*:$mimeType:${seekField(mimeType)}"

    /** Headers the video server adds to its HEAD and GET answers for a resource of [mimeType]. */
    fun responseHeaders(mimeType: String): Map<String, String> = mapOf(
        "contentFeatures.dlna.org" to seekField(mimeType),
        "transferMode.dlna.org" to "Streaming",
    )
}
