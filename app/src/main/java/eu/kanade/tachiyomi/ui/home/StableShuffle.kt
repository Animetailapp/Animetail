package eu.kanade.tachiyomi.ui.home

import eu.kanade.presentation.home.HomeItemData
import kotlin.random.Random

/**
 * Shuffles by [seed] in an order each item keeps when others come or go, so building the home sections again
 * with the same content gives the same state and nothing on screen changes.
 */
internal fun List<HomeItemData>.shuffledBy(seed: Int): List<HomeItemData> =
    map { it to Random(31 * (31 * seed + it.mediaType.ordinal) + it.title.hashCode()).nextInt() }
        .sortedBy { (_, order) -> order }
        .map { (item, _) -> item }
