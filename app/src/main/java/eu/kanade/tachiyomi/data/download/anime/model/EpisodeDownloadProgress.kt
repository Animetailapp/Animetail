package eu.kanade.tachiyomi.data.download.anime.model

/** What an episode's download indicator shows: how much is downloaded or, once it is, converted. */
data class EpisodeDownloadProgress(val percent: Int = 0, val isConverting: Boolean = false)

val AnimeDownload.episodeProgress: EpisodeDownloadProgress
    get() = conversion?.let { EpisodeDownloadProgress((it * 100).toInt(), isConverting = true) }
        ?: EpisodeDownloadProgress(progress)
