package eu.kanade.domain.history

private const val CARD_WIDTH_SHARE = 0.54f
private const val CARD_MAX_WIDTH_DP = 236f
private const val POSTER_ASPECT = 2f / 3f
private const val WIDE_ASPECT = 16f / 9f
private const val WIDE_WIDTH_SHARE = 0.85f

// Title, position, progress and the resume button still fit inside a wide card this tall.
private const val WIDE_MIN_HEIGHT_DP = 176f
private const val POSTER_MIN_WIDTH_DP = 120f

/** How a "continue" card lays out: a 2:3 cover with the info over it, or a wide card with the info beside the cover. */
enum class ContinueCardShape { Poster, Wide }

data class ContinueCardSize(val widthDp: Float, val heightDp: Float, val shape: ContinueCardShape)

/**
 * Size of a "continue" carousel card in a list [listWidthDp] wide when at most [maxHeightDp] of the screen is left
 * for it below the toolbar and the section title. A poster takes most of a phone's width so the neighbors only peek,
 * capped on tablets. When it would not fit the height, a wide list (a phone in landscape) switches to a wide card as
 * tall as the room left, and a narrow one shrinks the poster instead.
 */
fun continueCardSize(listWidthDp: Float, maxHeightDp: Float): ContinueCardSize {
    val posterWidth = minOf(listWidthDp * CARD_WIDTH_SHARE, CARD_MAX_WIDTH_DP)
    if (posterWidth / POSTER_ASPECT <= maxHeightDp) {
        return ContinueCardSize(posterWidth, posterWidth / POSTER_ASPECT, ContinueCardShape.Poster)
    }
    if (listWidthDp > maxHeightDp * WIDE_ASPECT) {
        val height = maxHeightDp.coerceAtLeast(WIDE_MIN_HEIGHT_DP)
        val width = minOf(height * WIDE_ASPECT, listWidthDp * WIDE_WIDTH_SHARE)
        return ContinueCardSize(width, height, ContinueCardShape.Wide)
    }
    val width = (maxHeightDp * POSTER_ASPECT).coerceAtLeast(POSTER_MIN_WIDTH_DP)
    return ContinueCardSize(width, width / POSTER_ASPECT, ContinueCardShape.Poster)
}
