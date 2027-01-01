package eu.kanade.tachiyomi.ui.library

import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaEntry

/**
 * Desktop port of Android `SecretCategoryFilter` (`SecretCategories.kt`):
 * excludes entries belonging to locked secret categories from Library, Updates, History, and Home.
 */
object SecretCategoryFilter {
    fun filterVisibleCategories(
        allCategories: List<CategoryItem>,
        secretCategoryIds: Set<Long>,
        unlocked: Boolean,
        showHidden: Boolean,
    ): List<CategoryItem> = allCategories.filter { cat ->
        when {
            cat.id in secretCategoryIds -> unlocked
            cat.hidden -> showHidden
            else -> true
        }
    }

    fun withoutSecretEntries(
        entries: List<MediaEntry>,
        secretCategoryIds: Set<Long>,
        unlocked: Boolean,
    ): List<MediaEntry> {
        if (unlocked || secretCategoryIds.isEmpty()) return entries
        return entries.filterNot { entry -> entry.categoryIds.any { it in secretCategoryIds } }
    }
}
