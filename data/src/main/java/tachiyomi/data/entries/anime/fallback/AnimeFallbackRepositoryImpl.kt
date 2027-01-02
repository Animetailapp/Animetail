package tachiyomi.data.entries.anime.fallback

import dataanime.Anime_fallback_matches
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.entries.anime.fallback.model.AnimeFallbackMatch
import tachiyomi.domain.entries.anime.fallback.repository.AnimeFallbackRepository

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AnimeFallbackRepositoryImpl(
    private val handler: AnimeDatabaseHandler,
) : AnimeFallbackRepository {

    override suspend fun getSourceIds(animeId: Long): List<Long>? {
        return handler.awaitOneOrNull { anime_fallback_sourcesQueries.getSources(animeId) }?.let(::parseSourceIds)
    }

    override suspend fun getSourceIdsByAnimeIds(animeIds: List<Long>): Map<Long, List<Long>> {
        if (animeIds.isEmpty()) return emptyMap()
        return handler.awaitList { anime_fallback_sourcesQueries.getSourcesByAnimeIds(animeIds) }
            .associate { it.anime_id to parseSourceIds(it.source_ids) }
    }

    override suspend fun setSourceIds(animeId: Long, sourceIds: List<Long>?) {
        handler.await {
            if (sourceIds == null) {
                anime_fallback_sourcesQueries.deleteSources(animeId)
            } else {
                anime_fallback_sourcesQueries.upsertSources(animeId, sourceIds.distinct().joinToString(","))
            }
        }
    }

    override suspend fun getMatches(animeId: Long): List<AnimeFallbackMatch> {
        return handler.awaitList { anime_fallback_sourcesQueries.getMatches(animeId) }.map(::mapMatch)
    }

    override suspend fun getMatch(animeId: Long, sourceId: Long): AnimeFallbackMatch? {
        return handler.awaitOneOrNull { anime_fallback_sourcesQueries.getMatch(animeId, sourceId) }?.let(::mapMatch)
    }

    override suspend fun setMatch(match: AnimeFallbackMatch) {
        handler.await {
            anime_fallback_sourcesQueries.upsertMatch(
                animeId = match.animeId,
                sourceId = match.sourceId,
                url = match.url,
                title = match.title,
                confirmed = match.confirmed,
                updatedAt = match.updatedAt,
            )
        }
    }

    override suspend fun deleteMatch(animeId: Long, sourceId: Long) {
        handler.await { anime_fallback_sourcesQueries.deleteMatch(animeId, sourceId) }
    }

    override suspend fun deleteMatches(animeId: Long) {
        handler.await { anime_fallback_sourcesQueries.deleteMatches(animeId) }
    }

    private fun parseSourceIds(sourceIds: String): List<Long> {
        return sourceIds.split(',').mapNotNull { it.trim().toLongOrNull() }
    }

    private fun mapMatch(row: Anime_fallback_matches): AnimeFallbackMatch {
        return AnimeFallbackMatch(
            animeId = row.anime_id,
            sourceId = row.source_id,
            url = row.url,
            title = row.title,
            confirmed = row.confirmed,
            updatedAt = row.updated_at,
        )
    }
}
