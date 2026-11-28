package eu.kanade.tachiyomi.data.fallback

import kotlinx.coroutines.runBlocking
import mihon.feature.migration.list.search.BaseSmartSearchEngine
import mihon.feature.migration.list.search.SearchEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import tachiyomi.domain.items.episode.service.EpisodeRecognition

class CrossSourceMatchingTest {

    /** The migration's title search over a fixed list of titles, as a source would return them. */
    private class TitleSearch : BaseSmartSearchEngine<String>() {
        override fun getTitle(result: String) = result

        fun ranked(results: List<String>, title: String): List<SearchEntry<String>> = runBlocking {
            rankedSearch({ results }, title, deep = false)
        }
    }

    data class TitleCase(
        val description: String,
        val animeTitle: String,
        /** What the fallback source's search returns. */
        val results: List<String>,
        val expected: CrossSourceMatching.TitleMatch<String>,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("titleCases")
    fun `which search result is used without asking`(case: TitleCase) {
        val ranked = TitleSearch().ranked(case.results, case.animeTitle)
        assertEquals(case.expected, CrossSourceMatching.decide(ranked, case.animeTitle) { it }, case.description)
    }

    data class SeasonCase(
        val description: String,
        val title: String,
        val seasonNumber: Double,
        val isSeasonEntry: Boolean,
        val expected: Double,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("seasonCases")
    fun `which season of a multi-season entry is the anime`(case: SeasonCase) {
        assertEquals(
            case.expected,
            CrossSourceMatching.targetSeason(case.title, case.seasonNumber, case.isSeasonEntry),
            case.description,
        )
    }

    @Test
    fun `a season is picked only by its exact number, never guessed`() {
        val seasons = listOf("S1" to 1.0, "S2" to 2.0, "Movie" to -1.0)
        assertEquals("S2", CrossSourceMatching.pickSeason(seasons, 2.0) { it.second }?.first)
        assertEquals(null, CrossSourceMatching.pickSeason(seasons, 3.0) { it.second })
        // Two seasons numbered 2 (e.g. a split cour listed twice): ambiguous, so none
        assertEquals(null, CrossSourceMatching.pickSeason(seasons + ("S2 again" to 2.0), 2.0) { it.second })
    }

    data class EpisodeCase(
        val description: String,
        val entryTitle: String,
        /** Episode name to the number the extension gives (-1 when it gives none). */
        val episodes: List<Pair<String, Float>>,
        val target: Double,
        val expected: List<String>,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("episodeCases")
    fun `which fallback episodes are the episode`(case: EpisodeCase) {
        val found = CrossSourceMatching.episodesNumbered(case.episodes, case.target) { (name, number) ->
            EpisodeRecognition.parseEpisodeNumber(case.entryTitle, name, number.toDouble())
        }
        assertEquals(case.expected, found.map { it.first }, case.description)
    }

    companion object {
        @JvmStatic
        fun titleCases() = listOf(
            TitleCase(
                "the same title, alone in the results, is trusted",
                animeTitle = "Sousou no Frieren",
                results = listOf("Sousou no Frieren", "Frieren: Beyond Journey's End Mini Anime"),
                expected = CrossSourceMatching.TitleMatch.Confident("Sousou no Frieren"),
            ),
            TitleCase(
                "case and punctuation differences don't make a match uncertain",
                animeTitle = "Kaguya-sama: Love is War",
                results = listOf("Kaguya-sama - Love Is War"),
                expected = CrossSourceMatching.TitleMatch.Confident("Kaguya-sama - Love Is War"),
            ),
            TitleCase(
                "the next season is never taken for this one, even when it is the only result",
                animeTitle = "Spy x Family Season 2",
                results = listOf("Spy x Family Season 3"),
                expected = CrossSourceMatching.TitleMatch.Uncertain(listOf("Spy x Family Season 3")),
            ),
            TitleCase(
                "sub and dub entries with the same title are left to the user",
                animeTitle = "Dandadan",
                results = listOf("Dandadan", "Dandadan (Dub)"),
                expected = CrossSourceMatching.TitleMatch.Uncertain(listOf("Dandadan", "Dandadan (Dub)")),
            ),
            TitleCase(
                "a show listed under another name (English vs romaji) is asked, not guessed",
                animeTitle = "Boku no Hero Academia",
                results = listOf("My Hero Academia", "Boku no Kokoro no Yabai Yatsu"),
                expected = CrossSourceMatching.TitleMatch.Uncertain(
                    listOf("My Hero Academia", "Boku no Kokoro no Yabai Yatsu"),
                ),
            ),
            TitleCase(
                "nothing similar enough: no match",
                animeTitle = "Mushoku Tensei",
                results = listOf("One Piece", "Naruto"),
                expected = CrossSourceMatching.TitleMatch.None,
            ),
        )

        @JvmStatic
        fun seasonCases() = listOf(
            SeasonCase("a season entry uses its season number", "Season 2", 2.0, isSeasonEntry = true, 2.0),
            SeasonCase("\"Season N\" in the title", "Oshi no Ko Season 2", -1.0, isSeasonEntry = false, 2.0),
            SeasonCase("\"Nth Season\" in the title", "Mob Psycho 100 3rd Season", -1.0, isSeasonEntry = false, 3.0),
            SeasonCase("\"SN\" at the end of the title", "Vinland Saga S2", -1.0, isSeasonEntry = false, 2.0),
            SeasonCase("no season in the title: the first", "Frieren", -1.0, isSeasonEntry = false, 1.0),
            SeasonCase(
                "a number that isn't a season (Mob Psycho 100) is not one",
                "Mob Psycho 100",
                -1.0,
                isSeasonEntry = false,
                1.0,
            ),
        )

        @JvmStatic
        fun episodeCases() = listOf(
            EpisodeCase(
                "the episode with the same number",
                entryTitle = "Frieren",
                episodes = listOf("Episode 1" to 1f, "Episode 2" to 2f, "Episode 3" to 3f),
                target = 2.0,
                expected = listOf("Episode 2"),
            ),
            EpisodeCase(
                "numbers are read from the names when the extension gives none",
                entryTitle = "Frieren",
                episodes = listOf("Frieren Episode 11" to -1f, "Frieren Episode 12" to -1f),
                target = 12.0,
                expected = listOf("Frieren Episode 12"),
            ),
            EpisodeCase(
                "separate sub and dub episodes with the number are both candidates",
                entryTitle = "Dandadan",
                episodes = listOf("Ep 4 (Sub)" to 4f, "Ep 4 (Dub)" to 4f, "Ep 5 (Sub)" to 5f),
                target = 4.0,
                expected = listOf("Ep 4 (Sub)", "Ep 4 (Dub)"),
            ),
            EpisodeCase(
                "a half episode is not episode 5",
                entryTitle = "Show",
                episodes = listOf("Episode 5" to 5f, "Episode 5.5" to 5.5f),
                target = 5.5,
                expected = listOf("Episode 5.5"),
            ),
            EpisodeCase(
                "absolute numbering (season 2 listed as 13-24) is not mapped by position",
                entryTitle = "Show Season 2",
                episodes = (13..24).map { "Episode $it" to it.toFloat() },
                target = 1.0,
                expected = emptyList(),
            ),
            EpisodeCase(
                "an episode without a number matches nothing",
                entryTitle = "Show",
                episodes = listOf("Special" to -1f, "Episode 1" to 1f),
                target = -1.0,
                expected = emptyList(),
            ),
        )
    }
}
