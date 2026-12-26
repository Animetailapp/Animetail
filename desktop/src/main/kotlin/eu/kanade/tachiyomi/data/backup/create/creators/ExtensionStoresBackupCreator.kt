package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupExtensionStore
import eu.kanade.tachiyomi.data.backup.models.backupExtensionStoreMapper
import mihon.domain.extension.model.ExtensionStore

class ExtensionStoresBackupCreator {
    fun invoke(stores: List<ExtensionStore>): List<BackupExtensionStore> {
        return stores
            .sortedBy { it.indexUrl }
            .map(backupExtensionStoreMapper)
    }
}
