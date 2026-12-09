package tachiyomi.domain.entries.anime.model

data class AnimeRelationGroup(
    val name: String,
    val anime: List<Anime>,
) {
    /**
     * Whether the source suggests these entries rather than relating them to the anime. Sources
     * name their groups freely, so this goes by the usual names: "Recommendations", "Similar"…
     */
    val isRecommendation: Boolean
        get() = RECOMMENDATION_NAMES.containsMatchIn(name)

    private companion object {
        val RECOMMENDATION_NAMES =
            Regex("""recom|similar|you may|might like|también te|te puede""", RegexOption.IGNORE_CASE)
    }
}
