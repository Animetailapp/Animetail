package tachiyomi.source.local.filter.manga

import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.source.model.Filter

/**
 * Pure JVM port of Android's `tachiyomi.source.local.filter.manga.MangaOrderBy`.
 */
sealed class MangaOrderBy(selection: Selection) : Filter.Sort(
    LocaleManager.trOrDefault("local_filter_order_by", "Order by"),
    arrayOf(
        LocaleManager.trOrDefault("title", "Title"),
        LocaleManager.trOrDefault("date", "Date"),
    ),
    selection,
) {
    class Popular : MangaOrderBy(Selection(0, true))
    class Latest : MangaOrderBy(Selection(1, false))
}
