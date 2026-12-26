package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

data class WebtoonScrollPosition(
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
)

class WebtoonPageTracker(
    private var lastPosition: WebtoonScrollPosition = WebtoonScrollPosition(0, 0),
) {
    fun update(index: Int, offset: Int) {
        lastPosition = WebtoonScrollPosition(
            firstVisibleItemIndex = index.coerceAtLeast(0),
            firstVisibleItemScrollOffset = offset.coerceAtLeast(0),
        )
    }

    fun current(): WebtoonScrollPosition = lastPosition

    fun reset() {
        lastPosition = WebtoonScrollPosition(0, 0)
    }
}
