package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import kotlinx.coroutines.flow.MutableStateFlow

/** Gets new links for a hoster of the list being played, unless that list is replaced meanwhile. */
class FreshLinkLoader(
    private val hosterList: MutableStateFlow<List<Hoster>>,
    private val stateWriter: HosterStateWriter,
) {

    /**
     * Extracts the hoster at [index] of [hosters] again and shows its new state. A hoster that came
     * with its videos is asked for again with [refetch] first.
     *
     * @param hosters the list the failed link belongs to. Take it when the failure happens: the
     * current list may already be another episode's by the time this runs.
     * @return the new state, or null if there is none or [hosters] is no longer the current list.
     */
    suspend fun reload(
        hosters: List<Hoster>,
        index: Int,
        refetch: suspend (Hoster) -> Hoster?,
        extract: suspend (Hoster) -> HosterState,
    ): HosterState? {
        if (!stateWriter.isCurrent(hosters)) return null
        val cachedHoster = hosters.getOrNull(index) ?: return null
        val hoster = if (cachedHoster.videoList != null) refetch(cachedHoster) ?: return null else cachedHoster
        val updatedHosters = hosterList.replaceHoster(hosters, index, hoster) ?: return null
        val refreshed = extract(hoster)
        return refreshed.takeIf { stateWriter.updateAt(updatedHosters, index, it) }
    }
}
