package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** A 16:9 video on a wider phone screen, so it has black bars at the sides. */
class VideoPlacementTest {

    private val surface = Size(2400f, 1080f)
    private val video = Size(1920f, 1080f)
    private val whole = VideoPlacement(1f, Offset.Zero)

    private fun VideoPlacement.pinch(zoom: Float, pan: Offset = Offset.Zero, focus: Offset = Offset.Zero) =
        transformedBy(zoom, pan, focus, video, surface)

    private infix fun Offset.shouldBeAt(expected: Offset) {
        x shouldBe (expected.x plusOrMinus 0.01f)
        y shouldBe (expected.y plusOrMinus 0.01f)
    }

    @Test
    fun `the point under the fingers stays under them`() {
        val focus = Offset(300f, -200f)

        val zoomed = whole.pinch(zoom = 2f, focus = focus)

        zoomed.scale shouldBe 2f
        (focus - zoomed.offset) / zoomed.scale shouldBeAt focus
    }

    @Test
    fun `the video can't be moved past its edges`() {
        val zoomed = whole.pinch(zoom = 2f).pinch(zoom = 1f, pan = Offset(5000f, -5000f))

        zoomed.offset shouldBeAt Offset((1920f * 2 - 2400f) / 2, -1080f / 2)
    }

    @Test
    fun `a video that fits the screen stays centered`() {
        whole.pinch(zoom = 1f, pan = Offset(200f, 200f)).offset shouldBeAt Offset.Zero
    }

    @Test
    fun `zooming out again returns to the whole video`() {
        val zoomed = whole.pinch(zoom = 3f, focus = Offset(900f, 400f))

        val back = zoomed.pinch(zoom = 0.1f, focus = Offset(-900f, 0f))

        back.scale shouldBe 1f
        back.offset shouldBeAt Offset.Zero
    }

    @Test
    fun `the zoom stops at four times`() {
        whole.pinch(zoom = 10f).scale shouldBe 4f
    }

    @Test
    fun `gliding gets closer with every step and ends at the target`() {
        val target = whole.pinch(zoom = 2f, focus = Offset(300f, 0f))

        val first = whole.movedTowards(target, elapsedMs = 8)
        val last = generateSequence(whole) { it.movedTowards(target, elapsedMs = 8) }.take(100).last()

        (first.scale > 1f && first.scale < target.scale) shouldBe true
        last shouldBe target
    }
}
