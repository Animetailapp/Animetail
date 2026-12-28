package tachiyomi.domain.updates.model

/** How the rows of one day stand together in the compact lists. */
enum class CompactRowStyle {
    /** One block per day. */
    JOINED,

    /** A card per row. */
    SEPARATED,

    /** One container per day, with a line between its rows. */
    DIVIDED,
}
