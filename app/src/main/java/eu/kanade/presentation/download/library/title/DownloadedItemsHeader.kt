package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadsFilterControl
import eu.kanade.presentation.download.library.components.DownloadsFilterOption
import eu.kanade.presentation.download.library.components.DownloadsSectionHeader
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadDetailContent
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemFilter
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemOrder
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedItemsHeader(
    anime: Boolean,
    count: Int,
    total: Int,
    filter: DownloadedItemFilter,
    order: DownloadedItemOrder,
    preferredColumns: Int,
    visibleColumns: Int,
    maxColumns: Int,
    onFilter: (DownloadedItemFilter) -> Unit,
    onOrder: (DownloadedItemOrder) -> Unit,
    onLayout: (Int) -> Unit,
    overlay: Boolean,
    onOverlay: () -> Unit,
    onReset: () -> Unit,
) {
    val texts = downloadedItemTexts(anime)
    val filterActive = filter != DownloadedItemFilter.All
    val orderActive = order != DownloadedItemOrder.Source
    val countLabel = if (filterActive) {
        stringResource(TLMR.strings.downloads_showing_items, count, downloadCountText(anime, total))
    } else {
        downloadCountText(anime, count)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DownloadsSectionHeader(
            title = stringResource(texts.itemsHeading),
            count = countLabel,
            onReset = onReset.takeIf { orderActive || (filterActive && count > 0) },
            modifier = Modifier.downloadDetailContent().padding(top = 24.dp, bottom = 12.dp),
            controlsPerRow = 3,
        ) {
            DownloadsFilterControl(
                label = stringResource(if (filterActive) filter.label(texts) else TLMR.strings.downloads_item_status),
                icon = Icons.Outlined.FilterList,
                active = filterActive,
                compact = anime,
            ) { close ->
                DownloadedItemFilter.entries.forEach { option ->
                    DownloadsFilterOption(stringResource(option.label(texts)), close, option == filter) {
                        onFilter(option)
                    }
                }
            }
            DownloadsFilterControl(
                label = stringResource(if (orderActive) order.label else MR.strings.action_sort),
                icon = Icons.AutoMirrored.Outlined.Sort,
                active = orderActive,
                compact = anime,
            ) { close ->
                DownloadedItemOrder.entries.forEach { option ->
                    DownloadsFilterOption(stringResource(option.label), close, option == order) {
                        onOrder(option)
                    }
                }
            }
            DownloadsFilterControl(
                label = stringResource(texts.viewLabel),
                icon = if (preferredColumns > 0) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                active = false,
                compact = true,
            ) { close ->
                DownloadsFilterOption(
                    stringResource(MR.strings.action_display_list),
                    close,
                    selected = preferredColumns == 0,
                ) { onLayout(0) }
                for (columns in 1..maxColumns) {
                    DownloadsFilterOption(
                        stringResource(texts.itemsPerRow, columns),
                        close,
                        selected = preferredColumns > 0 && visibleColumns == columns,
                    ) { onLayout(columns) }
                }
                if (preferredColumns > 0) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    DownloadsFilterOption(
                        stringResource(TLMR.strings.downloads_episode_card_overlay),
                        close,
                        selected = overlay,
                        onClick = onOverlay,
                    )
                }
            }
        }
    }
}
