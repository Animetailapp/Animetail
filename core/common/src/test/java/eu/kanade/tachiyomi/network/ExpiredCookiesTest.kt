package eu.kanade.tachiyomi.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExpiredCookiesTest {
    @Test
    fun coversTheHostAndItsParentDomains() {
        assertEquals(
            listOf(
                "id=;Path=/;Max-Age=0;Secure",
                "id=;Path=/;Max-Age=0;Secure;Domain=www.example.com",
                "id=;Path=/;Max-Age=0;Secure;Domain=example.com",
            ),
            expiredCookies("https://www.example.com/".toHttpUrl(), "id", 0),
        )
    }

    @Test
    fun coversEveryPathThatReachesTheUrl() {
        val paths = expiredCookies("https://example.com/watch/show/1".toHttpUrl(), "id", 0)
            .map { it.substringAfter("Path=").substringBefore(";") }
            .distinct()

        assertEquals(listOf("/", "/watch", "/watch/", "/watch/show", "/watch/show/", "/watch/show/1"), paths)
    }

    @Test
    fun leavesTheDomainOutForAHostWithoutOne() {
        assertEquals(
            listOf("id=;Path=/;Max-Age=-1"),
            expiredCookies("http://localhost:8096/".toHttpUrl(), "id", -1),
        )
    }
}
