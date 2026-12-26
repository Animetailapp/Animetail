package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack

interface AnimeTracker {
    fun getStatusListAnime(): List<Long>
    fun getStatusForAnime(status: Long): String?
    fun getWatchingStatus(): Long
    fun getRewatchingStatus(): Long
    fun getCompletionStatus(): Long
    fun getScoreList(): List<String>
    fun displayScore(track: DomainAnimeTrack): String

    suspend fun add(track: DomainAnimeTrack): DomainAnimeTrack
    suspend fun update(track: DomainAnimeTrack, didWatchEpisode: Boolean = false): DomainAnimeTrack
    suspend fun bind(track: DomainAnimeTrack, hasSeenEpisodes: Boolean = false): DomainAnimeTrack
    suspend fun searchAnime(query: String): List<AnimeTrackSearch>
    suspend fun refresh(track: DomainAnimeTrack): DomainAnimeTrack
}
