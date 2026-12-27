package eu.kanade.domain.history

/** How the history lists its titles: cards with artwork, or one short row per title. */
enum class HistoryLayout {
    Detailed,
    Compact,
    ;

    val other: HistoryLayout get() = if (this == Detailed) Compact else Detailed
}
