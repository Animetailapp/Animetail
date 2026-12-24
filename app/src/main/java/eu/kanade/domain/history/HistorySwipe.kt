package eu.kanade.domain.history

private const val REMOVE_FRACTION = 0.5f

/** Whether letting go of a row dragged by [distance] removes it. Speed doesn't count, so a quick flick never does. */
fun swipeRemoves(distance: Float, rowWidth: Int): Boolean = rowWidth > 0 && distance >= rowWidth * REMOVE_FRACTION
