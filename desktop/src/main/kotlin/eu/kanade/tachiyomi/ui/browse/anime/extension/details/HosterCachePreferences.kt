package eu.kanade.tachiyomi.ui.browse.anime.extension.details

import com.animetail.desktop.extensions.HosterCache

class HosterCachePreferences(private val hosterCache: HosterCache) {

    fun clearAll() {
        hosterCache.clearAll()
    }
}
