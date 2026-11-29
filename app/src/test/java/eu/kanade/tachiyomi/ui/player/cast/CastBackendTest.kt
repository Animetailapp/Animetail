package eu.kanade.tachiyomi.ui.player.cast

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

class CastBackendTest {

    data class Case(
        val description: String,
        val preference: CastBackend,
        val playServices: Boolean,
        val expected: CastBackend,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("cases")
    fun `the setting resolves to the backend that runs`(case: Case) {
        assertEquals(case.expected, CastBackend.resolve(case.preference, case.playServices), case.description)
    }

    companion object {
        @JvmStatic
        fun cases() = listOf(
            Case(
                "automatic keeps Google Cast where Play services works, as before",
                CastBackend.AUTO,
                playServices = true,
                expected = CastBackend.GOOGLE_CAST,
            ),
            Case(
                "automatic uses the direct client without Play services, where Google Cast finds nothing",
                CastBackend.AUTO,
                playServices = false,
                expected = CastBackend.DIRECT,
            ),
            Case(
                "an explicit Google Cast choice is kept",
                CastBackend.GOOGLE_CAST,
                playServices = false,
                expected = CastBackend.GOOGLE_CAST,
            ),
            Case(
                "an explicit direct choice is kept, for devices where Google Cast connects but never plays",
                CastBackend.DIRECT,
                playServices = true,
                expected = CastBackend.DIRECT,
            ),
        )
    }
}
