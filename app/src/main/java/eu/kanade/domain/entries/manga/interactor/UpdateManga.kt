package eu.kanade.domain.entries.manga.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.manga.model.hasCustomCover
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tachiyomi.domain.entries.manga.interactor.MangaFetchInterval
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaRemoteUpdate
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.source.local.entries.manga.isLocal
import kotlin.time.Clock

@Inject
class UpdateManga(
    private val mangaRepository: MangaRepository,
    private val mangaFetchInterval: MangaFetchInterval,
    private val libraryPreferences: LibraryPreferences,
    private val coverCache: MangaCoverCache,
) {

    suspend fun await(mangaUpdate: MangaUpdate): Boolean {
        return mangaRepository.updateManga(mangaUpdate)
    }

    suspend fun await(mangaRemoteUpdate: MangaRemoteUpdate): Boolean {
        return mangaRepository.updateMangaRemote(mangaRemoteUpdate)
    }

    suspend fun awaitAll(mangaUpdates: List<MangaUpdate>): Boolean {
        return mangaRepository.updateAllManga(mangaUpdates)
    }

    suspend fun awaitUpdateFromSource(
        localManga: Manga,
        remoteManga: SManga,
        manualFetch: Boolean,
        coverCache: MangaCoverCache = this.coverCache,
    ): Boolean {
        val remoteTitle = try {
            remoteManga.title
        } catch (_: UninitializedPropertyAccessException) {
            ""
        }

        // Update favorite titles only when the advanced preference explicitly enables it.
        val title =
            if (remoteTitle.isNotEmpty() && (!localManga.favorite || libraryPreferences.updateMangaTitles.get())) {
                remoteTitle
            } else {
                null
            }

        val coverLastModified =
            when {
                // Never refresh covers if the url is empty to avoid "losing" existing covers
                remoteManga.thumbnail_url.isNullOrEmpty() -> null

                !manualFetch && localManga.thumbnailUrl == remoteManga.thumbnail_url -> null

                localManga.isLocal() -> Clock.System.now().toEpochMilliseconds()

                localManga.hasCustomCover(coverCache) -> {
                    coverCache.deleteFromCache(localManga, false)
                    null
                }

                else -> {
                    coverCache.deleteFromCache(localManga, false)
                    Clock.System.now().toEpochMilliseconds()
                }
            }

        val thumbnailUrl = remoteManga.thumbnail_url?.takeIf { it.isNotEmpty() }

        return mangaRepository.updateMangaRemote(
            MangaRemoteUpdate(
                id = localManga.id,
                title = title,
                coverLastModified = coverLastModified,
                author = remoteManga.author,
                artist = remoteManga.artist,
                description = remoteManga.description,
                genre = remoteManga.getGenres(),
                thumbnailUrl = thumbnailUrl,
                status = remoteManga.status.toLong(),
                updateStrategy = remoteManga.update_strategy,
                initialized = true,
                memo = remoteManga.memo,
            ),
        )
    }

    suspend fun awaitUpdateFetchInterval(
        manga: Manga,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        dateTime: LocalDateTime = Clock.System.now().toLocalDateTime(timeZone),
        window: Pair<Long, Long> = mangaFetchInterval.getWindow(dateTime.date, timeZone),
    ): Boolean {
        return mangaRepository.updateManga(
            mangaFetchInterval.withFetchInterval(manga, dateTime, timeZone, window),
        )
    }

    /** Sets the user-chosen update interval of [manga] to [days], or back to the estimated one when 0. */
    suspend fun awaitSetCustomFetchInterval(manga: Manga, days: Int): Boolean {
        if (days == 0) return awaitUpdateFetchInterval(manga.copy(fetchInterval = 0))
        val timeZone = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(timeZone)
        return mangaRepository.updateManga(mangaFetchInterval.customInterval(manga, days, now, timeZone))
    }

    suspend fun awaitUpdateLastUpdate(mangaId: Long): Boolean {
        return mangaRepository.updateManga(
            MangaUpdate(mangaId) { lastUpdate = Clock.System.now().toEpochMilliseconds() },
        )
    }

    suspend fun awaitUpdateCoverLastModified(mangaId: Long): Boolean {
        return mangaRepository.updateManga(
            MangaUpdate(mangaId) {
                coverLastModified = Clock.System.now().toEpochMilliseconds()
            },
        )
    }

    suspend fun awaitUpdateFavorite(mangaId: Long, favorite: Boolean): Boolean {
        val update = when (favorite) {
            true -> MangaUpdate(mangaId) { favoriteAt = Clock.System.now().toEpochMilliseconds() }
            false -> MangaUpdate(mangaId) { favoriteAt = null }
        }
        return mangaRepository.updateManga(update)
    }
}
