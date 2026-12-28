package tachiyomi.domain.updates.model

/** How the updates are listed: big covers, or one short row per title. */
enum class UpdatesLayout {
    CARDS,
    COMPACT,
    ;

    val other: UpdatesLayout get() = if (this == CARDS) COMPACT else CARDS
}
