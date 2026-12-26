package eu.kanade.domain.source.manga.model

import tachiyomi.domain.source.manga.model.Source

val Source.displayName: String
    get() = visualName
