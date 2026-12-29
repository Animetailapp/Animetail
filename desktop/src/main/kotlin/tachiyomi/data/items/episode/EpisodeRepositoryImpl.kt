package tachiyomi.data.items.episode

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaType
import dataanime.Episodes as DbEpisode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mihon.domain.upcoming.model.Release
import tachiyomi.data.items.episode.EpisodeSanitizer.sanitize
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository

class EpisodeRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : EpisodeRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveAnimeId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.ANIME) ?: id

    override suspend fun addAllEpisodes(episodes: List<Episode>): List<Episode> {
        val grouped = episodes.groupBy { resolveAnimeId(it.animeId) }
        grouped.forEach { (animeId, list) ->
            val animeTitle = sqlDelight.getAnimeById(animeId)?.title.orEmpty()
            sqlDelight.upsertEpisodesByAnimeId(
                animeId = animeId,
                episodes = list.map { ep ->
                    val sanitizedName = if (animeTitle.isNotBlank()) ep.name.sanitize(animeTitle) else ep.name
                    ep.copy(animeId = animeId, name = sanitizedName.ifBlank { ep.name }).toItem()
                },
            )
        }
        return grouped.keys.flatMap { sqlDelight.getEpisodesByAnimeId(it).map { row -> row.toDomain() } }
    }

    override suspend fun updateEpisode(episodeUpdate: EpisodeUpdate) {
        sqlDelight.updateEpisodeById(
            episodeId = episodeUpdate.id,
            seen = episodeUpdate.seen,
            bookmark = episodeUpdate.bookmark,
            fillermark = episodeUpdate.fillermark,
            lastSecondSeen = episodeUpdate.lastSecondSeen,
            totalSeconds = episodeUpdate.totalSeconds,
            dateUploadOverride = episodeUpdate.dateUploadOverride,
            name = episodeUpdate.name,
            scanlator = episodeUpdate.scanlator,
            episodeNumber = episodeUpdate.episodeNumber,
            sourceOrder = episodeUpdate.sourceOrder,
            dateUpload = episodeUpdate.dateUpload,
            summary = episodeUpdate.summary,
            previewUrl = episodeUpdate.previewUrl,
            memo = episodeUpdate.memo,
        )
        legacyDb?.let { db ->
            val ep = sqlDelight.getEpisodeById(episodeUpdate.id) ?: return@let
            val legacyAnimeId = db.resolveLegacyEntryId(ep.anime_id, MediaType.ANIME)
            val legacyEp = db.getEpisodes(legacyAnimeId).firstOrNull { it.url == ep.url } ?: return@let
            episodeUpdate.seen?.let { db.setEpisodeSeen(legacyEp.id, it) }
            episodeUpdate.bookmark?.let { db.setEpisodeBookmark(legacyEp.id, it) }
            episodeUpdate.fillermark?.let { db.setEpisodeFillermark(legacyEp.id, it) }
            episodeUpdate.dateUploadOverride?.let { db.setEpisodeDateOverride(legacyEp.id, it) }
            if (episodeUpdate.lastSecondSeen != null || episodeUpdate.totalSeconds != null) {
                db.updateEpisodeProgress(
                    episodeId = legacyEp.id,
                    lastSecondSeen = episodeUpdate.lastSecondSeen ?: legacyEp.lastSecondSeen,
                    totalSeconds = episodeUpdate.totalSeconds ?: legacyEp.totalSeconds,
                    seen = episodeUpdate.seen ?: legacyEp.seen,
                )
            }
        }
    }

    override suspend fun updateAllEpisodes(episodeUpdates: List<EpisodeUpdate>) {
        episodeUpdates.forEach { updateEpisode(it) }
    }

    override suspend fun removeEpisodesWithIds(episodeIds: List<Long>) {
        sqlDelight.removeEpisodesByIds(episodeIds)
    }

    override suspend fun getEpisodeByAnimeId(animeId: Long): List<Episode> =
        sqlDelight.getEpisodesByAnimeId(resolveAnimeId(animeId)).map { it.toDomain() }

    override suspend fun getEpisodesByAnimeIds(animeIds: List<Long>): Map<Long, List<Episode>> {
        val resolvedByOrig = animeIds.associateWith { resolveAnimeId(it) }
        val byResolved = sqlDelight.getEpisodesByAnimeIds(resolvedByOrig.values.distinct())
        return animeIds.associateWith { id -> byResolved[resolvedByOrig[id]].orEmpty().map { it.toDomain() } }
    }

    override suspend fun getBookmarkedEpisodesByAnimeId(animeId: Long): List<Episode> =
        sqlDelight.getBookmarkedEpisodesByAnimeId(resolveAnimeId(animeId)).map { it.toDomain() }

    override suspend fun getEpisodeById(id: Long): Episode? =
        sqlDelight.getEpisodeById(id)?.toDomain()

    override suspend fun getEpisodeByAnimeIdAsFlow(animeId: Long): Flow<List<Episode>> =
        sqlDelight.changes.map { getEpisodeByAnimeId(animeId) }

    override fun getRecentReleasesOfLibrary(since: Long): Flow<Map<Long, List<Release>>> =
        sqlDelight.changes.map {
            sqlDelight.getRecentEpisodeReleases(since)
                .groupBy({ it.anime_id }) { Release(number = it.episode_number, uploadedAt = it.date_upload) }
        }

    override suspend fun getEpisodeByUrlAndAnimeId(url: String, animeId: Long): Episode? =
        sqlDelight.getEpisodeByUrlAndAnimeId(url, resolveAnimeId(animeId))?.toDomain()

    private fun DbEpisode.toDomain() = Episode(
        id = _id,
        animeId = anime_id,
        seen = seen,
        bookmark = bookmark,
        fillermark = fillermark,
        lastSecondSeen = last_second_seen,
        totalSeconds = total_seconds,
        dateFetch = date_fetch,
        sourceOrder = source_order,
        url = url,
        name = name,
        dateUpload = date_upload,
        episodeNumber = episode_number,
        scanlator = scanlator,
        summary = summary,
        previewUrl = preview_url,
        lastModifiedAt = last_modified_at,
        version = version,
        dateUploadOverride = date_upload_override,
        memo = memo,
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
