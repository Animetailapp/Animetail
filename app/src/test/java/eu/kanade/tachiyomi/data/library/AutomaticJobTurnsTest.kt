package eu.kanade.tachiyomi.data.library

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.AutomaticJobsMode
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AutomaticJobTurnsTest {

    private val preferences = LibraryPreferences(InMemoryPreferenceStore())
    private val turns = AutomaticJobTurns(preferences)
    private val events = mutableListOf<String>()

    private fun TestScope.launchJob(name: String, automatic: Boolean) = launch {
        turns.run(automatic) {
            events += "$name starts"
            delay(1.minutes)
            events += "$name ends"
        }
    }.also { runCurrent() }

    @Test
    fun `automatic jobs run one after another`() = runTest {
        launchJob("sync", automatic = true)
        launchJob("backup", automatic = true).join()

        events shouldBe listOf("sync starts", "sync ends", "backup starts", "backup ends")
    }

    @Test
    fun `a manual job starts while an automatic one runs`() = runTest {
        launchJob("sync", automatic = true)
        launchJob("update", automatic = false)

        events shouldBe listOf("sync starts", "update starts")
    }

    @Test
    fun `an automatic job waits for the manual ones`() = runTest {
        launchJob("update", automatic = false)
        launchJob("backup", automatic = true).join()

        events shouldBe listOf("update starts", "update ends", "backup starts", "backup ends")
    }

    @Test
    fun `a cancelled job gives up its turn`() = runTest {
        val update = launchJob("update", automatic = false)
        val sync = launchJob("sync", automatic = true)
        launchJob("backup", automatic = true)

        sync.cancelAndJoin()
        update.cancelAndJoin()
        runCurrent()

        events shouldBe listOf("update starts", "backup starts")
    }

    @Test
    fun `automatic jobs run together when simultaneous`() = runTest {
        preferences.automaticJobsMode.set(AutomaticJobsMode.SIMULTANEOUS)

        launchJob("sync", automatic = true)
        launchJob("backup", automatic = true)

        events shouldBe listOf("sync starts", "backup starts")
    }

    @Test
    fun `an automatic job starts once the main thread keeps answering quickly`() = runTest {
        val lags = ArrayDeque(listOf(900, 10, 300, 10, 10, 10, 10))

        turns.awaitAppLoaded(automatic = true) { lags.removeFirst().milliseconds }

        lags.size shouldBe 0
        currentTime shouldBe 1_750
    }

    @Test
    fun `an automatic job doesn't wait forever for a busy app`() = runTest {
        turns.awaitAppLoaded(automatic = true) { 1.seconds }

        currentTime shouldBe 10_000
    }

    @Test
    fun `nothing waits for the app when it's manual or the setting is off`() = runTest {
        turns.awaitAppLoaded(automatic = false) { 1.seconds }
        preferences.delayJobsOnAppStart.set(false)
        turns.awaitAppLoaded(automatic = true) { 1.seconds }

        currentTime shouldBe 0
    }
}
