package eu.kanade.tachiyomi.ui.player.cast.dlna

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DlnaSoapExceptionTest {

    @Test
    fun `reads the UPnP error code of a fault`() {
        val fault = """
            <s:Envelope><s:Body><s:Fault><detail>
            <UPnPError xmlns="urn:schemas-upnp-org:control-1-0"><errorCode>705</errorCode>
            <errorDescription>Transport is locked</errorDescription></UPnPError>
            </detail></s:Fault></s:Body></s:Envelope>
        """.trimIndent()
        assertEquals(705, DlnaSoapException.errorCodeOf(fault))
    }

    @Test
    fun `no error code when the body is not a fault`() {
        assertNull(DlnaSoapException.errorCodeOf("<html>Internal error</html>"))
    }
}
