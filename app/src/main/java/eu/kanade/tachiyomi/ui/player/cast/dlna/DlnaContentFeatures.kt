package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * What a renderer must be told, in the DIDL and in the HTTP answers of the server, before it
 * allows seeking: without it some TVs only offer Pause and Stop.
 */
internal object DlnaContentFeatures {
    private const val FLAGS = "DLNA.ORG_CI=0;DLNA.ORG_FLAGS=01700000000000000000000000000000"

    // A file is seeked by bytes (OP=01); a playlist only by time (OP=10), and byte seeking on one
    // makes some TVs hang until they show an error.
    private const val PROTOCOL_INFO_FIELD = "DLNA.ORG_OP=01;$FLAGS"
    private const val HLS_PROTOCOL_INFO_FIELD = "DLNA.ORG_OP=10;$FLAGS"

    private val HLS_MIME_TYPES = setOf("application/vnd.apple.mpegurl", "application/x-mpegurl")

    /** The protocolInfo of a resource, with the seek mode its kind allows. */
    fun protocolInfo(mimeType: String): String {
        val field = if (mimeType.lowercase() in HLS_MIME_TYPES) HLS_PROTOCOL_INFO_FIELD else PROTOCOL_INFO_FIELD
        return "http-get:*:$mimeType:$field"
    }

    /** Headers the video server adds to its HEAD and GET answers. */
    val RESPONSE_HEADERS = mapOf(
        "contentFeatures.dlna.org" to PROTOCOL_INFO_FIELD,
        "transferMode.dlna.org" to "Streaming",
    )
}
