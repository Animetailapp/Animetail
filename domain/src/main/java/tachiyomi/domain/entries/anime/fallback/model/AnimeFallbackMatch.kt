package tachiyomi.domain.entries.anime.fallback.model

/**
 * The entry of an anime on one of its fallback sources, remembered after the first search.
 *
 * @property url the entry's url on the fallback source, or null when the user said the anime
 *   isn't on that source.
 * @property confirmed whether the user picked this entry, rather than the title search.
 */
data class AnimeFallbackMatch(
    val animeId: Long,
    val sourceId: Long,
    val url: String?,
    val title: String,
    val confirmed: Boolean,
    val updatedAt: Long,
)
