package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PartyPlaybackTest {
    private val playing = PlaybackState(10_000, isPlaying = true, speed = 1f, atHostMillis = 0, sequence = 1)
    private val player = FakePlayer()
    private val follower = PartyFollower()

    private fun follow(room: PlaybackState, at: Long) = follower.follow(room, player, player.snapshot(), at)

    private fun goAtOwnPace(room: PlaybackState, at: Long) =
        follower.goAtOwnPace(room, player, player.snapshot(), at)

    @Test
    fun `the room only hears about what the host changed`() {
        val inPlace = PlayerSnapshot(12_100, isPlaying = true, isLoading = false, speed = 1f, durationMillis = 60_000)
        assertNull(hostChange(playing, inPlace, nowMillis = 2_000))
        assertEquals(40_000, hostChange(playing, inPlace.copy(positionMillis = 40_000), 2_000)?.positionMillis)
        assertEquals(2f, hostChange(playing, inPlace.copy(speed = 2f), 2_000)?.speed)
        assertEquals(false, hostChange(playing, inPlace.copy(isPlaying = false), 2_000)?.isPlaying)
    }

    @Test
    fun `everyone waits while the video of the host loads`() {
        val loading = PlayerSnapshot(12_000, isPlaying = true, isLoading = true, speed = 1f, durationMillis = 60_000)
        assertEquals(false, hostChange(playing, loading, nowMillis = 2_000)?.isPlaying)
    }

    @Test
    fun `a participant goes where the room is`() {
        follow(playing, at = 5_000)
        assertTrue(player.isRunning)
        assertEquals(15_000, player.position)
        follow(playing.copy(isPlaying = false, positionMillis = 15_000, sequence = 2), at = 5_500)
        assertFalse(player.isRunning)
    }

    @Test
    fun `whoever pauses stays apart until playing again`() {
        follow(playing, at = 5_000)
        player.isRunning = false
        follow(playing, at = 5_500)
        follow(playing, at = 9_000)
        assertTrue(follower.isPausedByUser)
        assertFalse(player.isRunning)

        player.isRunning = true
        follow(playing, at = 20_000)
        assertFalse(follower.isPausedByUser)
        assertEquals(30_000, player.position)
    }

    @Test
    fun `a player that stops to open the next episode wasn't paused by its user`() {
        follow(playing, at = 5_000)
        player.isRunning = false
        player.isOpening = true
        follow(playing, at = 5_500)
        assertFalse(follower.isPausedByUser)

        player.isOpening = false
        follow(playing, at = 20_000)
        assertFalse(follower.isPausedByUser)
        assertTrue(player.isRunning)
        assertEquals(30_000, player.position)
    }

    @Test
    fun `neither was one whose video ended before the one of the host`() {
        follow(playing, at = 5_000)
        player.position = 59_500
        player.isRunning = false
        follow(playing, at = 49_600)
        assertFalse(follower.isPausedByUser)
        assertFalse(player.isRunning)
    }

    @Test
    fun `whoever plays again while the room is paused waits with it`() {
        follow(playing, at = 5_000)
        player.isRunning = false
        follow(playing, at = 5_500)
        val paused = playing.copy(isPlaying = false, positionMillis = 16_000, sequence = 2)
        follow(paused, at = 6_000)
        assertTrue(follower.isPausedByUser)

        player.isRunning = true
        follow(paused, at = 7_000)
        assertFalse(follower.isPausedByUser)
        assertFalse(player.isRunning)
    }

    @Test
    fun `moving the video is told apart from being behind`() {
        assertFalse(follow(playing, at = 5_000))
        assertFalse(follow(playing, at = 5_100))
        player.position = 50_000
        assertTrue(follow(playing, at = 5_600))
        assertFalse(follow(playing.copy(positionMillis = 30_000, sequence = 2), at = 0))
    }

    @Test
    fun `at their own pace, a participant only goes to the room once`() {
        goAtOwnPace(playing, at = 5_000)
        assertEquals(15_000, player.position)

        player.isRunning = true
        goAtOwnPace(playing, at = 20_000)
        goAtOwnPace(playing.copy(isPlaying = false, positionMillis = 50_000, sequence = 2), at = 21_000)
        assertEquals(15_000, player.position)
        assertTrue(player.isRunning)

        follower.resume()
        goAtOwnPace(playing, at = 25_000)
        assertEquals(35_000, player.position)
    }

    @Test
    fun `the participant chooses when to stop and start keeping up`() {
        follow(playing, at = 5_000)
        player.position = 14_000
        follow(playing, at = 5_000)
        assertEquals(1.05f, player.playbackSpeed)

        goAtOwnPace(playing, at = 5_500)
        assertEquals(1f, player.playbackSpeed)
        assertEquals(14_000, player.position)
        player.isRunning = false
        goAtOwnPace(playing, at = 20_000)
        assertFalse(player.isRunning)

        follow(playing, at = 20_500)
        assertTrue(player.isRunning)
        assertEquals(30_500, player.position)
    }

    private class FakePlayer : PartyPlayer {
        var isOpening = false
        var position = 0L
        var isRunning = false
        var playbackSpeed = 1f

        override fun snapshot() =
            PlayerSnapshot(position, isRunning, isLoading = isOpening, playbackSpeed, 60_000, isOpening)

        override fun setPlaying(isPlaying: Boolean) {
            isRunning = isPlaying
        }

        override fun seekTo(positionMillis: Long) {
            position = positionMillis
        }

        override fun setSpeed(speed: Float) {
            playbackSpeed = speed
        }

        override fun video(): PlayedVideo? = null
    }
}
