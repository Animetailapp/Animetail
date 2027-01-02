package eu.kanade.presentation.components

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Moves the overlaid chrome of [TabChromeOverlay] up as the pages scroll down and back as they scroll up, before the
 * content itself scrolls (like `enterAlways`). Read [offset] in layout or draw lambdas only.
 */
@Stable
class TabChromeScrollState : NestedScrollConnection {
    var offset by mutableFloatStateOf(0f)
        private set

    var maxOffset by mutableFloatStateOf(0f)
        private set

    /** Height of the toolbar row below the status bar, the part that fades while it slides away. */
    var toolbarRow by mutableFloatStateOf(0f)
        private set

    fun updateBounds(maxOffset: Float, toolbarRow: Float) {
        this.maxOffset = maxOffset
        this.toolbarRow = toolbarRow
        offset = offset.coerceIn(0f, maxOffset)
    }

    /** Brings the whole chrome back, as when the content is sent back to its top. */
    suspend fun expand() {
        if (offset > 0f) animate(offset, 0f) { value, _ -> offset = value }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val collapsed = collapsedChromeOffset(offset, available.y, maxOffset)
        val consumed = offset - collapsed
        offset = collapsed
        return Offset(0f, consumed)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val target = settledChromeOffset(offset, maxOffset)
        if (target != offset) animate(offset, target) { value, _ -> offset = value }
        return Velocity.Zero
    }
}
