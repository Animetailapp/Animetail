package eu.kanade.presentation.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.manga.DownloadAction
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
    if (isManga) {
        DownloadDropdownMenu(
            modifier = modifier,
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            onDownloadClicked = { action ->
                val mapped = when (action) {
                    DownloadAction.NEXT_1_CHAPTER -> EntryDownloadAction.NEXT_1_ITEM
                    DownloadAction.NEXT_5_CHAPTERS -> EntryDownloadAction.NEXT_5_ITEMS
                    DownloadAction.NEXT_10_CHAPTERS -> EntryDownloadAction.NEXT_10_ITEMS
                    DownloadAction.NEXT_25_CHAPTERS -> EntryDownloadAction.NEXT_25_ITEMS
                    DownloadAction.UNREAD_CHAPTERS -> EntryDownloadAction.UNVIEWED_ITEMS
                    DownloadAction.BOOKMARKED_CHAPTERS -> EntryDownloadAction.BOOKMARKED_ITEMS
                }
                onDownloadClicked(mapped)
            },
        )
        return
    }

    val options = listOf(
        EntryDownloadAction.NEXT_1_ITEM to pluralStringResource(AYMR.plurals.download_amount_anime, 1, 1),
        EntryDownloadAction.NEXT_5_ITEMS to pluralStringResource(AYMR.plurals.download_amount_anime, 5, 5),
        EntryDownloadAction.NEXT_10_ITEMS to pluralStringResource(AYMR.plurals.download_amount_anime, 10, 10),
        EntryDownloadAction.NEXT_25_ITEMS to pluralStringResource(AYMR.plurals.download_amount_anime, 25, 25),
        EntryDownloadAction.UNVIEWED_ITEMS to stringResource(AYMR.strings.download_unseen),
    )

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
