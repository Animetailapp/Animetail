package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.moveEntriesFromLegacyDownloadStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/**
 * This class is used to persist active downloads across application restarts.
 */
@Inject
@SingleIn(AppScope::class)
class AnimeDownloadStore(
    context: Context,
    private val sourceManager: AnimeSourceManager,
    private val json: Json,
    private val getAnime: GetAnime,
    private val getEpisode: GetEpisode,
) {

    /**
     * Preference file where active downloads are stored.
     */
    private val preferences = context.getSharedPreferences("active_downloads_anime", Context.MODE_PRIVATE)

    init {
        preferences.moveEntriesFromLegacyDownloadStore(context) { deserialize(it) != null }
    }

    /**
     * Counter used to keep the queue order.
     */
    private var counter = 0

    /**
     * Adds a list of downloads to the store.
     *
     * @param downloads the list of downloads to add.
     */
    fun addAll(downloads: List<AnimeDownload>) {
        preferences.edit {
            downloads.forEach { putString(getKey(it), serialize(it)) }
        }
    }

    /**
     * Updates the stored failure, pause and picked video of [downloads], keeping their place in the queue. Downloads
     * that were removed from the store in the meantime aren't added back.
     */
    @Synchronized
    fun updateStates(downloads: List<AnimeDownload>) {
        preferences.edit {
            downloads.forEach { download ->
                val key = getKey(download)
                val stored = preferences.getString(key, null)?.let(::deserialize) ?: return@forEach
                val updated = stored.copy(
                    failure = download.failure,
                    paused = download.paused,
                    videoLabel = download.videoLabel,
                )
                putString(key, json.encodeToString(updated))
            }
        }
    }

    /**
     * Removes a download from the store.
     *
     * @param download the download to remove.
     */
    @Synchronized
    fun remove(download: AnimeDownload) {
        preferences.edit {
            remove(getKey(download))
        }
    }

    /**
     * Removes a list of downloads from the store.
     *
     * @param downloads the download to remove.
     */
    @Synchronized
    fun removeAll(downloads: List<AnimeDownload>) {
        preferences.edit {
            downloads.forEach { remove(getKey(it)) }
        }
    }

    /**
     * Removes all the downloads from the store.
     */
    fun clear() {
        preferences.edit {
            clear()
        }
    }

    /**
     * Replaces the stored downloads with [downloads], in their order, in a single edit so the
     * stored queue is never left empty in between.
     */
    fun replaceAll(downloads: List<AnimeDownload>) {
        preferences.edit {
            // An editor applies clear() before its puts, whatever their order
            clear()
            downloads.forEach { putString(getKey(it), serialize(it)) }
        }
    }

    /**
     * Returns the preference's key for the given download.
     *
     * @param download the download.
     */
    private fun getKey(download: AnimeDownload): String {
        return download.episode.id.toString()
    }

    /**
     * Returns the list of downloads to restore. Waits for the sources to load first, since downloads
     * whose source is not found are dropped.
     */
    suspend fun restore(): List<AnimeDownload> {
        sourceManager.isInitialized.first { it }

        val objs = preferences.all
            .mapNotNull { it.value as? String }
            .mapNotNull { deserialize(it) }
            .sortedBy { it.order }

        val downloads = mutableListOf<AnimeDownload>()
        if (objs.isNotEmpty()) {
            val cachedAnime = mutableMapOf<Long, Anime?>()
            for ((animeId, episodeId, _, automatic, failure, paused, videoLabel) in objs) {
                val anime = cachedAnime.getOrPut(animeId) {
                    getAnime.await(animeId)
                } ?: continue
                val source = sourceManager.get(anime.source) as? AnimeHttpSource ?: continue
                val episode = getEpisode.await(episodeId) ?: continue
                val download = AnimeDownload(source, anime, episode, automatic = automatic)
                download.paused = paused
                download.videoLabel = videoLabel
                failure?.let(download::fail)
                downloads.add(download)
            }
        }

        // Clear the store, downloads will be added again immediately.
        clear()
        return downloads
    }

    /**
     * Converts a download to a string.
     *
     * @param download the download to serialize.
     */
    private fun serialize(download: AnimeDownload): String {
        val obj = AnimeDownloadObject(
            animeId = download.anime.id,
            episodeId = download.episode.id,
            order = counter++,
            automatic = download.automatic,
            failure = download.failure,
            paused = download.paused,
            videoLabel = download.videoLabel,
        )
        return json.encodeToString(obj)
    }

    /**
     * Restore a download from a string.
     *
     * @param string the download as string.
     */
    private fun deserialize(string: String): AnimeDownloadObject? {
        return try {
            json.decodeFromString<AnimeDownloadObject>(string)
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Class used for download serialization
 *
 * @param animeId the id of the anime.
 * @param episodeId the id of the episode.
 * @param order the order of the download in the queue.
 * @param automatic whether the library update queued it, see [AnimeDownload.automatic].
 * @param failure why it failed, or null if it is still waiting to download.
 * @param paused whether the user paused it alone, see [AnimeDownload.paused].
 * @param videoLabel the video the user picked, if any, see [AnimeDownload.videoLabel].
 */
@Serializable
private data class AnimeDownloadObject(
    val animeId: Long,
    val episodeId: Long,
    val order: Int,
    val automatic: Boolean = false,
    val failure: AnimeDownload.Failure? = null,
    val paused: Boolean = false,
    val videoLabel: String? = null,
)
