package eu.kanade.presentation.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

enum class EntryDownloadAction {
    NEXT_1_ITEM,
    NEXT_5_ITEMS,
    NEXT_10_ITEMS,
    NEXT_25_ITEMS,
    UNVIEWED_ITEMS,
    BOOKMARKED_ITEMS,
}

@Composable
fun EntryDownloadDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onDownloadClicked: (EntryDownloadAction) -> Unit,
    isManga: Boolean,
    modifier: Modifier = Modifier,
) {
    val downloadAmount = if (isManga) MR.plurals.download_amount else AYMR.plurals.download_amount_anime
    val downloadUnviewed = if (isManga) MR.strings.download_unread else AYMR.strings.download_unseen
    val options = buildList {
        add(EntryDownloadAction.NEXT_1_ITEM to pluralStringResource(downloadAmount, 1, 1))
        add(EntryDownloadAction.NEXT_5_ITEMS to pluralStringResource(downloadAmount, 5, 5))
        add(EntryDownloadAction.NEXT_10_ITEMS to pluralStringResource(downloadAmount, 10, 10))
        add(EntryDownloadAction.NEXT_25_ITEMS to pluralStringResource(downloadAmount, 25, 25))
        add(EntryDownloadAction.UNVIEWED_ITEMS to stringResource(downloadUnviewed))
        if (isManga) {
            add(EntryDownloadAction.BOOKMARKED_ITEMS to stringResource(MR.strings.download_bookmarked))
        }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        options.forEach { (downloadAction, label) ->
            DropdownMenuItem(
                text = { Text(text = label) },
                onClick = {
                    onDownloadClicked(downloadAction)
                    onDismissRequest()
                },
            )
        }
    }
}
