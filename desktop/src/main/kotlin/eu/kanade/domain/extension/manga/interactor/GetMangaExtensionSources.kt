package eu.kanade.domain.extension.manga.interactor

import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import eu.kanade.tachiyomi.source.Source

data class MangaExtensionSourceItem(
    val source: Source,
    val label: String,
    val enabled: Boolean,
)

class GetMangaExtensionSources {
    fun subscribe(
        extension: MangaExtension.Installed,
        disabledSources: Set<String> = emptySet(),
    ): List<MangaExtensionSourceItem> =
        extension.sources.map { src ->
            MangaExtensionSourceItem(
                source = src,
                label = "${src.name} (${src.lang.uppercase()})",
                enabled = src.id.toString() !in disabledSources,
            )
        }
}
