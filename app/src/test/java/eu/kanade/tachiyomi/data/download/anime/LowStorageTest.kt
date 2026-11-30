package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

class LowStorageTest {

    data class Case(val description: String, val availableSpace: Long, val expectedTooLow: Boolean) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("cases")
    fun `downloads pause only when the free space is known and below the minimum`(case: Case) {
        assertEquals(case.expectedTooLow, isTooLowToDownload(case.availableSpace))
    }

    companion object {
        @JvmStatic
        fun cases() = listOf(
            Case("Unknown free space (-1) never pauses the downloads", -1, expectedTooLow = false),
            Case("A full disk pauses them", 0, expectedTooLow = true),
            Case("Just under the minimum pauses them", MIN_DISK_SPACE - 1, expectedTooLow = true),
            Case("Exactly the minimum is enough", MIN_DISK_SPACE, expectedTooLow = false),
            Case("Plenty of space", 10 * MIN_DISK_SPACE, expectedTooLow = false),
        )
    }
}
