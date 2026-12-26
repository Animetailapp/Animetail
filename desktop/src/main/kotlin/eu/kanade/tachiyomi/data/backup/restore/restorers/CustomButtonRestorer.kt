package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupCustomButtons
import tachiyomi.domain.custombuttons.model.CustomButton

class CustomButtonRestorer {
    fun restore(
        backupButtons: List<BackupCustomButtons>,
        existingButtons: List<CustomButton>,
        onInsert: (BackupCustomButtons) -> Unit,
    ): Int {
        val existingNames = existingButtons.map { it.name.lowercase() }.toMutableSet()
        var inserted = 0
        for (btn in backupButtons) {
            if (existingNames.add(btn.name.lowercase())) {
                onInsert(btn)
                inserted++
            }
        }
        return inserted
    }
}
