package eu.kanade.presentation.download.library.title

import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

/** What the screen of a title can do with its downloaded items. */
internal class DownloadItemActions(
    /** Opens the item; `external` picks the player (true: external, false: internal) or follows the setting if null. */
    val onOpen: (DownloadedItem, Boolean?) -> Unit,
    val onCast: ((DownloadedItem) -> Unit)?,
    val onCastAll: (() -> Unit)?,
    val onToggleFinished: (DownloadedItem) -> Unit,
    val onToggleBookmark: (DownloadedItem) -> Unit,
    val onToggleSelection: (Long) -> Unit,
    val onOpenTitle: () -> Unit,
    val onDelete: (Set<Long>) -> Unit,
    /** For converted episodes whose original was kept: deletes the other video. */
    val onKeepVideo: (Set<Long>, KeptVideo) -> Unit,
)
