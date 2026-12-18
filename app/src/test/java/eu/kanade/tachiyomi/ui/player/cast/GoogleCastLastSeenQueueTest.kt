package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GoogleCastLastSeenQueueTest {

    // Built after setUp: the Cast SDK classes read the Android clock while they load.
    private val episode by lazy { MediaInfo.Builder("https://example.com/1.mp4").build() }
    private val phoneQueue by lazy { listOf(MediaQueueItem.Builder(episode).build()) }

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

    private fun client(playing: MediaInfo?): RemoteMediaClient = mockk(relaxed = true) {
        every { mediaInfo } returns playing
        every { mediaStatus } returns null
        every { approximateStreamPosition } returns 42_000L
        every { mediaQueue.itemIds } returns IntArray(0)
    }

    @Test
    fun `a session dropped before its first status update resumes what it played on connect`() {
        val queue = GoogleCastLastSeenQueue { phoneQueue }

        queue.see(client(playing = episode))
        val resumed = queue.forDroppedSession(endedClient = null)

        resumed?.media?.contentId shouldBe episode.contentId
        resumed?.positionMs shouldBe 42_000L
        resumed?.items shouldBe phoneQueue
    }

    @Test
    fun `a detached media client falls back to the queue seen while connected`() {
        val queue = GoogleCastLastSeenQueue { phoneQueue }

        queue.see(client(playing = episode))
        queue.updatePosition(60_000L)

        queue.forDroppedSession(client(playing = null))?.positionMs shouldBe 60_000L
    }

    @Test
    fun `a session that never played anything has nothing to resume`() {
        val queue = GoogleCastLastSeenQueue { phoneQueue }

        queue.see(client(playing = null))

        queue.forDroppedSession(endedClient = null) shouldBe null
    }
}
