package eu.kanade.tachiyomi.data.watchparty.episode

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.download.library.data.secretAnimeIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetAnimeFavorites
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.season.interactor.GetAnimeSeasonsByParentId
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.source.local.entries.anime.LocalAnimeSource

/** What a source found. */
data class SourceResults(val sourceId: Long, val sourceName: String, val animes: List<PartyAnime>)

/** @param pending how many sources haven't answered yet. */
data class SourceSearch(val results: List<SourceResults>, val pending: Int)

/**
 * Finds the episode a room watches with this device's own library and extensions.
 *
 * The host only tells titles, numbers and the id of its source. Links never leave its device, so nothing it sends is
 * opened here.
 */
@Inject
class PartyEpisodeFinder(
    private val getAnime: GetAnime,
    private val getFavorites: GetAnimeFavorites,
    private val getSeasons: GetAnimeSeasonsByParentId,
    private val getEpisodes: GetEpisodesByAnimeId,
    private val networkToLocalAnime: NetworkToLocalAnime,
    private val updateFromRemote: UpdateAnimeFromRemote,
    private val sourceManager: AnimeSourceManager,
    private val sourcePreferences: SourcePreferences,
    private val database: AnimeDatabaseHandler,
    private val episodeDownload: PartyEpisodeDownload,
    private val library: PartyLibrary,
) {
    /** @param choice what the user already said is the same, if anything. */
    suspend fun find(content: WatchedContent, choice: OwnChoice?): PartyEpisode = withIOContext {
        var missing: PartyEpisode.MissingEpisode? = null
        val found = withTimeoutOrNull(SEARCH_TIMEOUT_MILLIS) {
            sourceManager.isInitialized.first { it }
            choice?.let { getAnime.await(it.animeId) }?.let { chosen ->
                val episode = choice.episodeIdFor(content)?.let { chosenEpisode(chosen, it) }
                    ?: episodeOf(chosen, content.numberedAs(choice)).namedAs(choice)
                // The same number would be another episode there, so looking by it would open the wrong one.
                if (episode is PartyEpisode.Found || (episode != null && choice.isShifted)) {
                    return@withTimeoutOrNull episode
                }
                missing = episode as? PartyEpisode.MissingEpisode
            }
            val title = content.seriesTitle ?: content.title
            val (sameSource, otherSources) = favorites(title).partition { it.source == content.sourceId }
            // The host's source goes first, as the video of another one may not last the same.
            val steps = listOf<suspend () -> List<Anime>>(
                { sameSource },
                { search(title, content.sourceId) },
                { search(title, LocalAnimeSource.ID) },
                { downloadedFirst(otherSources, content) },
            )
            for (candidates in steps) {
                for (anime in candidates().take(MAX_CANDIDATES)) {
                    if (!anime.mayHave(content)) continue
                    val episode = episodeOf(anime, content)
                    if (episode is PartyEpisode.Found) return@withTimeoutOrNull episode
                    missing = missing ?: episode as? PartyEpisode.MissingEpisode
                }
            }
            null
        }
        found ?: missing ?: PartyEpisode.NotFound(hasSource(content.sourceId))
    }

    /** An entry with the title of the series and without seasons is usually only one of them, and maybe not that one. */
    private fun Anime.mayHave(content: WatchedContent): Boolean {
        if (content.seriesTitle == null || fetchType == FetchType.Seasons) return true
        if (content.seriesTitle.isSameTitle(content.title)) return true
        return listOf(ogTitle, title).any { it.isSameTitle(content.title) || it.isSameTitle(content.fullTitle()) }
    }

    private suspend fun PartyEpisode?.namedAs(choice: OwnChoice): PartyEpisode? {
        if (this !is PartyEpisode.Found || !choice.isShifted) return this
        return copy(ownName = getEpisodes.await(animeId).find { it.id == episodeId }?.name)
    }

    private suspend fun chosenEpisode(anime: Anime, episodeId: Long): PartyEpisode.Found? {
        val episode = getEpisodes.await(anime.id).find { it.id == episodeId } ?: return null
        return PartyEpisode.Found(
            anime.id,
            episode.id,
            sourceManager.getOrStub(anime.source).name,
            anime.asAnimeCover(),
            ownName = episode.name,
        )
    }

    /** The user says that this episode is [content]. */
    suspend fun choiceOf(animeId: Long, episodeId: Long, content: WatchedContent): OwnChoice = withIOContext {
        val number = getEpisodes.await(animeId).find { it.id == episodeId }?.episodeNumber
        OwnChoice(animeId, number?.let(content::shiftTo) ?: 0.0, ChosenEpisode(content, episodeId))
    }

    /** Whether that episode of this device is [content], going by its titles. */
    suspend fun isSame(animeId: Long, episodeId: Long, content: WatchedContent): Boolean = withIOContext {
        val anime = getAnime.await(animeId) ?: return@withIOContext false
        val episode = getEpisodes.await(animeId).find { it.id == episodeId } ?: return@withIOContext false
        val own = WatchedContent(
            title = anime.ogTitle,
            episodeNumber = episode.episodeNumber,
            episodeName = episode.name,
            sourceName = "",
            seriesTitle = anime.parentId?.let { getAnime.await(it) }?.ogTitle,
        )
        content.isSameAs(own)
    }

    /** Finds the anime the host chose without an episode. */
    suspend fun findPlanned(planned: PlannedAnime, chosenAnimeId: Long?): PartyEpisode = withIOContext {
        val title = planned.seriesTitle ?: planned.title
        val found = withTimeoutOrNull(SEARCH_TIMEOUT_MILLIS) {
            sourceManager.isInitialized.first { it }
            chosenAnimeId?.let { getAnime.await(it) }
                ?: favorites(title).sortedByDescending { it.source == planned.sourceId }.firstOrNull()
                ?: search(title, planned.sourceId).firstOrNull()
        }
        if (found == null) {
            PartyEpisode.NotFound(hasSource(planned.sourceId))
        } else {
            PartyEpisode.Planned(found.id, sourceManager.getOrStub(found.source).name, found.asAnimeCover())
        }
    }

    /** The cover of [title] in any of the first sources of the user, for when nobody says which one it's from. */
    suspend fun findCover(title: String): AnimeCover? = withIOContext {
        withTimeoutOrNull(SEARCH_TIMEOUT_MILLIS) {
            sourceManager.isInitialized.first { it }
            sourcesToAsk(firstSourceId = null).take(MAX_COVER_SOURCES).firstNotNullOfOrNull { source ->
                // The titles come from strangers, so what isn't it doesn't get into the database.
                ask(source, title) { it.isSameTitle(title) }.withoutSecrets().firstOrNull()?.asAnimeCover()
            }
        }
    }

    /**
     * Entries that look like [title], from the library, the history and the sources, the most alike first. The ones the
     * user keeps in a secret category stay out.
     */
    suspend fun suggest(title: String, sourceId: Long?): List<PartyAnime> = withIOContext {
        val watched = library.recent().first().mapNotNull { getAnime.await(it.animeId) }
        val found = searchSources(title, firstSourceId = sourceId)
        (getFavorites.await() + watched + found).distinctBy(Anime::id)
            .filter { it.likenessTo(title) >= MIN_LIKENESS }
            .withoutSecrets()
            .sortedByDescending { it.likenessTo(title) }
            .take(MAX_SUGGESTIONS)
            .map { it.toPartyAnime() }
    }

    /** Looks for [query] in the sources of the user, leaving out what is in a secret category. */
    fun searchEverywhere(query: String): Flow<SourceSearch> = channelFlow {
        val sources = sourcesToAsk(firstSourceId = null).take(MAX_SEARCHED_SOURCES)
        val found = arrayOfNulls<SourceResults>(sources.size)
        var pending = sources.size
        val turns = Semaphore(SOURCES_AT_ONCE)
        val telling = Mutex()
        send(SourceSearch(emptyList(), pending))
        sources.forEachIndexed { index, source ->
            launch {
                val results = turns.withPermit { ask(source, query) }.withoutSecrets()
                    .distinctBy(Anime::id).map { it.toPartyAnime() }
                telling.withLock {
                    if (results.isNotEmpty()) found[index] = SourceResults(source.id, source.name, results)
                    pending--
                    send(SourceSearch(found.filterNotNull(), pending))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun List<Anime>.withoutSecrets(): List<Anime> {
        val secretIds = database.secretAnimeIds().first()
        return filterNot { it.id in secretIds || it.parentId in secretIds }
    }

    private fun Anime.likenessTo(text: String) = maxOf(ogTitle.likenessTo(text), title.likenessTo(text))

    private fun Anime.toPartyAnime() =
        PartyAnime(id, title, sourceManager.getOrStub(source).name, asAnimeCover())

    /** A slow one doesn't hold back the rest. */
    private suspend fun searchSources(query: String, firstSourceId: Long?): List<Anime> = coroutineScope {
        val turns = Semaphore(SOURCES_AT_ONCE)
        sourcesToAsk(firstSourceId).take(MAX_SOURCES)
            .map { source -> async { turns.withPermit { ask(source, query) } } }
            .awaitAll()
            .flatten()
    }

    private suspend fun ask(
        source: AnimeCatalogueSource,
        query: String,
        isWanted: (title: String) -> Boolean = { true },
    ): List<Anime> = withTimeoutOrNull(SOURCE_TIMEOUT_MILLIS) { resultsOf(source, query, isWanted) }.orEmpty()

    /** The pinned ones go before the others. */
    private fun sourcesToAsk(firstSourceId: Long?): List<AnimeCatalogueSource> {
        val pinned = sourcePreferences.pinnedAnimeSources.get()
        val languages = sourcePreferences.enabledLanguages.get()
        val hidden = sourcePreferences.disabledAnimeSources.get()
        return sourceManager.getVisibleCatalogueSources()
            .filter { it.id == firstSourceId || (it.lang in languages && "${it.id}" !in hidden) }
            .sortedWith(compareBy({ it.id != firstSourceId }, { "${it.id}" !in pinned }))
    }

    private fun hasSource(sourceId: Long?) = sourceId?.let(sourceManager::get) != null

    private suspend fun favorites(title: String): List<Anime> {
        return getFavorites.await().filter { it.ogTitle.isSameTitle(title) || it.title.isSameTitle(title) }
    }

    private suspend fun downloadedFirst(candidates: List<Anime>, content: WatchedContent): List<Anime> {
        val downloadedIds = candidates.filter { anime ->
            getEpisodes.await(anime.id).matching(content)?.let { episodeDownload.isInDevice(anime, it) } == true
        }.mapTo(mutableSetOf(), Anime::id)
        return candidates.sortedByDescending { it.id in downloadedIds }
    }

    private suspend fun search(title: String, sourceId: Long?): List<Anime> {
        val source = sourceId?.let(sourceManager::get) as? AnimeCatalogueSource ?: return emptyList()
        return resultsOf(source, title) { it.isSameTitle(title) }
    }

    private suspend fun resultsOf(
        source: AnimeCatalogueSource,
        query: String,
        isWanted: (title: String) -> Boolean = { true },
    ): List<Anime> = try {
        source.getSearchAnime(1, query, source.getFilterList()).animes
            .filter { isWanted(it.title) }
            .take(MAX_RESULTS)
            .map { networkToLocalAnime.await(it.toDomainAnime(source.id)) }
    } catch (e: Throwable) {
        // Extensions built for other versions of the app fail with errors, not only exceptions.
        // Their own timeouts look like a cancellation, and only a real one has to stop the search.
        currentCoroutineContext().ensureActive()
        logcat(LogPriority.WARN, e) { "A source couldn't be searched for the watch party" }
        emptyList()
    }

    /** Null when [anime] doesn't have the season the room watches. */
    private suspend fun episodeOf(anime: Anime, content: WatchedContent): PartyEpisode? {
        val entry = if (anime.fetchType == FetchType.Seasons) seasonOf(anime, content) ?: return null else anime
        val sourceName = sourceManager.getOrStub(entry.source).name
        val episode = getEpisodes.await(entry.id).matching(content) ?: run {
            updateFromRemote.awaitEpisodesUpdate(entry, fetchDetails = !entry.initialized, fetchEpisodes = true)
            getEpisodes.await(entry.id).matching(content)
        }
        val cover = entry.asAnimeCover()
        return if (episode == null) {
            PartyEpisode.MissingEpisode(entry.id, sourceName, cover)
        } else {
            PartyEpisode.Found(entry.id, episode.id, sourceName, cover)
        }
    }

    private suspend fun seasonOf(series: Anime, content: WatchedContent): Anime? {
        suspend fun stored() = getSeasons.await(series.id).map {
            it.anime
        }.find { it.ogTitle.isSameTitle(content.title) }
        return stored() ?: run {
            updateFromRemote.awaitSeasonsUpdate(series, fetchDetails = !series.initialized, fetchSeasons = true)
            stored()
        }
    }

    private companion object {
        const val SEARCH_TIMEOUT_MILLIS = 45_000L
        const val MAX_CANDIDATES = 3
        const val MIN_LIKENESS = .4f
        const val MAX_SUGGESTIONS = 8
        const val MAX_SOURCES = 8
        const val MAX_COVER_SOURCES = 4
        const val MAX_SEARCHED_SOURCES = 20
        const val MAX_RESULTS = 10
        const val SOURCES_AT_ONCE = 4
        const val SOURCE_TIMEOUT_MILLIS = 12_000L
    }
}
