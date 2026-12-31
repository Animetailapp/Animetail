package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.sync.HostClock
import eu.kanade.tachiyomi.data.watchparty.sync.PlaybackSync
import eu.kanade.tachiyomi.data.watchparty.sync.SyncAction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PlaybackSyncTest {
    private val sync = PlaybackSync()
    private val playing = PlaybackState(10_000, isPlaying = true, speed = 1f, atHostMillis = 0, sequence = 1)

    private fun correct(position: Long, at: Long = 5_000, isLoading: Boolean = false, room: PlaybackState = playing) =
        sync.correct(room, position, at, isLoading)

    @Test
    fun `a small difference is left alone`() {
        assertEquals(SyncAction.ChangeSpeed(1f), correct(position = 14_800))
    }

    @Test
    fun `a moderate difference is corrected with the speed until it's gone`() {
        assertEquals(SyncAction.ChangeSpeed(1.05f), correct(position = 14_000))
        assertEquals(SyncAction.ChangeSpeed(1.05f), correct(position = 14_800))
        assertEquals(SyncAction.ChangeSpeed(1f), correct(position = 14_950))
        assertEquals(SyncAction.ChangeSpeed(0.95f), correct(position = 16_000))
    }

    @Test
    fun `a big difference seeks, but not again and again`() {
        assertEquals(SyncAction.Seek(15_000), correct(position = 2_000))
        assertEquals(SyncAction.None, correct(position = 2_000, at = 7_000))
        assertEquals(SyncAction.Seek(24_000), correct(position = 2_000, at = 14_000))
    }

    @Test
    fun `a player that is loading isn't disturbed`() {
        assertEquals(SyncAction.None, correct(position = 0, isLoading = true))
    }

    @Test
    fun `a paused room stays at its position`() {
        val paused = playing.copy(isPlaying = false)
        assertEquals(SyncAction.None, correct(position = 10_100, room = paused))
        assertEquals(SyncAction.Seek(10_000), correct(position = 12_000, room = paused))
    }

    @Test
    fun `the clock of the host comes from the fastest answer`() {
        val clock = HostClock()
        clock.onPong(sentAtMillis = 0, hostMillis = 50_900, receivedAtMillis = 1_000)
        clock.onPong(sentAtMillis = 2_000, hostMillis = 52_010, receivedAtMillis = 2_020)
        assertEquals(50_000, clock.offsetMillis)
    }
}
