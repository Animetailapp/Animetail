package aniyomi.ui.metadata.adapters

import kotlin.math.roundToInt

object MetadataUIUtil {
    fun applyAlpha(argb: Int, alphaFactor: Float = 1f): Int {
        if (alphaFactor >= 1f) return argb
        val alpha = (((argb ushr 24) and 0xFF) * alphaFactor.coerceIn(0f, 1f)).roundToInt()
        return (alpha shl 24) or (argb and 0x00FFFFFF)
    }
}
