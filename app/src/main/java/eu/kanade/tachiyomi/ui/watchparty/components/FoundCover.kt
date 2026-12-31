package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.episode.PartyCovers
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.ui.watchparty.room.VideoCover
import mihon.app.di.appGraph
import tachiyomi.domain.entries.anime.model.AnimeCover

/** The cover of what someone else named. Without a picture until this device finds it, or when it doesn't. */
@Composable
internal fun FoundCover(
    anime: PlannedAnime,
    width: Dp = 52.dp,
) = VideoCover(rememberFoundCover(anime).cover, width = width)

@Composable
internal fun rememberFoundCover(anime: PlannedAnime?): CoverSearch {
    val context = LocalContext.current
    val covers = remember { context.appGraph.partyCovers }
    val search by produceState(anime.searchIn(covers), anime) {
        val known = anime.searchIn(covers)
        // The last one stays meanwhile, as it's often the same one.
        value = if (known.isSearching) CoverSearch(value.cover, isSearching = true) else known
        if (anime != null && known.isSearching) value = CoverSearch(covers.find(anime), isSearching = false)
    }
    return search
}

/** @param isSearching whether [cover] may still arrive. */
internal data class CoverSearch(val cover: AnimeCover?, val isSearching: Boolean)

private fun PlannedAnime?.searchIn(covers: PartyCovers): CoverSearch {
    val known = this?.let(covers::known)
    return CoverSearch(known, isSearching = this != null && known == null)
}
