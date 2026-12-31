package eu.kanade.tachiyomi.ui.watchparty.player

import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.tachiyomi.data.watchparty.PartyEntry
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeDownload
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/** Tells the watch party what is playing, on this device or on the one it casts to. */
@Inject
class PartyEntries(
    private val getAnime: GetAnime,
    private val getCategories: GetAnimeCategories,
    private val getIncognitoState: GetAnimeIncognitoState,
    private val sourceManager: AnimeSourceManager,
    private val episodeDownload: PartyEpisodeDownload,
) {
    /** @param durationMillis null until it's known. */
    suspend fun entryOf(anime: Anime, episode: Episode, durationMillis: Long?): PartyEntry {
        val streamUrl = episode.url.takeIf { anime.source == NetworkStreamSource.id }
        val series = anime.parentId?.let { getAnime.await(it) }
        return PartyEntry(
            animeId = anime.id,
            episodeId = episode.id,
            content = WatchedContent(
                // The title of the source, as others don't have the one the user may have given it.
                title = anime.ogTitle.unlessLink(streamUrl),
                episodeNumber = episode.episodeNumber,
                episodeName = episode.name.unlessLink(streamUrl),
                sourceName = sourceManager.getOrStub(anime.source).name,
                durationMillis = durationMillis,
                sourceId = anime.source,
                seriesTitle = series?.ogTitle,
            ),
            cover = anime.asAnimeCover(),
            isPrivate = isPrivate(anime).first(),
            isDownloaded = episodeDownload.isInDevice(anime, episode),
            streamUrl = streamUrl,
        )
    }

    /** A link opened without a title is named after itself, and the others only get it when the host gives it to them. */
    private fun String.unlessLink(link: String?) = if (this == link) NetworkStreamSource.name else this

    suspend fun isIncognito(anime: Anime): Boolean = getIncognitoState.await(anime.source)

    /**
     * What is watched in incognito or is in a secret category is never named to the others. It can become so while it
     * plays, as the app is still in use during a cast or in picture-in-picture.
     */
    fun isPrivate(anime: Anime): Flow<Boolean> {
        val categories = listOfNotNull(anime.id, anime.parentId).map(getCategories::subscribe)
        return combine(getIncognitoState.subscribe(anime.source), combine(categories) { it.toList().flatten() }) {
                isIncognito,
                entryCategories,
            ->
            isIncognito || entryCategories.any(Category::secret)
        }.distinctUntilChanged()
    }
}
