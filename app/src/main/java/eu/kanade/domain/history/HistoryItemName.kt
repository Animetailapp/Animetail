package eu.kanade.domain.history

private val NumberPrefix = Regex("""^(episode|episodio|ep|chapter|cap[ií]tulo|cap|ch)\.?\s*""")

/**
 * The episode or chapter name worth showing under its number, or null when the source only repeats the number
 * ("Episode 9", "Cap. 9", "9") or the title.
 */
fun HistoryEntry.distinctItemName(): String? {
    val name = itemName.trim()
    if (name.isEmpty() || name.equals(title, ignoreCase = true)) return null
    if (!hasNumber) return name
    val bareNumber = name.lowercase().replace(NumberPrefix, "").trim().toDoubleOrNull()
    return name.takeUnless { bareNumber == number }
}
