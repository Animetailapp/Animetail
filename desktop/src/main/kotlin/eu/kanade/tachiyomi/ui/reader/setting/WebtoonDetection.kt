package eu.kanade.tachiyomi.ui.reader.setting

object WebtoonDetection {

    const val TALL_ASPECT_THRESHOLD: Float = 1.85f

    fun isTallPage(width: Int, height: Int, threshold: Float = TALL_ASPECT_THRESHOLD): Boolean =
        width > 0 && height > 0 && (height.toFloat() / width.toFloat()) >= threshold

    fun isWebtoonSample(dimensions: List<Pair<Int, Int>>, threshold: Float = TALL_ASPECT_THRESHOLD): Boolean {
        if (dimensions.isEmpty()) return false
        val tallCount = dimensions.count { (w, h) -> isTallPage(w, h, threshold) }
        return tallCount >= minOf(2, dimensions.size)
    }
}
