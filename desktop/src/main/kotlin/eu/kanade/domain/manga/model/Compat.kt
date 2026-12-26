package eu.kanade.domain.manga.model

import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.domain.entries.manga.model.Manga

fun Manga.readingModeOrDefault(): ReadingMode =
    ReadingMode.fromPreference(viewerFlags.toInt())

fun Manga.orientationOrDefault(): ReaderOrientation =
    ReaderOrientation.fromPreference(viewerFlags.toInt())
