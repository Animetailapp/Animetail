package eu.kanade.tachiyomi.util

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry

fun MediaEntry.hasCustomMangaCover(): Boolean = !customCoverPath.isNullOrBlank()

fun List<ChapterItem>.nextUnreadChapter(): ChapterItem? = firstOrNull { !it.read }
