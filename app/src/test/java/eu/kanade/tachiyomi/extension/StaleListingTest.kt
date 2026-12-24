package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test

class StaleListingTest {

    private val downloaded = mutableListOf<String>()

    @Test
    fun `an apk that is still there is downloaded without looking for another`() = runTest {
        val listing = downloadCurrentListing("v1", { fail("not needed") }) { downloaded += it }

        assertEquals("v1", listing)
        assertEquals(listOf("v1"), downloaded)
    }

    @Test
    fun `an apk gone from the store is replaced by the current one`() = runTest {
        val listing = downloadCurrentListing("v1", { "v2" }) {
            downloaded += it
            if (it == "v1") throw HttpException(404)
        }

        assertEquals("v2", listing)
        assertEquals(listOf("v1", "v2"), downloaded)
    }

    @Test
    fun `the error is kept when there is nothing newer`() = runTest {
        assertEquals(404, failureCode(404) { null })
    }

    @Test
    fun `other errors don't refresh the list`() = runTest {
        assertEquals(503, failureCode(503) { fail("not needed") })
    }

    @Test
    fun `a replacement that is gone too isn't retried again`() = runTest {
        assertEquals(404, failureCode(404) { "v2" })
        assertEquals(listOf("v1", "v2"), downloaded)
    }

    private suspend fun failureCode(code: Int, findReplacement: suspend (String) -> String?): Int? = try {
        downloadCurrentListing("v1", findReplacement) {
            downloaded += it
            throw HttpException(code)
        }
        null
    } catch (e: HttpException) {
        e.code
    }
}
