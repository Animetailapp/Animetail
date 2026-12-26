package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeHistory
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeTracking
import eu.kanade.tachiyomi.data.backup.models.BackupEpisode
import eu.kanade.tachiyomi.data.backup.models.toBackupEpisode
import eu.kanade.tachiyomi.data.backup.models.toBackupTracking
import mihon.core.common.extensions.toByteArray
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.track.anime.model.AnimeTrack

data class AnimeBackupSourceData(
    val anime: Anime,
    val episodes: List<Episode> = emptyList(),
    val categoryIds: List<Long> = emptyList(),
    val history: List<BackupAnimeHistory> = emptyList(),
    val tracks: List<AnimeTrack> = emptyList(),
)

class AnimeBackupCreator {
    fun backupAnime(
        data: AnimeBackupSourceData,
        includeEpisodes: Boolean = true,
        includeCategories: Boolean = true,
        includeHistory: Boolean = true,
        includeTracking: Boolean = true,
    ): BackupAnime {
        val anime = data.anime
        val episodes: List<BackupEpisode> = if (includeEpisodes) {
            data.episodes.map { it.toBackupEpisode() }
        } else {
            emptyList()
        }
        val tracks: List<BackupAnimeTracking> = if (includeTracking) {
            data.tracks.map { it.toBackupTracking() }
        } else {
            emptyList()
        }
        return BackupAnime(
            source = anime.source,
            url = anime.url,
            title = anime.ogTitle,
            artist = anime.ogArtist,
            author = anime.ogAuthor,
            description = anime.ogDescription,
            genre = anime.ogGenre.orEmpty(),
            status = anime.ogStatus.toInt(),
            thumbnailUrl = anime.thumbnailUrl,
            backgroundUrl = anime.backgroundUrl,
            dateAdded = anime.dateAdded,
            episodes = episodes,
            categories = if (includeCategories) data.categoryIds else emptyList(),
            tracking = tracks,
            favorite = anime.favorite,
            episodeFlags = anime.episodeFlags.toInt(),
            viewer_flags = anime.viewerFlags.toInt(),
            history = if (includeHistory) data.history else emptyList(),
            updateStrategy = anime.updateStrategy,
            lastModifiedAt = anime.lastModifiedAt,
            favoriteModifiedAt = anime.favoriteModifiedAt,
            version = anime.version,
            notes = anime.notes,
            memo = anime.memo.toByteArray(),
            parentId = anime.parentId,
            seasonFlags = anime.seasonFlags,
            seasonNumber = anime.seasonNumber,
            seasonSourceOrder = anime.seasonSourceOrder,
            fetchType = anime.fetchType,
            audioLanguage = anime.audioLanguage,
            autoDownload = anime.autoDownload,
        )
    }
}
