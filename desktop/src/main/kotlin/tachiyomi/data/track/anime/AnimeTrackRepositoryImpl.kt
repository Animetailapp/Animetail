package tachiyomi.data.track.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class AnimeTrackRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
) : AnimeTrackRepository {

    override suspend fun getTrackByAnimeId(id: Long): AnimeTrack? =
        getTracksByAnimeId(id).firstOrNull()

    override suspend fun getAnimeTracks(): List<AnimeTrack> =
        sqlDelight.getAllAnimeTracks().map { it.toDomain() }

    override suspend fun getTracksByAnimeIds(animeIds: List<Long>): List<AnimeTrack> =
        sqlDelight.getTracksByAnimeIds(animeIds.distinct()).map { it.toDomain() }

    override suspend fun getTracksByAnimeId(animeId: Long): List<AnimeTrack> =
        sqlDelight.getTracksByEntryId(MediaType.ANIME, animeId).map { it.toDomain() }

    override fun getAnimeTracksAsFlow(): Flow<List<AnimeTrack>> =
        sqlDelight.changes.map { getAnimeTracks() }

    override fun getTracksByAnimeIdAsFlow(animeId: Long): Flow<List<AnimeTrack>> =
        sqlDelight.changes.map { getTracksByAnimeId(animeId) }

    override suspend fun delete(animeId: Long, trackerId: Long) {
        sqlDelight.deleteTrackByEntryId(MediaType.ANIME, animeId, trackerId)
    }

    override suspend fun upsertAnime(track: AnimeTrack) {
        sqlDelight.upsertAnimeTrackByEntryId(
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
