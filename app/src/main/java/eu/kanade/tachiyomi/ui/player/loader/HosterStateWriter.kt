package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Writes [hosterState] on behalf of work started for a specific hoster list.
 *
 * Extractions outlive the episode they were launched for. A write made for any list other than the
 * current [hosterList] is dropped, so it can't land in the states of the episode that replaced it.
 */
class HosterStateWriter(
    private val hosterList: StateFlow<List<Hoster>>,
    private val hosterState: MutableStateFlow<List<HosterState>>,
) {

    fun isCurrent(hosters: List<Hoster>): Boolean = hosterList.value === hosters

    /** @return false if [hosters] is no longer the current list. */
    fun updateAt(hosters: List<Hoster>, index: Int, state: HosterState): Boolean = updateFor(hosters) { states ->
        if (index in states.indices) states.toMutableList().apply { this[index] = state } else states
    }

    /** @return false if [hosters] is no longer the current list. */
    fun replace(hosters: List<Hoster>, states: List<HosterState>): Boolean = updateFor(hosters) { _ -> states }

    // The list is compared inside the update: a write that races with the next episode's states is
    // retried by the flow and sees the new list.
    private fun updateFor(hosters: List<Hoster>, transform: (List<HosterState>) -> List<HosterState>): Boolean {
        var applied = false
        hosterState.update { states ->
            applied = isCurrent(hosters)
            if (applied) transform(states) else states
        }
        return applied
    }
}
