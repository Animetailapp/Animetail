package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadsFilterControl
import eu.kanade.presentation.download.library.components.DownloadsFilterMenuHeading
import eu.kanade.presentation.download.library.components.DownloadsFilterOption
import eu.kanade.presentation.download.library.components.DownloadsSectionHeader
import eu.kanade.presentation.download.library.components.downloadTitleCountText
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The "Downloaded titles" heading with the library, source and sort controls. */
@Composable
internal fun DownloadedTitlesHeader(
    shownCount: Int,
    titleCount: Int,
    filtered: Boolean,
    membership: Boolean?,
    sources: List<DownloadedTitle>,
    selectedSource: DownloadedTitle?,
    sort: DownloadSort,
    onMembership: (Boolean?) -> Unit,
    onSource: (Long?) -> Unit,
    onSort: (DownloadSort) -> Unit,
    onReset: (() -> Unit)?,
) {
    val count = if (filtered) {
        stringResource(TLMR.strings.downloads_showing_titles, shownCount, titleCount)
    } else {
        downloadTitleCountText(titleCount)
    }
    DownloadsSectionHeader(
        title = stringResource(TLMR.strings.downloads_your_library),
        count = count,
        onReset = onReset,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp),
    ) {
        val membershipLabel = when (membership) {
            true -> stringResource(TLMR.strings.downloads_in_library)
            false -> stringResource(TLMR.strings.downloads_outside_library)
            null -> null
        }
        val appliedFilters = listOfNotNull(membershipLabel, selectedSource?.sourceName)
        DownloadsFilterControl(
            label = if (appliedFilters.isEmpty()) {
                stringResource(MR.strings.action_filter)
            } else {
                appliedFilters.joinToString(" · ")
            },
            active = appliedFilters.isNotEmpty(),
            icon = Icons.Outlined.FilterList,
        ) { close ->
            DownloadsFilterMenuHeading(stringResource(MR.strings.label_library))
            DownloadsFilterOption(
                stringResource(TLMR.strings.downloads_all_titles),
                close,
                selected = membership == null,
            ) { onMembership(null) }
            DownloadsFilterOption(
                stringResource(TLMR.strings.downloads_in_library),
                close,
                selected = membership == true,
            ) { onMembership(true) }
            DownloadsFilterOption(
                stringResource(TLMR.strings.downloads_outside_library),
                close,
                selected = membership == false,
            ) { onMembership(false) }
            if (sources.size > 1 || selectedSource != null) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                DownloadsFilterMenuHeading(stringResource(MR.strings.label_sources))
                DownloadsFilterOption(
                    stringResource(TLMR.strings.downloads_all_sources),
                    close,
                    selected = selectedSource == null,
                ) { onSource(null) }
                sources.forEach { title ->
                    DownloadsFilterOption(
                        title.sourceName,
                        close,
                        selected = selectedSource?.sourceId == title.sourceId,
                    ) { onSource(title.sourceId) }
                }
            }
        }
        DownloadsFilterControl(
            label = stringResource(if (sort == DownloadSort.Title) MR.strings.action_sort else sort.label),
            active = sort != DownloadSort.Title,
            icon = Icons.AutoMirrored.Outlined.Sort,
        ) { close ->
            DownloadSort.entries.forEach { choice ->
                DownloadsFilterOption(
                    stringResource(choice.label),
                    close,
                    selected = sort == choice,
                ) { onSort(choice) }
            }
        }
    }
}
