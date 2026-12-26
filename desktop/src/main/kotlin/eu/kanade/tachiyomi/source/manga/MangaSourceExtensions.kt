package eu.kanade.tachiyomi.source.manga

import eu.kanade.tachiyomi.source.Source

fun Source.getNameForMangaInfo(): String = name

fun Source.isLocalOrStub(): Boolean = id == 0L
