package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.util.Locale

class OnlineSubtitlesTest {

    private val query = SubtitleQuery("A", null, 1, listOf("es", "en"))

    @Test
    fun `Failing provider leaves the results of the other`() = runTest {
        val search = OnlineSubtitles.searchAll(
            listOf(
                provider("Broken") { throw SubtitleException(Reason.QUOTA) },
                provider("Working") { listOf(result("en")) },
            ),
            query,
        )

        search.results shouldContainExactly listOf(result("en"))
        search.failures shouldContainExactly listOf(SubtitleSearch.Failure("Broken", Reason.QUOTA))
    }

    @Test
    fun `Provider without a key is skipped`() = runTest {
        val search = OnlineSubtitles.searchAll(
            listOf(provider("No key", isConfigured = false) { error("searched") }),
            query,
        )

        search shouldBe SubtitleSearch()
    }

    @Test
    fun `Results come in the order of the preferred languages, best first`() = runTest {
        val machine = result("es").copy(machineTranslated = true)
        val hearingImpaired = result("es-MX").copy(hearingImpaired = true)

        val search = OnlineSubtitles.searchAll(
            listOf(
                provider("One") { listOf(result("fr"), result("en"), machine) },
                provider("Two") { listOf(hearingImpaired, result("es")) },
            ),
            query,
        )

        search.results shouldContainExactly
            listOf(result("es"), hearingImpaired, machine, result("en"), result("fr"))
    }

    @Test
    fun `Only a sure match is taken automatically`() {
        val sure = result("en").copy(isExactMatch = true)

        OnlineSubtitles.bestAutomaticMatch(listOf(result("es"), sure.copy(machineTranslated = true), sure)) shouldBe
            sure
        OnlineSubtitles.bestAutomaticMatch(listOf(result("es"))).shouldBeNull()
        OnlineSubtitles.bestAutomaticMatch(emptyList()).shouldBeNull()
    }

    @ParameterizedTest
    @CsvSource(
        "Spy x Family, Spy x Family,",
        "Spy x Family Season 2, Spy x Family, 2",
        "Mob Psycho 100: 2nd Season, Mob Psycho 100, 2",
        "Overlord S4, Overlord, 4",
        "Season 2, Season 2,",
        "One Punch Man 3, One Punch Man 3,",
    )
    fun `Season is read from the title`(animeTitle: String, title: String, season: Int?) {
        val query = OnlineSubtitles.subtitleQuery(animeTitle, 5.0, listOf("en"), AnimeIds())

        query shouldBe SubtitleQuery(title, season, 5, listOf("en"), isSeasonGuessed = season != null)
    }

    @Test
    fun `Specials have no episode number to search`() {
        OnlineSubtitles.subtitleQuery("A", 12.5, emptyList(), AnimeIds()).episode.shouldBeNull()
        OnlineSubtitles.subtitleQuery("A", -1.0, emptyList(), AnimeIds()).episode.shouldBeNull()
    }

    @Test
    fun `Preferred languages keep their region, and default to the device's`() {
        OnlineSubtitles.preferredLanguages("eng, pt-BR,es,en, nonsense") shouldContainExactly
            listOf("en", "pt-BR", "es")
        OnlineSubtitles.preferredLanguages("", Locale.FRANCE) shouldContainExactly listOf("fr")
    }

    @Test
    fun `OpenSubtitles gets its own language codes`() {
        OpenSubtitlesProvider.languageCodes(listOf("zh", "es-419", "pt-BR", "en")) shouldContainExactly
            listOf("en", "es", "pt-br", "zh-cn", "zh-tw")
        OpenSubtitlesProvider.languageCodes(emptyList()).shouldBeEmpty()
    }

    private fun result(language: String) = SubtitleResult("P", "1", language, "")

    private fun provider(
        name: String,
        isConfigured: Boolean = true,
        search: () -> List<SubtitleResult>,
    ) = object : SubtitleProvider {
        override val name = name
        override val isConfigured = isConfigured
        override suspend fun search(query: SubtitleQuery) = search()
        override suspend fun download(result: SubtitleResult) = error("not used")
    }
}
