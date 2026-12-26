package eu.kanade.tachiyomi.util

import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry

fun MediaEntry.hasCustomAnimeCover(): Boolean = !customCoverPath.isNullOrBlank()

fun MediaEntry.hasCustomAnimeBackground(): Boolean = !customBackgroundPath.isNullOrBlank()

fun List<EpisodeItem>.nextUnseenEpisode(): EpisodeItem? = firstOrNull { !it.seen }
