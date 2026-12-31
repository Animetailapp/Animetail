package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GoogleCastQueueTrackerTest {

    @BeforeEach
    fun setUp() {
        mockkStatic(SystemClock::class, TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        every { SystemClock.elapsedRealtime() } returns 0L
        GoogleCastQueueTracker.clear()
    }

    @AfterEach
    fun tearDown() {
        GoogleCastQueueTracker.clear()
        unmockkStatic(SystemClock::class, TextUtils::class)
    }

    private fun episode(number: Int, host: String = "example.com"): MediaInfo =
        MediaInfo.Builder("https://$host/$number.mp4").build()

    private fun item(id: Int, media: MediaInfo = episode(id)): MediaQueueItem = mockk {
        every { itemId } returns id
        every { this@mockk.media } returns media
    }

    private fun track(order: List<Int>, status: List<MediaQueueItem>, playing: MediaInfo? = null): List<Int> =
        GoogleCastQueueTracker.track(order, status, playing, fetch = { null }).map { it.itemId }

    @Test
    fun `played videos stay in the queue once the status stops describing them`() {
        track(listOf(1, 2, 3, 4), listOf(item(1), item(2)))

        track(listOf(1, 2, 3, 4), listOf(item(3), item(4))) shouldBe listOf(1, 2, 3, 4)
    }

    @Test
    fun `the previous video is found before its details arrive`() {
        track(listOf(1, 2, 3), listOf(item(3)))

        GoogleCastQueueTracker.neighborOf(3, offset = -1) shouldBe 2
        GoogleCastQueueTracker.neighborOf(1, offset = -1) shouldBe null
        GoogleCastQueueTracker.neighborOf(3, offset = 1) shouldBe null
    }

    @Test
    fun `the queue is kept while the device lists it again`() {
        track(listOf(1, 2, 3), listOf(item(1), item(2), item(3)))

        track(emptyList(), listOf(item(2)), playing = episode(2)) shouldBe listOf(1, 2, 3)
    }

    @Test
    fun `the queue survives the device clearing it when the last video finishes`() {
        track(listOf(1, 2, 3), listOf(item(1), item(2)))
        track(listOf(1, 2, 3), listOf(item(2), item(3)), playing = episode(3))

        track(emptyList(), emptyList(), playing = episode(3)) shouldBe listOf(1, 2, 3)
        GoogleCastQueueTracker.currentItemId(reportedId = 0, loadingId = 0, playing = episode(3)) shouldBe 3
    }

    @Test
    fun `a new queue with the same ids replaces the previous one`() {
        track(listOf(1, 2, 3), listOf(item(1), item(2), item(3)))
        val other = episode(1, host = "other.example.com")

        track(emptyList(), listOf(item(1, other)), playing = other) shouldBe listOf(1)
    }

    @Test
    fun `a video removed from the queue is forgotten`() {
        track(listOf(1, 2), listOf(item(1), item(2)))

        track(listOf(2), listOf(item(2))) shouldBe listOf(2)
        GoogleCastQueueTracker.mediaOf(1) shouldBe null
    }

    @Test
    fun `between two videos the current one is told by what loads or by its media`() {
        track(listOf(1, 2, 3), listOf(item(1), item(2), item(3)))

        GoogleCastQueueTracker.currentItemId(reportedId = 0, loadingId = 2, playing = null) shouldBe 2
        GoogleCastQueueTracker.currentItemId(reportedId = 0, loadingId = 0, playing = episode(3)) shouldBe 3
        GoogleCastQueueTracker.currentItemId(reportedId = 1, loadingId = 2, playing = episode(1)) shouldBe 1
    }

    @Test
    fun `a stopped queue starts again at the chosen video, where it was left`() {
        val stopped = GoogleCastStoppedQueue.Stopped(
            media = episode(2),
            positionMs = 12_000,
            items = listOf(item(1), item(2), item(3)),
            currentItemId = 2,
        )

        stopped.neighborOfCurrent(offset = -1) shouldBe 1
        val previous = stopped.startingAt(1, positionMs = 390_000)
        previous?.currentItemId shouldBe 1
        previous?.positionMs shouldBe 390_000
        previous?.media shouldBe episode(1)
        stopped.startingAt(9, positionMs = 0) shouldBe null
    }
}
