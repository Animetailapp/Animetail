package eu.kanade.domain.history

fun historyEntry(
    historyId: Long = 1,
    titleId: Long = 1,
    number: Double = 1.0,
    viewedAt: Long = 0,
    itemName: String = "",
    title: String = "Title $titleId",
    backdropData: Any? = null,
    isSeen: Boolean = false,
    progress: HistoryProgress? = null,
) = HistoryEntry(
    historyId = historyId,
    itemId = historyId,
    titleId = titleId,
    title = title,
    sourceName = "Source",
    number = number,
    itemName = itemName,
    viewedAt = viewedAt,
    coverData = "cover $titleId",
    backdropData = backdropData,
    isInLibrary = false,
    isSeen = isSeen,
    progress = progress,
)
