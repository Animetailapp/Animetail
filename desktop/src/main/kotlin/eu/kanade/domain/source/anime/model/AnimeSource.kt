package eu.kanade.domain.source.anime.model

import tachiyomi.domain.source.anime.model.AnimeSource

val AnimeSource.displayName: String
    get() = visualName
