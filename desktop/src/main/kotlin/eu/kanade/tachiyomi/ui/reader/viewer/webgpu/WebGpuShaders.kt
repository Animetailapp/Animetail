package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import androidx.compose.ui.graphics.ColorFilter
import eu.kanade.tachiyomi.ui.reader.viewer.buildReaderColorFilter

object WebGpuShaders {

    fun colorFilterFor(grayscale: Boolean, inverted: Boolean): ColorFilter? =
        buildReaderColorFilter(grayscale = grayscale, inverted = inverted)
}
