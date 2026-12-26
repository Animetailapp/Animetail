package eu.kanade.tachiyomi.ui.entries.anime.cast

import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.CastSessionState
import kotlinx.coroutines.flow.StateFlow

class AnimeCastController {

    val state: StateFlow<CastSessionState> = CastSessionManager.state

    fun enqueue(items: List<CastQueueItem>, replace: Boolean = false, autoPlay: Boolean = false) {
        CastSessionManager.enqueue(items = items, replace = replace, autoPlay = autoPlay)
    }

    fun playQueueIndex(index: Int, seekTo: Double = 0.0) {
        CastSessionManager.playQueueIndex(index = index, seekTo = seekTo)
    }

    fun stop() {
        CastSessionManager.stopPlayback()
    }
}
