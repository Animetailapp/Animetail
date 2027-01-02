package eu.kanade.tachiyomi.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference

class DefaultUserAgentTest {

    @Test
    fun `takes the major version of the installed WebView`() {
        assertEquals(userAgent(124), chromeUserAgent("124.0.6367.219"))
        assertEquals(userAgent(159), chromeUserAgent("159.0.8154.107"))
    }

    @Test
    fun `falls back when the version isn't Chromium's or is missing`() {
        assertEquals(userAgent(133), chromeUserAgent("14.0.0.331"))
        assertEquals(userAgent(133), chromeUserAgent("unknown"))
        assertEquals(userAgent(133), chromeUserAgent(null))
    }

    @Test
    fun `a user agent set by the user is kept`() {
        val saved = InMemoryPreference("default_user_agent", "Custom", "")
        val preferences = NetworkPreferences(InMemoryPreferenceStore(sequenceOf(saved)))

        assertEquals("Custom", preferences.defaultUserAgent.get())
    }

    private fun userAgent(version: Int) =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/$version.0.0.0 Mobile Safari/537.36"
}
