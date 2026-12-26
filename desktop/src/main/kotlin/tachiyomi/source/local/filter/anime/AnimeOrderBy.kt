package tachiyomi.source.local.filter.anime

import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.animesource.model.AnimeFilter

/**
 * Pure JVM port of Android's `tachiyomi.source.local.filter.anime.AnimeOrderBy`.
 */
sealed class AnimeOrderBy(selection: Selection) : AnimeFilter.Sort(
    LocaleManager.trOrDefault("local_filter_order_by", "Order by"),
    arrayOf(
        LocaleManager.trOrDefault("title", "Title"),
        LocaleManager.trOrDefault("date", "Date"),
    ),
    selection,
) {
    class Popular : AnimeOrderBy(Selection(0, true))
    class Latest : AnimeOrderBy(Selection(1, false))
}
