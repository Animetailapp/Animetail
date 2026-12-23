package eu.kanade.tachiyomi.animesource.model

/**
 * A row a source adds to its home screen, next to Latest and Browse.
 *
 * @param name the title of the row, already in the user's language.
 * @param filters a list obtained from the source's own `getFilterList()`, with the state that yields the anime
 * of the row. Browse restores it by serialization against that list, so its structure must not change.
 */
class AnimeHomeSection(
    val name: String,
    val filters: AnimeFilterList,
)
