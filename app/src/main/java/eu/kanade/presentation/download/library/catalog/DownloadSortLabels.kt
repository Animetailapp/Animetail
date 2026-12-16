package eu.kanade.presentation.download.library.catalog

import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

internal val DownloadSort.label: StringResource
    get() = when (this) {
        DownloadSort.Title -> MR.strings.action_sort_alpha
        DownloadSort.Recent -> TLMR.strings.downloads_sort_recent
        DownloadSort.Size -> TLMR.strings.downloads_sort_size
        DownloadSort.Count -> TLMR.strings.downloads_sort_count
    }
