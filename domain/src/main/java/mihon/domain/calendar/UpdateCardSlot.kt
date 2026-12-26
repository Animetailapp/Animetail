package mihon.domain.calendar

/** How a card of the updates list is drawn and how much of a grid row it takes. */
enum class UpdateCardSlot {
    /** The first entry of a day, across the whole row. */
    HERO,

    /** The only entry of its day, across the whole row even where heroes share it with a wide card. */
    LONE_HERO,

    /** The second and third entries of a day, or both when a day has only two, side by side. */
    WIDE,

    /** Every other entry. */
    TILE,
    ;

    /**
     * Cells taken in a grid of [columns] tiles per row, which is laid out as `2 * columns` cells so that
     * two wide cards fill a row exactly like [columns] tiles do.
     *
     * @param heroBesideWideCards puts the hero in half a row, next to the first wide card, as on wide
     * screens where a full-width hero would be a thin strip.
     */
    fun span(columns: Int, heroBesideWideCards: Boolean = false): Int = when (this) {
        LONE_HERO -> columns * CELLS_PER_TILE
        HERO -> if (heroBesideWideCards) columns else columns * CELLS_PER_TILE
        WIDE -> columns
        TILE -> CELLS_PER_TILE
    }

    private companion object {
        const val CELLS_PER_TILE = 2
    }
}

/**
 * The [UpdateCardSlot] of each item of [entries], or null at the headers. Within a day the first item is
 * the hero, the next two are wide cards and the rest are tiles. A day of two has two wide cards and no hero.
 */
fun <T> updateCardSlots(entries: List<DateGroupEntry<T>>): List<UpdateCardSlot?> {
    val slots = arrayOfNulls<UpdateCardSlot>(entries.size)
    var dayStart = 0
    while (dayStart < entries.size) {
        val dayEnd = (dayStart + 1 until entries.size)
            .firstOrNull { entries[it] is DateGroupEntry.WeekHeader || entries[it] is DateGroupEntry.DayHeader }
            ?: entries.size
        val itemIndexes = (dayStart until dayEnd).filter { entries[it] is DateGroupEntry.Item }
        itemIndexes.forEachIndexed { position, index ->
            slots[index] = when {
                position == 0 && itemIndexes.size == 1 -> UpdateCardSlot.LONE_HERO
                itemIndexes.size == 2 -> UpdateCardSlot.WIDE
                position == 0 -> UpdateCardSlot.HERO
                position > WIDE_CARDS_PER_DAY -> UpdateCardSlot.TILE
                else -> UpdateCardSlot.WIDE
            }
        }
        dayStart = dayEnd
    }
    return slots.asList()
}

private const val WIDE_CARDS_PER_DAY = 2
