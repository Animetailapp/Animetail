package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.backupCategoryMapper
import tachiyomi.domain.category.model.Category

class AnimeCategoriesBackupCreator {
    fun invoke(categories: List<Category>): List<BackupCategory> {
        return categories
            .filterNot { it.isSystemCategory }
            .sortedBy { it.order }
            .map(backupCategoryMapper)
    }
}
