package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import kotlinx.coroutines.flow.MutableStateFlow

/** Gets new links for a hoster of the list being played, unless its episode or list is replaced meanwhile. */
class FreshLinkLoader(
    private val hosterList: MutableStateFlow<List<Hoster>>,
    private val stateWriter: HosterStateWriter,
    private val currentEpisodeId: () -> Long?,
) {

    /**
     * Extracts the hoster at [index] of [hosters] again and shows its new state. A hoster that came
     * with its videos is asked for again with [refetch] first.
     *
     * @param episodeId the episode the failed link belongs to. The current one changes before its list does.
     * @param hosters the list the failed link belongs to. Take it when the failure happens: the
     * current list may already be another episode's by the time this runs.
     * @return the new state, or null if there is none or [episodeId] or [hosters] is no longer the current one.
     */
    suspend fun reload(
        episodeId: Long?,
        hosters: List<Hoster>,
        index: Int,
        refetch: suspend (Hoster) -> Hoster?,
        extract: suspend (Hoster) -> HosterState,
    ): HosterState? {
        fun isCurrent() = currentEpisodeId() == episodeId && stateWriter.isCurrent(hosters)

        if (!isCurrent()) return null
        val cachedHoster = hosters.getOrNull(index) ?: return null
        val hoster = if (cachedHoster.videoList != null) refetch(cachedHoster) ?: return null else cachedHoster
        if (!isCurrent()) return null
        val updatedHosters = hosterList.replaceHoster(hosters, index, hoster) ?: return null
        val refreshed = extract(hoster)
        return refreshed.takeIf { currentEpisodeId() == episodeId && stateWriter.updateAt(updatedHosters, index, it) }
    }
}
