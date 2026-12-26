package eu.kanade.tachiyomi.data.opdetect

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToLong

/**
 * Desktop coroutine job matching Android's `OpeningEndingDetectionJob`.
 * Analyses an anime's downloaded episodes with [EpisodeAudioReader] + [OpeningEndingDetection]
 * and stores detected segments in memory/cache keyed by `(episodeId, fileSize)`.
 */
class OpeningEndingDetectionJob(
    private val cacheRootDir: File,
    private val audioReader: EpisodeAudioReader = EpisodeAudioReader(cacheRootDir),
) {
    private val segmentsByEpisode = ConcurrentHashMap<Long, List<EpisodeSegment>>()

    fun getSegments(episodeId: Long, fileSize: Long? = null): List<EpisodeSegment> {
        val stored = segmentsByEpisode[episodeId].orEmpty()
        return if (fileSize != null && fileSize > 0L) {
            stored.filter { it.fileSize == fileSize }
        } else {
            stored
        }
    }

    /**
     * Analyses the provided `(episodeId, file)` list in episode order.
     * Requires at least 2 downloaded episodes to find shared openings/endings.
     */
    suspend fun detectForAnime(
        animeId: Long,
        episodes: List<Pair<Long, File>>,
    ): Map<Long, List<EpisodeSegment>> = withContext(Dispatchers.IO) {
        val valid = episodes.filter { it.second.exists() && it.second.isFile && it.second.length() > 0L }
        if (valid.size < 2) return@withContext emptyMap()

        val files = mutableMapOf<Long, Long>()
        val audio = valid.map { (epId, file) ->
            val size = file.length()
            files[epId] = size
            audioReader.read(animeId, epId, file)
        }
        audioReader.prune(animeId, files)

        val detected = withContext(Dispatchers.Default) {
            OpeningEndingDetection.detect(audio.map { it ?: EpisodeAudio(0.0, null, null) })
        }

        val now = System.currentTimeMillis()
        val result = linkedMapOf<Long, List<EpisodeSegment>>()
        valid.forEachIndexed { idx, (epId, _) ->
            val size = files[epId] ?: return@forEachIndexed
            if (audio[idx] == null) return@forEachIndexed
            val segs = detected[idx].map {
                EpisodeSegment(
                    episodeId = epId,
                    type = it.type,
                    source = EpisodeSegment.Source.Detected,
                    startMs = (it.startSeconds * 1000.0).roundToLong(),
                    endMs = (it.endSeconds * 1000.0).roundToLong(),
                    fileSize = size,
                    updatedAt = now,
                )
            }
            segmentsByEpisode[epId] = segs
            result[epId] = segs
        }
        result
    }
}
