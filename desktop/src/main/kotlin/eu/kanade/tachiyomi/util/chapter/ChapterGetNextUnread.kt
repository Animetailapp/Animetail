package eu.kanade.tachiyomi.util.chapter

import com.animetail.desktop.data.ChapterItem

fun List<ChapterItem>.getNextUnread(sortDescending: Boolean = false): ChapterItem? =
    if (sortDescending) findLast { !it.read } else find { !it.read }
