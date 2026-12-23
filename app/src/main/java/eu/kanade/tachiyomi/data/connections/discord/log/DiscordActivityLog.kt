package eu.kanade.tachiyomi.data.connections.discord.log

import android.content.Context
import dev.icerock.moko.resources.PluralsResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.source.manga.interactor.GetMangaIncognitoState
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.connections.discord.areHidden
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.source.anime.isNsfw
import eu.kanade.tachiyomi.source.manga.isNsfw
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import logcat.LogPriority
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.time.Duration
import java.time.Instant
import java.util.Date

private val SUMMARY_PERIOD = Duration.ofDays(7)

/**
 * Writes what the user watches and reads to a channel of their own through a Discord webhook, only the events chosen
 * in the settings. Entries hidden from Discord are never sent: incognito, secret or excluded categories and NSFW
 * extensions.
 */
@Inject
@SingleIn(AppScope::class)
class DiscordActivityLog(
    private val context: Context,
    private val preferences: ConnectionsPreferences,
    private val webhook: DiscordWebhook,
    private val getAnime: GetAnime,
    private val getManga: GetManga,
    private val getAnimeCategories: GetAnimeCategories,
    private val getMangaCategories: GetMangaCategories,
    private val getAnimeIncognitoState: GetAnimeIncognitoState,
    private val getMangaIncognitoState: GetMangaIncognitoState,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val getChaptersByMangaId: GetChaptersByMangaId,
    private val animeHistoryRepository: AnimeHistoryRepository,
    private val mangaHistoryRepository: MangaHistoryRepository,
    private val animeSourceManager: AnimeSourceManager,
    private val mangaSourceManager: MangaSourceManager,
    private val animeExtensionManager: AnimeExtensionManager,
    private val mangaExtensionManager: MangaExtensionManager,
    scope: CoroutineScope,
) {

    // One at a time, so the channel keeps the order in which things happened
    private val pendingEvents = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launchIO {
            for (sendEvent in pendingEvents) {
                try {
                    sendEvent()
                } catch (e: Exception) {
                    logcat(LogPriority.WARN, e) { "Couldn't log an event to Discord" }
                }
            }
        }
    }

    fun onEpisodeStarted(episode: Episode) = enqueue(DiscordLogEvent.EPISODE_STARTED) {
        val anime = visibleAnime(episode.animeId) ?: return@enqueue
        send(DiscordLogEvent.EPISODE_STARTED, anime, episode.label())
    }

    /** Call it the first time [episode] is seen, not when it's watched again. */
    fun onEpisodeSeen(episode: Episode) = enqueue(DiscordLogEvent.EPISODE_SEEN, DiscordLogEvent.ANIME_FINISHED) {
        val anime = visibleAnime(episode.animeId) ?: return@enqueue
        send(DiscordLogEvent.EPISODE_SEEN, anime, episode.label())
        if (anime.status == SAnime.COMPLETED.toLong() &&
            getEpisodesByAnimeId.await(anime.id).areAllSeenAfter(episode)
        ) {
            send(DiscordLogEvent.ANIME_FINISHED, anime)
        }
    }

    fun onChapterStarted(chapter: Chapter) = enqueue(DiscordLogEvent.CHAPTER_STARTED) {
        val manga = visibleManga(chapter.mangaId) ?: return@enqueue
        send(DiscordLogEvent.CHAPTER_STARTED, manga, chapter.label())
    }

    /** Call it the first time [chapter] is read, not when it's read again. */
    fun onChapterRead(chapter: Chapter) = enqueue(DiscordLogEvent.CHAPTER_READ, DiscordLogEvent.MANGA_FINISHED) {
        val manga = visibleManga(chapter.mangaId) ?: return@enqueue
        send(DiscordLogEvent.CHAPTER_READ, manga, chapter.label())
        if (manga.status == SManga.COMPLETED.toLong() &&
            getChaptersByMangaId.await(manga.id).areAllReadAfter(chapter)
        ) {
            send(DiscordLogEvent.MANGA_FINISHED, manga)
        }
    }

    /** Whether the webhook in the settings works. */
    suspend fun sendTest(): Boolean {
        return post(
            title = context.stringResource(MR.strings.app_name),
            text = context.stringResource(TLMR.strings.discord_log_test_message),
            coverUrl = null,
        )
    }

    /**
     * Sends what was seen and read since the last summary, a week ago at most. Returns false if Discord couldn't be
     * reached.
     */
    suspend fun sendWeeklySummary(): Boolean {
        if (!preferences.discordLogEnabled().get()) return true
        val now = Instant.now()
        val lastSummary = Instant.ofEpochMilli(preferences.discordLogLastSummary().get())
        val sent = sendSummary(since = maxOf(lastSummary, now.minus(SUMMARY_PERIOD)))
        if (sent) preferences.discordLogLastSummary().set(now.toEpochMilli())
        return sent
    }

    /** What was seen while the log was paused stays out of the next summary. */
    fun onResumed() = preferences.discordLogLastSummary().set(Instant.now().toEpochMilli())

    /** Sends the last seven days without waiting for Sunday. */
    suspend fun sendSummaryNow(): Boolean = sendSummary(since = Instant.now().minus(SUMMARY_PERIOD))

    private suspend fun sendSummary(since: Instant): Boolean {
        val seen = animeHistoryRepository.getSeenCountsSince(Date.from(since)).mapNotNull { (animeId, count) ->
            visibleAnime(animeId)?.let { "${it.title}: ${countText(AYMR.plurals.anime_num_episodes, count)}" }
        }
        val read = mangaHistoryRepository.getReadCountsSince(Date.from(since)).mapNotNull { (mangaId, count) ->
            visibleManga(mangaId)?.let { "${it.title}: ${countText(MR.plurals.manga_num_chapters, count)}" }
        }
        val lines = (seen + read).ifEmpty { listOf(context.stringResource(TLMR.strings.discord_log_summary_empty)) }
        return post(
            title = context.stringResource(TLMR.strings.discord_log_summary_title),
            text = summaryText(lines) { context.stringResource(TLMR.strings.discord_log_summary_more, it) },
            coverUrl = null,
        )
    }

    private fun countText(plural: PluralsResource, count: Long): String =
        context.pluralStringResource(plural, count.toInt(), count)

    private fun enqueue(vararg events: DiscordLogEvent, sendEvent: suspend () -> Unit) {
        if (!preferences.discordLogEnabled().get() || preferences.discordLogWebhook().get().isBlank()) return
        if (events.none(::isChosen)) return
        pendingEvents.trySend(sendEvent)
    }

    private fun isChosen(event: DiscordLogEvent) = event.name in preferences.discordLogEvents().get()

    private suspend fun visibleAnime(animeId: Long): Anime? {
        val anime = getAnime.await(animeId) ?: return null
        // A season isn't filed in categories itself, it's in those of the anime it belongs to
        val categories = listOfNotNull(anime.id, anime.parentId).flatMap { getAnimeCategories.await(it) }
        val hidden = isHidden(categories) ||
            getAnimeIncognitoState.await(anime.source) ||
            animeSourceManager.get(anime.source).isNsfw(animeExtensionManager)
        return anime.takeUnless { hidden }
    }

    private suspend fun visibleManga(mangaId: Long): Manga? {
        val manga = getManga.await(mangaId) ?: return null
        val hidden = isHidden(getMangaCategories.await(manga.id)) ||
            getMangaIncognitoState.await(manga.source) ||
            mangaSourceManager.get(manga.source).isNsfw(mangaExtensionManager)
        return manga.takeUnless { hidden }
    }

    private fun isHidden(categories: List<Category>): Boolean {
        return preferences.discordRPCIncognito().get() ||
            categories.areHidden(preferences.discordRPCIncognitoCategories().get())
    }

    private suspend fun send(event: DiscordLogEvent, anime: Anime, episode: String = "") {
        if (isChosen(event)) post(anime.title, event.message(episode), anime.thumbnailUrl)
    }

    private suspend fun send(event: DiscordLogEvent, manga: Manga, chapter: String = "") {
        if (isChosen(event)) post(manga.title, event.message(chapter), manga.thumbnailUrl)
    }

    private suspend fun post(title: String, text: String, coverUrl: String?): Boolean {
        val url = discordWebhookUrl(preferences.discordLogWebhook().get()) ?: return false
        return webhook.send(url, discordMessage(title, text, coverUrl))
    }

    private fun DiscordLogEvent.message(item: String): String = when (this) {
        DiscordLogEvent.EPISODE_STARTED -> context.stringResource(TLMR.strings.discord_log_started_watching, item)
        DiscordLogEvent.EPISODE_SEEN -> context.stringResource(TLMR.strings.discord_log_watched, item)
        DiscordLogEvent.ANIME_FINISHED -> context.stringResource(TLMR.strings.discord_log_finished_anime)
        DiscordLogEvent.CHAPTER_STARTED -> context.stringResource(TLMR.strings.discord_log_started_reading, item)
        DiscordLogEvent.CHAPTER_READ -> context.stringResource(TLMR.strings.discord_log_read, item)
        DiscordLogEvent.MANGA_FINISHED -> context.stringResource(TLMR.strings.discord_log_finished_manga)
    }

    private fun Episode.label(): String {
        if (!isRecognizedNumber) return name
        return context.stringResource(TLMR.strings.discord_log_episode, formatEpisodeNumber(episodeNumber))
    }

    private fun Chapter.label(): String {
        if (!isRecognizedNumber) return name
        return context.stringResource(TLMR.strings.discord_log_chapter, formatChapterNumber(chapterNumber))
    }
}
