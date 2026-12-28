package tachiyomi.data.items.episode

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import mihon.domain.upcoming.model.Release
import tachiyomi.data.items.episode.EpisodeSanitizer.sanitize
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.data.items.episode.EpisodeSanitizer.sanitize
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository

class EpisodeRepositoryImpl(
    private val db: DesktopDatabase,
) : EpisodeRepository {

    override suspend fun addAllEpisodes(episodes: List<Episode>): List<Episode> {
        val grouped = episodes.groupBy { it.animeId }
        grouped.forEach { (animeId, list) ->
            val animeTitle = db.getEntryById(animeId)?.title.orEmpty()
            db.upsertEpisodes(
                animeId,
                list.map { ep ->
                    val sanitizedName = if (animeTitle.isNotBlank()) ep.name.sanitize(animeTitle) else ep.name
                    ep.copy(name = sanitizedName.ifBlank { ep.name }).toItem()
                },
            )
        }
        return grouped.keys.flatMap { getEpisodeByAnimeId(it) }
    }

    override suspend fun updateEpisode(episodeUpdate: EpisodeUpdate) {
        episodeUpdate.seen?.let { db.setEpisodeSeen(episodeUpdate.id, it) }
        episodeUpdate.bookmark?.let { db.setEpisodeBookmark(episodeUpdate.id, it) }
        episodeUpdate.fillermark?.let { db.setEpisodeFillermark(episodeUpdate.id, it) }
        episodeUpdate.dateUploadOverride?.let { db.setEpisodeDateOverride(episodeUpdate.id, it) }
        if (episodeUpdate.lastSecondSeen != null || episodeUpdate.totalSeconds != null) {
            db.updateEpisodeProgress(
                episodeId = episodeUpdate.id,
                lastSecondSeen = episodeUpdate.lastSecondSeen ?: 0L,
                totalSeconds = episodeUpdate.totalSeconds ?: 0L,
                seen = episodeUpdate.seen ?: false,
            )
        }
    }

    override suspend fun updateAllEpisodes(episodeUpdates: List<EpisodeUpdate>) {
        episodeUpdates.forEach { updateEpisode(it) }
    }

    override suspend fun removeEpisodesWithIds(episodeIds: List<Long>) {
        // Episode removal is managed during full source sync.
    }

    override suspend fun getEpisodeByAnimeId(animeId: Long): List<Episode> =
        db.getEpisodes(animeId).map { it.toDomain() }

    override suspend fun getEpisodesByAnimeIds(animeIds: List<Long>): Map<Long, List<Episode>> =
        animeIds.associateWith { getEpisodeByAnimeId(it) }

    override suspend fun getBookmarkedEpisodesByAnimeId(animeId: Long): List<Episode> =
        db.getEpisodes(animeId).filter { it.bookmark }.map { it.toDomain() }

    override suspend fun getEpisodeById(id: Long): Episode? =
        db.getAllEntries(MediaType.ANIME).firstNotNullOfOrNull { entry ->
            db.getEpisodes(entry.id).firstOrNull { it.id == id }?.toDomain()
        }

    override suspend fun getEpisodeByAnimeIdAsFlow(animeId: Long): Flow<List<Episode>> =
        db.changes.map { getEpisodeByAnimeId(animeId) }

    override fun getRecentReleasesOfLibrary(since: Long): Flow<Map<Long, List<Release>>> =
        db.changes.map {
            db.getLibraryEntries(MediaType.ANIME).associate { entry ->
                entry.id to db.getEpisodes(entry.id)
                    .filter { it.dateUpload >= since }
                    .map { Release(number = it.episodeNumber, uploadedAt = it.dateUpload) }
            }
        }

    override suspend fun getEpisodeByUrlAndAnimeId(url: String, animeId: Long): Episode? =
        db.getEpisodeByUrl(animeId, url)?.toDomain()

    private fun EpisodeItem.toDomain() = Episode(
        id = id,
        animeId = animeId,
        seen = seen,
        bookmark = bookmark,
        fillermark = fillermark,
        lastSecondSeen = lastSecondSeen,
        totalSeconds = totalSeconds,
        dateFetch = dateFetch,
        sourceOrder = sourceOrder,
        url = url,
        name = name,
        dateUpload = dateUpload,
        episodeNumber = episodeNumber,
        scanlator = scanlator,
        summary = summary,
        previewUrl = previewUrl,
        lastModifiedAt = dateFetch,
        version = 0L,
        dateUploadOverride = dateUploadOverride,
        memo = JsonObject.EMPTY,
    )

    private fun Episode.toItem() = EpisodeItem(
        id = if (id > 0L) id else 0L,
        animeId = animeId,
        url = url,
        name = name,
        episodeNumber = episodeNumber,
        scanlator = scanlator,
        summary = summary,
        previewUrl = previewUrl,
        seen = seen,
        bookmark = bookmark,
        fillermark = fillermark,
        lastSecondSeen = lastSecondSeen,
        totalSeconds = totalSeconds,
        dateFetch = dateFetch,
        dateUpload = dateUpload,
        dateUploadOverride = dateUploadOverride,
        sourceOrder = sourceOrder,
    )
}
