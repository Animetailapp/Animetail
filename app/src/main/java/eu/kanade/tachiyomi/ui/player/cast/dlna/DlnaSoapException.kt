package eu.kanade.tachiyomi.ui.player.cast.dlna

import java.io.IOException

/**
 * A renderer refused a SOAP action. [errorCode] is the UPnP error of the fault, when it sent one.
 */
internal class DlnaSoapException(
    val action: String,
    val httpCode: Int,
    val errorCode: Int?,
) : IOException("$action failed with HTTP $httpCode, UPnP error $errorCode") {

    /** The renderer is still opening the video and can't be played yet. */
    val isTransportLocked get() = errorCode == TRANSPORT_LOCKED

    companion object {
        const val TRANSPORT_LOCKED = 705

        private val ERROR_CODE = Regex("<(?:\\w+:)?errorCode>\\s*(\\d+)\\s*</")

        /** The UPnP error code inside a SOAP fault body. */
        fun errorCodeOf(faultBody: String): Int? = ERROR_CODE.find(faultBody)?.groupValues?.get(1)?.toIntOrNull()
    }
}
