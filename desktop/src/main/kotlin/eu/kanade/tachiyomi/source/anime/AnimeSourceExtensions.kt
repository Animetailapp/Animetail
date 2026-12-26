package eu.kanade.tachiyomi.source.anime

import eu.kanade.tachiyomi.animesource.AnimeSource

fun AnimeSource.getNameForAnimeInfo(): String = name

fun AnimeSource.isLocalOrStub(): Boolean = id == 0L
