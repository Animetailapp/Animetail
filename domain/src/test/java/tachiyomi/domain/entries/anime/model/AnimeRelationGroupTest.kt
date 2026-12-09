package tachiyomi.domain.entries.anime.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AnimeRelationGroupTest {

    @Test
    fun `recommendation groups are told apart from relations by their name`() {
        listOf("Recommendations", "Recomendaciones", "Similar anime", "You may also like")
            .map { AnimeRelationGroup(it, emptyList()).isRecommendation } shouldBe List(4) { true }
        listOf("Relations", "Sequel", "Prequel", "Side story")
            .map { AnimeRelationGroup(it, emptyList()).isRecommendation } shouldBe List(4) { false }
    }
}
