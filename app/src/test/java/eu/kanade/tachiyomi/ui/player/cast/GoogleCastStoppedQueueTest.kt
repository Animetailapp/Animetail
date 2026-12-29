package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GoogleCastStoppedQueueTest {

    // The Cast SDK calls these Android statics while its classes load, and the android.jar stubs throw.
    @BeforeEach
    fun mockClock() {
        mockkStatic(SystemClock::class, TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        every { SystemClock.elapsedRealtime() } returns 0L
    }

    @AfterEach
    fun unmockClock() {
        unmockkStatic(SystemClock::class, TextUtils::class)
    }

    private fun stoppedQueue(repeatMode: Int): GoogleCastStoppedQueue.Stopped {
        val media = MediaInfo.Builder("https://example.com/1.mp4").build()
        return GoogleCastStoppedQueue.Stopped(
            media = media,
            positionMs = 12_000,
            items = listOf(MediaQueueItem.Builder(media).build()),
            currentItemId = 0,
            repeatMode = repeatMode,
        )
    }

    @Test
    fun `resuming restores repeat all`() {
        val request = GoogleCastStoppedQueue.resumeRequest(stoppedQueue(MediaStatus.REPEAT_MODE_REPEAT_ALL), 1.0)

        request.queueData?.repeatMode shouldBe MediaStatus.REPEAT_MODE_REPEAT_ALL
    }

    @Test
    fun `resuming restores repeat one`() {
        val request = GoogleCastStoppedQueue.resumeRequest(stoppedQueue(MediaStatus.REPEAT_MODE_REPEAT_SINGLE), 1.0)

        request.queueData?.repeatMode shouldBe MediaStatus.REPEAT_MODE_REPEAT_SINGLE
    }

    @Test
    fun `a kept queue waits for its lost device until it is given up`() {
        val device = GoogleCastStoppedQueue.Device("id", "TV")
        GoogleCastStoppedQueue.loseDevice(device)
        GoogleCastStoppedQueue.lostDevice.value shouldBe null

        GoogleCastStoppedQueue.save(stoppedQueue(MediaStatus.REPEAT_MODE_REPEAT_OFF))
        GoogleCastStoppedQueue.loseDevice(device)
        GoogleCastStoppedQueue.lostDevice.value shouldBe device

        GoogleCastStoppedQueue.clear()
        GoogleCastStoppedQueue.stopped.value shouldBe null
        GoogleCastStoppedQueue.lostDevice.value shouldBe null
    }

    @Test
    fun `a new link replaces only the lost video`() {
        val played = queueItem(id = 4)
        val next = queueItem(id = 6)
        val queue = stoppedQueue(MediaStatus.REPEAT_MODE_REPEAT_OFF)
            .copy(items = listOf(played, queueItem(id = 5), next), currentItemId = 5)

        val renewed = queue.withCurrentMedia(MediaInfo.Builder("https://example.com/new.mp4").build())

        renewed.media.contentId shouldBe "https://example.com/new.mp4"
        renewed.positionMs shouldBe 12_000
        renewed.items[0] shouldBe played
        renewed.items[1].media?.contentId shouldBe "https://example.com/new.mp4"
        renewed.items[1].itemId shouldBe renewed.currentItemId
        renewed.upcoming shouldBe listOf(next)
    }

    private fun queueItem(id: Int) = mockk<MediaQueueItem> {
        every { itemId } returns id
        every { autoplay } returns true
    }
}
