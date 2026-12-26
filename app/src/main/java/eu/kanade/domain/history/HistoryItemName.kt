package eu.kanade.domain.history

private val NumberPrefix = Regex(
    """^(?:(?:episode|episodio|ep|chapter|cap[ií]tulo|cap|ch)\.?\s*)?(\d+(?:\.\d+)?)(?:$|\s*[-–—|]\s+|\s*:\s+|\.\s+)""",
    RegexOption.IGNORE_CASE,
)

/**
 * The episode or chapter name worth showing next to its number, without the number the source put in it
 * ("Episode 9 - The Return" is "The Return"). Null when the source only repeats the number ("Cap. 9") or the title.
 */
fun HistoryEntry.distinctItemName(): String? {
    val prefix = NumberPrefix.find(itemName.trim())?.takeIf { it.groupValues[1].toDouble() == number }
    val name = itemName.trim().removePrefix(prefix?.value.orEmpty()).trim()
    return name.takeUnless { it.isEmpty() || it.equals(title, ignoreCase = true) }
}
