package mihon.feature.migration.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.extensions.MigrationFlags
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.material.padding

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MangaMigrationConfigScreen(
    flags: MigrationFlags,
    onFlagsChange: (MigrationFlags) -> Unit,
    onStartMigration: (extraSearchQuery: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var extraSearchQuery by rememberSaveable { mutableStateOf("") }
    var advancedOptions by rememberSaveable { mutableStateOf(MigrationAdvancedOptions()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Text(
            text = stringRes("migrationConfigScreen.dataToMigrateHeader", "Data to migrate"),
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            MigrationFlagChip(
                label = stringRes("chapters", "Chapters"),
                selected = flags.copyProgress,
                onClick = { onFlagsChange(flags.copy(copyProgress = !flags.copyProgress)) },
            )
            MigrationFlagChip(
                label = stringRes("categories", "Categories"),
                selected = flags.copyCategories,
                onClick = { onFlagsChange(flags.copy(copyCategories = !flags.copyCategories)) },
            )
            MigrationFlagChip(
                label = stringRes("custom_cover", "Custom cover"),
                selected = flags.copyCustomCover,
                onClick = { onFlagsChange(flags.copy(copyCustomCover = !flags.copyCustomCover)) },
            )
            MigrationFlagChip(
                label = stringRes("action_notes", "Notes"),
                selected = flags.copyNotes,
                onClick = { onFlagsChange(flags.copy(copyNotes = !flags.copyNotes)) },
            )
        }
        MigrationSheetSwitchItem(
            title = stringRes(
                "migrationConfigScreen.removeDownloadsTitle",
                "Delete downloads of current entry after migration",
            ),
            subtitle = null,
            checked = flags.removeOriginal,
            onClick = { onFlagsChange(flags.copy(removeOriginal = !flags.removeOriginal)) },
        )
        HorizontalDivider()
        OutlinedTextField(
            value = extraSearchQuery,
            onValueChange = { extraSearchQuery = it },
            label = {
                Text(stringRes("migrationConfigScreen.additionalSearchQueryLabel", "Additional keywords (optional)"))
            },
            supportingText = {
                Text(
                    stringRes(
                        "migrationConfigScreen.additionalSearchQuerySupportingText",
                        "Helps narrow down results by adding extra keywords",
                    ),
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        MigrationAdvancedOptionsSection(
            options = advancedOptions,
            onOptionsChange = { advancedOptions = it },
        )
        Button(
            onClick = { onStartMigration(extraSearchQuery.trim().ifBlank { null }) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringRes("migrationConfigScreen.continueButtonText", "Continue"))
        }
    }
}
