package mihon.domain.calendar

/** Value of the columns preference that lets the width of the screen decide. */
const val AUTOMATIC_COLUMNS = 0

private const val MIN_AUTOMATIC_COLUMNS = 3
private const val AUTOMATIC_TILE_WIDTH_DP = 120
private const val SCREEN_MARGINS_DP = 32
private const val PORTRAIT_PREVIEW_COLUMNS = 3
private const val LANDSCAPE_PREVIEW_COLUMNS = 5

private val portraitOptions = listOf(AUTOMATIC_COLUMNS, 2, 3, 4, 5, 6)
private val landscapeOptions = listOf(AUTOMATIC_COLUMNS, 3, 4, 5, 6, 7, 8)

/**
 * Tiles per row for the current orientation: the count the user picked for it, or as many as fit in
 * [screenWidthDp] when automatic, never fewer than three. A stored value below one (a corrupt backup) counts as
 * automatic.
 */
fun updatesColumnsFor(
    landscape: Boolean,
    portraitColumns: Int,
    landscapeColumns: Int,
    screenWidthDp: Int,
): Int {
    val chosen = if (landscape) landscapeColumns else portraitColumns
    if (chosen >= 1) return chosen
    return ((screenWidthDp - SCREEN_MARGINS_DP) / AUTOMATIC_TILE_WIDTH_DP).coerceAtLeast(MIN_AUTOMATIC_COLUMNS)
}

/** Choices offered for an orientation; a [stored] value outside the usual ones is kept so it stays selected. */
fun updatesColumnOptions(landscape: Boolean, stored: Int): List<Int> {
    val options = if (landscape) landscapeOptions else portraitOptions
    return if (stored in options || stored < 0) options else (options + stored).sorted()
}

/** Tiles drawn in the preview of [columns]; the automatic choice shows a typical phone row. */
fun updatesPreviewColumns(landscape: Boolean, columns: Int): Int = when {
    columns != AUTOMATIC_COLUMNS -> columns
    landscape -> LANDSCAPE_PREVIEW_COLUMNS
    else -> PORTRAIT_PREVIEW_COLUMNS
}
