package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FinishSwipeSeekTest {

    @Test
    fun `swiping to the end of an episode is not taken as watching it`() {
        val swipe = MutableStateFlow<Pair<Int, Int>?>(100 to 1_300)
        var swipeWhenReported: Pair<Int, Int>? = null
        val viewModel = mockk<PlayerViewModel>(relaxed = true) {
            every { gestureSeekAmount } returns swipe
            every { seekPosition } returns MutableStateFlow(DURATION)
            every { updatePlayBackPos(any()) } answers {
                swipeWhenReported = swipe.value
                true
            }
        }

        viewModel.finishSwipeSeek(DURATION, precise = true)

        assertEquals(100 to 1_300, swipeWhenReported)
        assertNull(swipe.value)
        verifyOrder {
            viewModel.seekTo(DURATION.toInt(), true)
            viewModel.updatePlayBackPos(DURATION)
        }
    }

    private companion object {
        const val DURATION = 1_400f
    }
}
