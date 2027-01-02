package eu.kanade.tachiyomi.data.watchparty.open

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

class RoomSearchTest {
    @Test
    fun `the rooms stay in sight while they are looked for again`() = runTest {
        val searches = MutableStateFlow(0)
        val answers = listOf(listOf("a", "b"), listOf("b", "c"))
        val shown = mutableListOf<RoomSearch<String>>()
        val job = launch {
            searches.searchingAgain({ it }) {
                flow {
                    emit(RoomSearch(emptyList()))
                    emit(RoomSearch(answers[searches.value], isSearching = false))
                }
            }.toList(shown)
        }
        advanceUntilIdle()
        searches.value = 1
        advanceUntilIdle()
        job.cancel()
        assertEquals(
            listOf(
                RoomSearch(emptyList()),
                RoomSearch(listOf("a", "b"), isSearching = false),
                RoomSearch(listOf("a", "b"), isSearching = true),
                RoomSearch(listOf("b", "c"), isSearching = false),
            ),
            shown,
        )
    }

    @Test
    fun `the search of the network ends by itself`() = runTest {
        assertEquals(
            listOf(RoomSearch(listOf("a"), isSearching = true), RoomSearch(listOf("a"), isSearching = false)),
            flowOf(listOf("a")).searchingFor(3.seconds).toList(),
        )
    }
}
