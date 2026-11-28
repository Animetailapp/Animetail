package tachiyomi.domain.entries.anime.fallback.repository

import tachiyomi.domain.entries.anime.fallback.model.AnimeFallbackMatch

interface AnimeFallbackRepository {

    /** The anime's own fallback sources in order, or null when it uses the global default list. */
    suspend fun getSourceIds(animeId: Long): List<Long>?

    /** [getSourceIds] of each of [animeIds] that has its own list. */
    suspend fun getSourceIdsByAnimeIds(animeIds: List<Long>): Map<Long, List<Long>>

    /** Sets the anime's fallback sources (empty turns the fallback off), or null for the default. */
    suspend fun setSourceIds(animeId: Long, sourceIds: List<Long>?)

    suspend fun getMatches(animeId: Long): List<AnimeFallbackMatch>

    suspend fun getMatch(animeId: Long, sourceId: Long): AnimeFallbackMatch?

    suspend fun setMatch(match: AnimeFallbackMatch)

    suspend fun deleteMatch(animeId: Long, sourceId: Long)

    suspend fun deleteMatches(animeId: Long)
}
