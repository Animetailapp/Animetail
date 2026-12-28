package tachiyomi.data.track.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class AnimeTrackRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeTrackRepository {

    override suspend fun getTrackByAnimeId(id: Long): AnimeTrack? =
        getTracksByAnimeId(id).firstOrNull()

    override suspend fun getAnimeTracks(): List<AnimeTrack> =
        db.getAllEntries(MediaType.ANIME).flatMap { getTracksByAnimeId(it.id) }

    override suspend fun getTracksByAnimeIds(animeIds: List<Long>): List<AnimeTrack> =
        animeIds.flatMap { getTracksByAnimeId(it) }

    override suspend fun getTracksByAnimeId(animeId: Long): List<AnimeTrack> =
        db.getTracks(animeId).filter { it.mediaType == MediaType.ANIME }.map { it.toDomain() }

    override fun getAnimeTracksAsFlow(): Flow<List<AnimeTrack>> =
        db.changes.map { getAnimeTracks() }

    override fun getTracksByAnimeIdAsFlow(animeId: Long): Flow<List<AnimeTrack>> =
        db.changes.map { getTracksByAnimeId(animeId) }

    override suspend fun delete(animeId: Long, trackerId: Long) {
        db.deleteTrack(animeId, trackerId)
    }

    override suspend fun upsertAnime(track: AnimeTrack) {
        db.upsertTrack(
            TrackItem(
                id = track.id,
                mediaType = MediaType.ANIME,
                entryId = track.animeId,
                trackerId = track.trackerId,
                remoteId = track.remoteId,
                libraryId = track.libraryId,
                title = track.title,
                progress = track.lastEpisodeSeen,
                totalCount = track.totalEpisodes,
                status = track.status,
                score = track.score,
                remoteUrl = track.remoteUrl,
                startDate = track.startDate,
                finishDate = track.finishDate,
                isPrivate = track.private,
            ),
        )
    }

    override suspend fun upsertAllAnime(tracks: List<AnimeTrack>) {
        tracks.forEach { upsertAnime(it) }
    }

    private fun TrackItem.toDomain() = AnimeTrackMapper.mapTrack(
        id = id,
        animeId = entryId,
        syncId = trackerId,
        remoteId = remoteId,
        libraryId = libraryId,
        title = title,
        lastEpisodeSeen = progress,
        totalEpisodes = totalCount,
        status = status,
        score = score,
        remoteUrl = remoteUrl,
        startDate = startDate,
        finishDate = finishDate,
        private = isPrivate,
    )
}
