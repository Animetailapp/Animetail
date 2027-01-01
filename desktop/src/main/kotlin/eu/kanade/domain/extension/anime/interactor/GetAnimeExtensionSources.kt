package eu.kanade.domain.extension.anime.interactor

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension

data class AnimeExtensionSourceItem(
    val source: AnimeSource,
    val label: String,
    val enabled: Boolean,
)

class GetAnimeExtensionSources {
    fun subscribe(
        extension: AnimeExtension.Installed,
        disabledSources: Set<String> = emptySet(),
    ): List<AnimeExtensionSourceItem> =
        extension.sources.map { src ->
            AnimeExtensionSourceItem(
                source = src,
                label = "${src.name} (${src.lang.uppercase()})",
                enabled = src.id.toString() !in disabledSources,
            )
        }
}
