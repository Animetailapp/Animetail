package tachiyomi.data.track.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.domain.track.manga.repository.MangaTrackRepository

class MangaTrackRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : MangaTrackRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveMangaId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.MANGA) ?: id

    override suspend fun getTrackByMangaId(id: Long): MangaTrack? =
        getTracksByMangaId(id).firstOrNull()

    override suspend fun getMangaTracks(): List<MangaTrack> =
        sqlDelight.getAllMangaTracks().map { it.toDomain() }

    override suspend fun getTracksByMangaIds(mangaIds: List<Long>): List<MangaTrack> =
        sqlDelight.getTracksByMangaIds(mangaIds.map { resolveMangaId(it) }.distinct()).map { it.toDomain() }

    override suspend fun getTracksByMangaId(mangaId: Long): List<MangaTrack> =
        sqlDelight.getTracksByEntryId(MediaType.MANGA, resolveMangaId(mangaId)).map { it.toDomain() }

    override fun getMangaTracksAsFlow(): Flow<List<MangaTrack>> =
        sqlDelight.changes.map { getMangaTracks() }

    override fun getTracksByMangaIdAsFlow(mangaId: Long): Flow<List<MangaTrack>> =
        sqlDelight.changes.map { getTracksByMangaId(mangaId) }

    override suspend fun delete(mangaId: Long, trackerId: Long) {
        sqlDelight.deleteTrackByEntryId(MediaType.MANGA, resolveMangaId(mangaId), trackerId)
    }

    override suspend fun upsertManga(track: MangaTrack) {
        sqlDelight.upsertMangaTrackByEntryId(
            TrackItem(
                id = track.id,
                mediaType = MediaType.MANGA,
                entryId = resolveMangaId(track.mangaId),
                trackerId = track.trackerId,
                remoteId = track.remoteId,
                libraryId = track.libraryId,
                title = track.title,
                progress = track.lastChapterRead,
                totalCount = track.totalChapters,
                status = track.status,
                score = track.score,
                remoteUrl = track.remoteUrl,
                startDate = track.startDate,
                finishDate = track.finishDate,
                isPrivate = track.private,
            ),
        )
    }

    override suspend fun upsertAllManga(tracks: List<MangaTrack>) {
        tracks.forEach { upsertManga(it) }
    }

    private fun TrackItem.toDomain() = MangaTrackMapper.mapTrack(
        id = id,
        mangaId = legacyDb?.resolveLegacyEntryId(entryId, MediaType.MANGA) ?: entryId,
        trackerId = trackerId,
        remoteId = remoteId,
        remoteUrl = remoteUrl,
        libraryId = libraryId,
        title = title,
        lastChapterRead = progress,
        totalChapters = totalCount,
        status = status,
        score = score,
        startDate = startDate,
        finishDate = finishDate,
        private = isPrivate,
    )
}
