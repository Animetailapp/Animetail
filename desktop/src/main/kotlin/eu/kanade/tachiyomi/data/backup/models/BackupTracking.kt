package eu.kanade.tachiyomi.data.backup.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import tachiyomi.domain.track.manga.model.MangaTrack

@Serializable
data class BackupTracking(
    @ProtoNumber(1) var syncId: Int,
    @ProtoNumber(2) var libraryId: Long,
    @Deprecated("Use mediaId instead", level = DeprecationLevel.WARNING)
    @ProtoNumber(3)
    var mediaIdInt: Int = 0,
    @ProtoNumber(4) var trackingUrl: String = "",
    @ProtoNumber(5) var title: String = "",
    @ProtoNumber(6) var lastChapterRead: Float = 0F,
    @ProtoNumber(7) var totalChapters: Int = 0,
    @ProtoNumber(8) var score: Float = 0F,
    @ProtoNumber(9) var status: Int = 0,
    @ProtoNumber(10) var startedReadingDate: Long = 0,
    @ProtoNumber(11) var finishedReadingDate: Long = 0,
    @ProtoNumber(12) var private: Boolean = false,
    @ProtoNumber(100) var mediaId: Long = 0,
) {
    @Suppress("DEPRECATION")
    fun getTrackImpl(): MangaTrack {
        return MangaTrack(
            id = -1,
            mangaId = -1,
            trackerId = syncId.toLong(),
            remoteId = if (mediaIdInt != 0) mediaIdInt.toLong() else mediaId,
            libraryId = libraryId,
            title = title,
            lastChapterRead = lastChapterRead.toDouble(),
            totalChapters = totalChapters.toLong(),
            score = score.toDouble(),
            status = status.toLong(),
            startDate = startedReadingDate,
            finishDate = finishedReadingDate,
            remoteUrl = trackingUrl,
            private = private,
        )
    }
}

fun MangaTrack.toBackupTracking() = BackupTracking(
    syncId = trackerId.toInt(),
    mediaId = remoteId,
    libraryId = libraryId ?: 0,
    title = title,
    lastChapterRead = lastChapterRead.toFloat(),
    totalChapters = totalChapters.toInt(),
    score = score.toFloat(),
    status = status.toInt(),
    startedReadingDate = startDate,
    finishedReadingDate = finishDate,
    trackingUrl = remoteUrl,
    private = private,
)
