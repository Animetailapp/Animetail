package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

interface MangaTracker {
    fun getStatusListManga(): List<Long>
    fun getStatusForManga(status: Long): String?
    fun getReadingStatus(): Long
    fun getRereadingStatus(): Long
    fun getCompletionStatus(): Long
    fun getScoreList(): List<String>
    fun displayScore(track: DomainMangaTrack): String

    suspend fun add(track: DomainMangaTrack): DomainMangaTrack
    suspend fun update(track: DomainMangaTrack, didReadChapter: Boolean = false): DomainMangaTrack
    suspend fun bind(track: DomainMangaTrack, hasReadChapters: Boolean = false): DomainMangaTrack
    suspend fun search(query: String): List<MangaTrackSearch>
    suspend fun refresh(track: DomainMangaTrack): DomainMangaTrack
}
