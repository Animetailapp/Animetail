package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupCustomButtons
import eu.kanade.tachiyomi.data.backup.models.backupCustomButtonsMapper
import tachiyomi.domain.custombuttons.model.CustomButton

class CustomButtonBackupCreator {
    fun invoke(buttons: List<CustomButton>): List<BackupCustomButtons> {
        return buttons
            .sortedBy { it.sortIndex }
            .map(backupCustomButtonsMapper)
    }
}
