package tachiyomi.data.items.episode.segment

import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.items.episode.segment.repository.EpisodeSegmentRepository
import java.util.concurrent.ConcurrentHashMap

class EpisodeSegmentRepositoryImpl : EpisodeSegmentRepository {
    private val store = ConcurrentHashMap<Long, List<EpisodeSegment>>()

    override suspend fun getByEpisodeId(episodeId: Long): List<EpisodeSegment> =
        store[episodeId].orEmpty()

    override suspend fun replace(
        episodeId: Long,
        source: EpisodeSegment.Source,
        segments: List<EpisodeSegment>,
    ) {
        store.compute(episodeId) { _, existing ->
            existing.orEmpty().filterNot { it.source == source } + segments
        }
    }
}
