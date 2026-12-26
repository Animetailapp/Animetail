package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupExtensionStore
import mihon.domain.extension.model.ExtensionStore

class ExtensionStoreRestorer {
    fun restore(
        backupStores: List<BackupExtensionStore>,
        existingStores: List<ExtensionStore>,
        onInsert: (BackupExtensionStore) -> Unit,
    ): Int {
        val existingUrls = existingStores.map { it.indexUrl.trimEnd('/') }.toMutableSet()
        var inserted = 0
        for (store in backupStores) {
            val normalized = store.indexUrl.trimEnd('/')
            if (normalized.isNotBlank() && existingUrls.add(normalized)) {
                onInsert(store)
                inserted++
            }
        }
        return inserted
    }
}
