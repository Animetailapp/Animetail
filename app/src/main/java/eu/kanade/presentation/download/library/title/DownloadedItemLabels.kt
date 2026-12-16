package eu.kanade.presentation.download.library.title

import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.download.library.components.DownloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemFilter
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemOrder
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

internal val DownloadedItemOrder.label: StringResource
    get() = when (this) {
        DownloadedItemOrder.Source -> TLMR.strings.downloads_order_original
        DownloadedItemOrder.NumberAscending -> TLMR.strings.downloads_order_number_ascending
        DownloadedItemOrder.NumberDescending -> TLMR.strings.downloads_order_number_descending
        DownloadedItemOrder.Modified -> TLMR.strings.downloads_order_modified
        DownloadedItemOrder.Size -> TLMR.strings.downloads_sort_size
    }

internal fun DownloadedItemFilter.label(texts: DownloadedItemTexts): StringResource = when (this) {
    DownloadedItemFilter.All -> MR.strings.all
    DownloadedItemFilter.Unfinished -> texts.unfinished
    DownloadedItemFilter.Started -> TLMR.strings.downloads_filter_in_progress
    DownloadedItemFilter.Finished -> texts.finished
    DownloadedItemFilter.Bookmarked -> MR.strings.action_filter_bookmarked
}
