package eu.kanade.tachiyomi.data.watchparty.episode

import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.ui.download.library.data.secretAnimeIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.season.interactor.GetAnimeSeasonsByParentId
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.source.local.entries.anime.LocalAnimeSource

/** An anime of this device, to choose it for the room. */
data class PartyAnime(
    val animeId: Long,
    val title: String,
    val sourceName: String,
    val cover: AnimeCover,
    /** The one to go on with, null when it isn't known. */
    val nextEpisode: Episode? = null,
)

/** What can be chosen inside of an anime: its seasons, or its episodes from the first one to the last. */
sealed interface AnimeContents {
    data class Seasons(val seasons: List<PartyAnime>) : AnimeContents
    data class Episodes(val episodes: List<Episode>, val next: Episode?) : AnimeContents
}

/** What the user has to choose from for a room. Entries in a secret category stay out, also when only their series is. */
@Inject
class PartyLibrary(
    private val getHistory: GetAnimeHistory,
    private val getLibrary: GetLibraryAnime,
    private val getCategories: GetAnimeCategories,
    private val getNextEpisodes: GetNextEpisodes,
    private val getAnime: GetAnime,
    private val getEpisodes: GetEpisodesByAnimeId,
    private val getSeasons: GetAnimeSeasonsByParentId,
    private val getIncognitoState: GetAnimeIncognitoState,
    private val updateFromRemote: UpdateAnimeFromRemote,
    private val sourceManager: AnimeSourceManager,
    private val database: AnimeDatabaseHandler,
    private val downloads: AnimeDownloadManager,
) {
    /** What the user was watching lately, with the episode that comes next. */
    fun recent(): Flow<List<PartyAnime>> =
        combine(getHistory.subscribe(""), database.secretAnimeIds()) { history, secretIds ->
            val visible = mutableListOf<PartyAnime>()
            for (seen in history.distinctBy(AnimeHistoryWithRelations::animeId)) {
                if (visible.size == MAX_RECENT) break
                val anime = getAnime.await(seen.animeId) ?: continue
                if (!anime.isIn(secretIds)) visible += anime.toPartyAnime(nextEpisode(seen))
            }
            visible
        }.flowOn(Dispatchers.IO)

    /** The whole library. Secret and hidden categories aren't among the ones to filter by. */
    fun shelf(): Flow<PartyShelf> = combine(
        getLibrary.subscribe(),
        database.secretAnimeIds(),
        getCategories.subscribe(),
    ) { library, secretIds, categories ->
        // There is one for each category an anime is in.
        val entries = library.filterNot { it.anime.isIn(secretIds) }.groupBy(LibraryAnime::id).values.map { sameAnime ->
            sameAnime.first().toStoredAnime(categoryIds = sameAnime.mapTo(mutableSetOf(), LibraryAnime::category))
        }
        val usedIds = entries.flatMapTo(mutableSetOf(), StoredAnime::categoryIds)
        PartyShelf(entries, categories.filter { !it.secret && !it.hidden && it.id in usedIds })
    }.flowOn(Dispatchers.IO)

    private fun LibraryAnime.toStoredAnime(categoryIds: Set<Long>) = StoredAnime(
        anime = anime.toPartyAnime(nextEpisode = null),
        categoryIds = categoryIds,
        seenCount = seenCount,
        unseenCount = unseenCount,
        lastSeenAt = lastSeen,
        addedAt = anime.dateAdded,
        isDownloaded = anime.source == LocalAnimeSource.ID || downloads.getDownloadCount(anime) > 0,
    )

    /** @return null when the anime is no longer in this device. */
    suspend fun contentsOf(animeId: Long): AnimeContents? = withIOContext {
        val anime = getAnime.await(animeId) ?: return@withIOContext null
        if (anime.fetchType == FetchType.Seasons) AnimeContents.Seasons(seasonsOf(anime)) else episodesOf(anime)
    }

    private suspend fun seasonsOf(series: Anime): List<PartyAnime> {
        suspend fun stored() = getSeasons.await(series.id).map { it.anime }
        return stored().ifEmpty {
            updateFromRemote.awaitSeasonsUpdate(series, fetchDetails = !series.initialized, fetchSeasons = true)
            stored()
        }.withoutSecrets().map { it.toPartyAnime(nextEpisode = null) }
    }

    private suspend fun List<Anime>.withoutSecrets(): List<Anime> {
        val secretIds = database.secretAnimeIds().first()
        return filterNot { it.isIn(secretIds) }
    }

    private suspend fun episodesOf(anime: Anime): AnimeContents.Episodes {
        val episodes = getEpisodes.await(anime.id).ifEmpty {
            updateFromRemote.awaitEpisodesUpdate(anime, fetchDetails = !anime.initialized, fetchEpisodes = true)
            getEpisodes.await(anime.id)
        }
        return AnimeContents.Episodes(episodes.fromFirstToLast(), getNextEpisodes.await(anime.id).firstOrNull())
    }

    /**
     * What the others are told when [animeId] is chosen without an episode.
     *
     * @return null when it can't be told, as it's private.
     */
    suspend fun plan(animeId: Long): Pair<PlannedAnime, PartyEpisode.Planned>? = withIOContext {
        val anime = getAnime.await(animeId) ?: return@withIOContext null
        val isPrivate = anime.isIn(database.secretAnimeIds().first()) || getIncognitoState.await(anime.source)
        if (isPrivate) return@withIOContext null
        val sourceName = sourceManager.getOrStub(anime.source).name
        // The titles of the source, as others don't have the ones the user may have given them.
        val seriesTitle = anime.parentId?.let { getAnime.await(it) }?.ogTitle
        PlannedAnime(anime.ogTitle, sourceName, anime.source, seriesTitle) to
            PartyEpisode.Planned(anime.id, sourceName, anime.asAnimeCover())
    }

    /** Whether [animeId] or its series is in a secret category. It changes when the user moves it. */
    fun isSecret(animeId: Long): Flow<Boolean> = database.secretAnimeIds()
        .map { secretIds -> getAnime.await(animeId)?.isIn(secretIds) == true }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    /** The episode to go on with, or the last one when there are no more. */
    private suspend fun nextEpisode(seen: AnimeHistoryWithRelations): Episode? =
        getNextEpisodes.await(seen.animeId, seen.episodeId, onlyUnseen = false).firstOrNull()
            ?: getEpisodes.await(seen.animeId).find { it.id == seen.episodeId }

    private fun Anime.isIn(secretIds: Set<Long>) = id in secretIds || parentId in secretIds

    private fun Anime.toPartyAnime(nextEpisode: Episode?) =
        PartyAnime(id, title, sourceManager.getOrStub(source).name, asAnimeCover(), nextEpisode)

    private companion object {
        const val MAX_RECENT = 12
    }
}

/** Sources list the newest first, but not all of them number their episodes. */
internal fun List<Episode>.fromFirstToLast(): List<Episode> =
    if (all { it.episodeNumber >= 0 }) sortedBy(Episode::episodeNumber) else sortedByDescending(Episode::sourceOrder)
