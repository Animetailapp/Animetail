package tachiyomi.source.local

import com.animetail.desktop.data.MediaEntry
import tachiyomi.source.local.entries.manga.LocalMangaSource

typealias LocalSource = LocalMangaSource

fun MediaEntry.isLocal(): Boolean = sourceId == LocalMangaSource.ID
