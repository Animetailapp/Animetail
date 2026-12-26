package eu.kanade.presentation.download.library.title

/** What the screen of a title can do with its downloaded items. */
class DownloadItemActions(
    val onOpen: (DownloadedItem, Boolean?) -> Unit,
    val onCast: ((DownloadedItem) -> Unit)? = null,
    val onCastAll: (() -> Unit)? = null,
    val onToggleFinished: (DownloadedItem) -> Unit = {},
    val onToggleBookmark: (DownloadedItem) -> Unit = {},
    val onToggleSelection: (Long) -> Unit = {},
    val onOpenTitle: () -> Unit = {},
    val onDelete: (Set<Long>) -> Unit = {},
)
