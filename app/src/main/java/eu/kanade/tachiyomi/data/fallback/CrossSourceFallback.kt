package eu.kanade.tachiyomi.data.fallback

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.withLinkTimeout
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import mihon.feature.migration.list.search.SmartAnimeSourceSearchEngine
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.fallback.model.AnimeFallbackMatch
import tachiyomi.domain.entries.anime.fallback.repository.AnimeFallbackRepository
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.service.EpisodeRecognition
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import kotlin.time.Duration.Companion.minutes

/**
 * Finds an episode on another installed source when none of its videos work on the anime's own
 * source, for the player and the downloader. It is only a way to play or download the episode:
 * the anime, its episodes and their progress stay on the anime's own source.
 *
 * The anime's entry on each fallback source is found with the migration's title search (see
 * [SmartAnimeSourceSearchEngine]) and remembered, so the search runs once per show and source. A
 * match that isn't certain (see [CrossSourceMatching.decide]) is only used once the user confirms
 * it. The episode is then picked by its exact episode number, never by position.
 */
@Inject
@SingleIn(AppScope::class)
class CrossSourceFallback(
    private val context: Context,
    private val sourceManager: AnimeSourceManager,
    private val repository: AnimeFallbackRepository,
    private val playerPreferences: PlayerPreferences,
    private val getAnime: GetAnime,
) {
    private val searchEngine = SmartAnimeSourceSearchEngine(null)

    /** The user is asked which of [candidates] on [source] is the anime titled [animeTitle]. */
    data class MatchQuestion(
        val source: AnimeHttpSource,
        val animeTitle: String,
        val candidates: List<SAnime>,
    )

    sealed interface MatchAnswer {
        data class Picked(val entry: SAnime) : MatchAnswer

        /** The anime isn't on the source; it is not asked again. */
        data object NotOnSource : MatchAnswer

        /** Not now; the source is skipped this time and asked again next time. */
        data object Skip : MatchAnswer
    }

    /** Why a fallback source was passed over, for the logs. */
    sealed interface Skip {
        data object NoMatch : Skip
        data object NeedsConfirmation : Skip
        data object NotOnSource : Skip
        data class NoSeason(val season: Double) : Skip
        data class NoEpisode(val number: Double) : Skip
        data object NoVideos : Skip
        data class Failed(val error: Throwable) : Skip
    }

    /**
     * The episode found on a fallback source.
     *
     * @property entryTitle the title of the anime's entry on [source].
     * @property episodes the episodes of that entry with the episode's number (usually one).
     * @property hosters the hosters of [episodes], in the order of [episodes].
     */
    data class FallbackEpisode(
        val source: AnimeHttpSource,
        val entryTitle: String,
        val episodes: List<SEpisode>,
        val hosters: List<Hoster>,
    )

    /**
     * The anime's fallback sources in order: its own list, else the global default list when the
     * fallback is on. Its own source and sources that aren't installed are left out.
     */
    suspend fun sourcesFor(anime: Anime): List<AnimeHttpSource> {
        val ids = repository.getSourceIds(anime.id)
            ?: if (playerPreferences.crossSourceFallback().get()) defaultSourceIds() else emptyList()
        return ids.distinct()
            .filter { it != anime.source }
            .mapNotNull { sourceManager.get(it) as? AnimeHttpSource }
    }

    /** The global default list, for anime without a list of their own. */
    fun defaultSourceIds(): List<Long> = playerPreferences.crossSourceFallbackSources().get()

    /**
     * Finds [episode] of [anime] on its fallback sources, in order, skipping [excludedSourceIds]
     * (sources already tried for this episode). A source counts only when it has the episode with
     * at least one hoster; whether its videos play is up to the caller, who can call again with
     * that source excluded.
     *
     * @param ask asks the user to confirm an uncertain match; without it (the downloader), such
     *   a source is skipped with [Skip.NeedsConfirmation] until the user confirms it in the player.
     * @param onSkip told about each source passed over and why.
     */
    suspend fun find(
        anime: Anime,
        episode: Episode,
        excludedSourceIds: Set<Long>,
        ask: (suspend (MatchQuestion) -> MatchAnswer)?,
        onSkip: (AnimeHttpSource, Skip) -> Unit = { _, _ -> },
    ): FallbackEpisode? {
        val sources = sourcesFor(anime).filter { it.id !in excludedSourceIds }
        if (sources.isEmpty()) return null
        if (episode.episodeNumber < 0) {
            logcat(LogPriority.WARN) { "${anime.title}: '${episode.name}' has no episode number, no fallback" }
            return null
        }
        for (source in sources) {
            fun skip(reason: Skip) {
                logcat(LogPriority.INFO) {
                    "${anime.title} ep ${episode.episodeNumber}: fallback source ${source.name} skipped: $reason"
                }
                onSkip(source, reason)
            }
            try {
                val entry = when (val match = matchOn(anime, source, ask)) {
                    is MatchResult.Found -> match.entry

                    is MatchResult.Skipped -> {
                        skip(match.reason)
                        continue
                    }
                }
                val found = withLinkTimeout(SOURCE_TIMEOUT) { findEpisode(anime, episode, source, entry, ::skip) }
                    ?: continue
                logcat(LogPriority.INFO) {
                    "${anime.title} ep ${episode.episodeNumber}: found on ${source.name} as '${entry.title}' " +
                        "(${found.episodes.joinToString { it.name }}), ${found.hosters.size} hoster(s)"
                }
                return found
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "${anime.title}: fallback source ${source.name} failed" }
                skip(Skip.Failed(e))
            }
        }
        return null
    }

    private sealed interface MatchResult {
        data class Found(val entry: SAnime) : MatchResult
        data class Skipped(val reason: Skip) : MatchResult
    }

    private suspend fun matchOn(
        anime: Anime,
        source: AnimeHttpSource,
        ask: (suspend (MatchQuestion) -> MatchAnswer)?,
    ): MatchResult {
        repository.getMatch(anime.id, source.id)?.let { cached ->
            val url = cached.url ?: return MatchResult.Skipped(Skip.NotOnSource)
            return MatchResult.Found(entryOf(url, cached.title))
        }

        val title = searchTitle(anime)
        // Whatever the source finds for the full title can be offered to the user, as sources often
        // search alternative titles (romaji vs English); the shortened queries only when similar
        val ranked = withLinkTimeout(SOURCE_TIMEOUT) {
            searchEngine.rankedSearch(source, title, deep = false, minSimilarity = 0.0)
                .ifEmpty { searchEngine.rankedSearch(source, title, deep = true) }
        }
        return when (val decision = CrossSourceMatching.decide(ranked, title) { it.title }) {
            CrossSourceMatching.TitleMatch.None -> MatchResult.Skipped(Skip.NoMatch)

            is CrossSourceMatching.TitleMatch.Confident -> {
                remember(anime, source, decision.entry, confirmed = false)
                MatchResult.Found(decision.entry)
            }

            is CrossSourceMatching.TitleMatch.Uncertain -> {
                if (ask == null) return MatchResult.Skipped(Skip.NeedsConfirmation)
                when (val answer = ask(MatchQuestion(source, title, decision.candidates))) {
                    is MatchAnswer.Picked -> {
                        remember(anime, source, answer.entry, confirmed = true)
                        MatchResult.Found(answer.entry)
                    }

                    MatchAnswer.NotOnSource -> {
                        remember(anime, source, null, confirmed = true)
                        MatchResult.Skipped(Skip.NotOnSource)
                    }

                    MatchAnswer.Skip -> MatchResult.Skipped(Skip.NeedsConfirmation)
                }
            }
        }
    }

    /**
     * The title to search for: the anime's own, with its parent's in front for a season entry
     * whose title doesn't name the show (e.g. just "Season 2").
     */
    private suspend fun searchTitle(anime: Anime): String {
        val parentTitle = anime.parentId?.let { getAnime.await(it)?.title } ?: return anime.title
        return if (anime.title.contains(parentTitle, ignoreCase = true)) anime.title else "$parentTitle ${anime.title}"
    }

    private suspend fun remember(anime: Anime, source: AnimeHttpSource, entry: SAnime?, confirmed: Boolean) {
        repository.setMatch(
            AnimeFallbackMatch(
                animeId = anime.id,
                sourceId = source.id,
                url = entry?.url,
                title = entry?.title ?: "",
                confirmed = confirmed,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun findEpisode(
        anime: Anime,
        episode: Episode,
        source: AnimeHttpSource,
        entry: SAnime,
        skip: (Skip) -> Unit,
    ): FallbackEpisode? {
        val fetchType = try {
            source.getAnimeDetails(entry).fetch_type
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Details are only needed to tell a multi-season entry apart; most entries have episodes
            logcat(LogPriority.WARN, e) { "${source.name}: no details for '${entry.title}'" }
            FetchType.Episodes
        }
        val episodesEntry = if (fetchType == FetchType.Seasons) {
            val target = CrossSourceMatching.targetSeason(anime.title, anime.seasonNumber, anime.parentId != null)
            CrossSourceMatching.pickSeason(source.getSeasonList(entry), target) { it.season_number }
                ?: return null.also { skip(Skip.NoSeason(target)) }
        } else {
            entry
        }

        val episodes = CrossSourceMatching.episodesNumbered(
            source.getEpisodeList(episodesEntry),
            episode.episodeNumber,
        ) { EpisodeRecognition.parseEpisodeNumber(episodesEntry.title, it.name, it.episode_number.toDouble()) }
        if (episodes.isEmpty()) return null.also { skip(Skip.NoEpisode(episode.episodeNumber)) }

        val hosters = episodes.flatMap { EpisodeLoader.getHosters(context, it, source) }
        if (hosters.isEmpty()) return null.also { skip(Skip.NoVideos) }
        return FallbackEpisode(source, entry.title, episodes, hosters)
    }

    // The anime's settings screen

    suspend fun getSourceIds(animeId: Long): List<Long>? = repository.getSourceIds(animeId)

    suspend fun setSourceIds(animeId: Long, sourceIds: List<Long>?) = repository.setSourceIds(animeId, sourceIds)

    suspend fun getMatches(animeId: Long): List<AnimeFallbackMatch> = repository.getMatches(animeId)

    suspend fun forgetMatches(animeId: Long) = repository.deleteMatches(animeId)

    private fun entryOf(url: String, title: String) = SAnime.create().also {
        it.url = url
        it.title = title
    }

    private companion object {
        // For the search and for the episode each. A source that never answers would otherwise keep
        // the player loading, or hold a download's slot.
        val SOURCE_TIMEOUT = 2.minutes
    }
}
