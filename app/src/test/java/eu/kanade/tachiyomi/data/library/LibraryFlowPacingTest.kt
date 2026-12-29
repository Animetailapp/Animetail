package eu.kanade.tachiyomi.data.library

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryFlowPacingTest {

    // SQLDelight notifies its queries through a conflated channel
    private val writes = Channel<Int>(Channel.CONFLATED)
    private val jobs = MutableStateFlow(LibraryJobState())
    private val loaded = mutableListOf<Int>()

    private fun TestScope.collectPaced() {
        writes.consumeAsFlow().pacedDuring(jobs).onEach { loaded += it }.launchIn(backgroundScope)
        runCurrent()
    }

    private fun TestScope.write(value: Int) {
        writes.trySend(value)
        runCurrent()
    }

    @Test
    fun `every change arrives at once while nothing runs`() = runTest {
        collectPaced()

        (1..3).forEach { write(it) }

        loaded shouldBe listOf(1, 2, 3)
    }

    @Test
    fun `a running job loads the library once per second and keeps the last change`() = runTest {
        jobs.value = LibraryJobState(syncing = true)
        collectPaced()

        (1..50).forEach { write(it) }
        loaded shouldBe listOf(1)

        advanceTimeBy(1001.milliseconds)
        loaded shouldBe listOf(1, 50)
    }

    @Test
    fun `the last change arrives as soon as the job ends`() = runTest {
        jobs.value = LibraryJobState(syncing = true)
        collectPaced()
        write(1)
        write(2)

        jobs.value = LibraryJobState()
        runCurrent()

        loaded shouldBe listOf(1, 2)
    }
}
