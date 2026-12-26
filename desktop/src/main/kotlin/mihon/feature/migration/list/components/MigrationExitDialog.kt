package mihon.feature.migration.list.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

@Composable
fun MigrationExitDialog(
    onDismissRequest: () -> Unit,
    exitMigration: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringRes("migrationListScreen.exitDialogTitle", "Stop migrating?"))
        },
        confirmButton = {
            TextButton(onClick = exitMigration) {
                Text(text = stringRes("migrationListScreen.exitDialog.stopLabel", "Stop"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("migrationListScreen.exitDialog.cancelLabel", "Cancel"))
            }
        },
    )
}
