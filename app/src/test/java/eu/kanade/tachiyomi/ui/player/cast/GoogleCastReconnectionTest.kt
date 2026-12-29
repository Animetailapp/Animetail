package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.cast.framework.media.RemoteMediaClient.MediaChannelResult
import com.google.android.gms.common.api.PendingResult
import com.google.android.gms.common.api.ResultCallback
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** When a reconnected receiver is trusted to be playing the lost video already. */
class GoogleCastReconnectionTest {

    // The Cast SDK calls these Android statics while its classes load, and the android.jar stubs throw.
    @BeforeEach
    fun mockAndroid() {
        mockkStatic(SystemClock::class, TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        every { SystemClock.elapsedRealtime() } returns 0L
    }

    @AfterEach
    fun unmockAndroid() {
        unmockkStatic(SystemClock::class, TextUtils::class)
    }

    @Test
    fun `a receiver that answers it plays the lost video is left alone`() = runTest {
        assertTrue(confirmsPlaying(client(answer(succeeds = true))))
    }

    @Test
    fun `another video on the receiver isn't the lost one`() = runTest {
        assertFalse(confirmsPlaying(client(answer(succeeds = true), playing = "https://example.com/2.mp4")))
    }

    @Test
    fun `the status of before isn't trusted when the request fails`() = runTest {
        assertFalse(confirmsPlaying(client(answer(succeeds = false))))
    }

    @Test
    fun `the status of before isn't trusted when the receiver doesn't answer`() = runTest {
        assertFalse(confirmsPlaying(client(mockk(relaxed = true))))
    }

    private suspend fun confirmsPlaying(client: RemoteMediaClient): Boolean {
        val lost = GoogleCastStoppedQueue.Stopped(
            media = MediaInfo.Builder(LOST_VIDEO).build(),
            positionMs = 12_000,
            items = emptyList(),
            currentItemId = 0,
            repeatMode = MediaStatus.REPEAT_MODE_REPEAT_OFF,
        )
        return with(GoogleCastReconnection) { client.confirmsPlaying(lost) }
    }

    private fun client(status: PendingResult<MediaChannelResult>, playing: String = LOST_VIDEO): RemoteMediaClient =
        mockk {
            every { requestStatus() } returns status
            every { hasMediaSession() } returns true
            every { playerState } returns MediaStatus.PLAYER_STATE_PLAYING
            every { mediaInfo } returns MediaInfo.Builder(playing).build()
        }

    private fun answer(succeeds: Boolean): PendingResult<MediaChannelResult> {
        val result = mockk<MediaChannelResult> { every { status.isSuccess } returns succeeds }
        return mockk {
            every { setResultCallback(any()) } answers
                { firstArg<ResultCallback<MediaChannelResult>>().onResult(result) }
        }
    }

    private companion object {
        const val LOST_VIDEO = "https://example.com/1.mp4"
    }
}
