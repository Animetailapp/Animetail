package eu.kanade.tachiyomi.ui.download.library.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A season is as secret as its parent entry, so [parentId] is checked too. */
internal fun isDownloadVisible(id: Long, secretIds: Set<Long>, parentId: Long? = null): Boolean =
    id !in secretIds && parentId !in secretIds

/**
 * Titles that may be shown. Nothing comes out until [secretIds] has emitted, so a secret entry never shows up while
 * the ids are still loading. [changes] only makes the result emit again.
 */
internal fun <T> visibleDownloads(
    titles: Flow<List<T>>,
    changes: Flow<*>,
    secretIds: Flow<Set<Long>>,
    id: (T) -> Long,
    parentId: (T) -> Long?,
): Flow<List<T>> = combine(titles, changes, secretIds) { all, _, secret ->
    all.filter { isDownloadVisible(id(it), secret, parentId(it)) }
}

/** Same as [visibleDownloads] for one title, which is null when it doesn't exist or can't be shown. */
internal fun <T> visibleDownload(
    title: Flow<T?>,
    changes: Flow<*>,
    secretIds: Flow<Set<Long>>,
    id: (T) -> Long,
    parentId: (T) -> Long?,
): Flow<T?> = combine(title, changes, secretIds) { entry, _, secret ->
    entry?.takeIf { isDownloadVisible(id(it), secret, parentId(it)) }
}
