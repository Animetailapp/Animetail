package eu.kanade.tachiyomi.data.connections.discord

import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.Category.Companion.UNCATEGORIZED_ID

/**
 * Whether an entry in these categories must not be named in Discord: one of them is secret, or the user chose to hide
 * it with [hiddenCategoryIds]. Entries without categories count as uncategorized.
 */
internal fun List<Category>.areHidden(hiddenCategoryIds: Set<String>): Boolean {
    if (isEmpty()) return UNCATEGORIZED_ID.toString() in hiddenCategoryIds
    return any { it.secret || it.id.toString() in hiddenCategoryIds }
}
