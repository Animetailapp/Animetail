package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import tachiyomi.domain.category.model.Category

class AnimeCategoriesRestorer {
    fun mergeCategories(
        backupCategories: List<BackupCategory>,
        existingCategories: List<Category>,
        onInsert: (BackupCategory) -> Long,
    ): Map<Long, Long> {
        val byName = existingCategories.associateBy { it.name.lowercase() }.toMutableMap()
        return buildMap {
            for (backup in backupCategories) {
                val existing = byName[backup.name.lowercase()]
                val resolvedId = existing?.id ?: onInsert(backup)
                put(backup.id, resolvedId)
                put(backup.order, resolvedId)
            }
        }
    }
}
