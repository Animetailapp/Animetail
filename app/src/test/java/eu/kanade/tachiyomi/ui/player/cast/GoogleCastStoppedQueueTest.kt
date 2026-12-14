package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import io.kotest.matchers.shouldBe
import io.mockk.every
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
}
