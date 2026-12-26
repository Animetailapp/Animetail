package eu.kanade.tachiyomi.data.connections.discord.log

import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.episode.model.Episode

/** Whether nothing is left to watch once [seen] is, not counting other versions of episodes already seen. */
internal fun List<Episode>.areAllSeenAfter(seen: Episode): Boolean {
    val seenNumbers = filter { it.seen && it.isRecognizedNumber }.map { it.episodeNumber } + seen.episodeNumber
    return all { it.seen || it.id == seen.id || (it.isRecognizedNumber && it.episodeNumber in seenNumbers) }
}

/** Same as [areAllSeenAfter] for the chapters of a manga. */
internal fun List<Chapter>.areAllReadAfter(read: Chapter): Boolean {
    val readNumbers = filter { it.read && it.isRecognizedNumber }.map { it.chapterNumber } + read.chapterNumber
    return all { it.read || it.id == read.id || (it.isRecognizedNumber && it.chapterNumber in readNumbers) }
}
