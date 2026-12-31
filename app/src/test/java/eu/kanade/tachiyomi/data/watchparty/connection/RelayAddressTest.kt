package eu.kanade.tachiyomi.data.watchparty.connection

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class RelayAddressTest {
    @ParameterizedTest
    @ValueSource(
        strings = [
            "https://party.example.dev",
            "party.example.dev",
            " Party.Example.dev/ ",
            "http://party.example.dev",
            "wss://party.example.dev/v1/room?id=1#top",
            "https:/party.example.dev/health",
            "party.example.dev/health/",
            "https://user:secret@party.example.dev",
            "Listo. Mi servidor es: \"https://party.example.dev/health\".",
        ],
    )
    fun `an address is found however it's written`(text: String) {
        assertEquals("https://party.example.dev", findRelayAddress(text))
    }

    @Test
    fun `its port is kept, and one of the same network can go without HTTPS while testing`() {
        assertEquals("https://party.example.dev:8443", findRelayAddress("party.example.dev:8443/health"))
        assertEquals("http://192.168.1.5:8080", findRelayAddress("ws://192.168.1.5:8080/health"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", "servidor", "mi servidor", "https://"])
    fun `what isn't an address is refused`(text: String) = assertNull(findRelayAddress(text))
}
