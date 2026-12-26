package mihon.feature.migration.list.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes

@Composable
fun MigrationEntryDialog(
    onDismissRequest: () -> Unit,
    copy: Boolean,
    totalCount: Int,
    skippedCount: Int,
    onMigrate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = pluralRes(
                    if (copy) {
                        "migrationListScreen.migrateDialog.copyTitle"
                    } else {
                        "migrationListScreen.migrateDialog.migrateTitle"
                    },
                    totalCount,
                    totalCount,
                ),
            )
        },
        text = {
            if (skippedCount > 0) {
                Text(
                    text = pluralRes(
                        "migrationListScreen.migrateDialog.skipText",
                        skippedCount,
                        skippedCount,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onMigrate) {
                Text(
                    text = if (copy) {
                        stringRes("migrationListScreen.migrateDialog.copyLabel", "Copy")
                    } else {
                        stringRes("migrationListScreen.migrateDialog.migrateLabel", "Migrate")
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("migrationListScreen.migrateDialog.cancelLabel", "Cancel"))
            }
        },
    )
}
