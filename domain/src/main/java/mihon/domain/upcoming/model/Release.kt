package mihon.domain.upcoming.model

/** An episode or chapter as the calendar sees it: its number and when it came out, in epoch milliseconds. */
data class Release(val number: Double, val uploadedAt: Long)
