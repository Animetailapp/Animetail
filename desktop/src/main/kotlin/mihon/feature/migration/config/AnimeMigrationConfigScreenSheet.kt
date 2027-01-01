package mihon.feature.migration.config

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.extensions.MigrationFlags
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.AdaptiveSheet
import tachiyomi.presentation.core.components.material.padding

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeMigrationConfigScreenSheet(
    flags: MigrationFlags,
    onFlagsChange: (MigrationFlags) -> Unit,
    onDismissRequest: () -> Unit,
    onStartMigration: (extraSearchQuery: String?) -> Unit,
    advancedOptions: MigrationAdvancedOptions = MigrationAdvancedOptions(),
    onAdvancedOptionsChange: ((MigrationAdvancedOptions) -> Unit)? = null,
) {
    var extraSearchQuery by rememberSaveable { mutableStateOf("") }
    var localAdvanced by rememberSaveable { mutableStateOf(advancedOptions) }
    val currentAdvanced = if (onAdvancedOptionsChange != null) advancedOptions else localAdvanced
    val updateAdvanced: (MigrationAdvancedOptions) -> Unit = onAdvancedOptionsChange ?: { localAdvanced = it }

    AdaptiveSheet(
        isTabletUi = true,
        enableImplicitDismiss = true,
        onDismissRequest = onDismissRequest,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = MaterialTheme.padding.medium),
            ) {
                Text(
                    text = stringRes("migrationConfigScreen.dataToMigrateHeader", "Data to migrate"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MaterialTheme.padding.extraSmall)
                        .padding(horizontal = MaterialTheme.padding.medium),
                )
                Spacer(modifier = Modifier.height(MaterialTheme.padding.extraSmall))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MaterialTheme.padding.medium)
                        .padding(bottom = MaterialTheme.padding.extraSmall),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    MigrationFlagChip(
                        label = stringRes("episodes", "Episodes"),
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
                HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.padding.extraSmall))
                OutlinedTextField(
                    value = extraSearchQuery,
                    onValueChange = { extraSearchQuery = it },
                    label = {
                        Text(
                            stringRes(
                                "migrationConfigScreen.additionalSearchQueryLabel",
                                "Additional keywords (optional)",
                            ),
                        )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MaterialTheme.padding.medium,
                            vertical = MaterialTheme.padding.extraSmall,
                        ),
                )
                MigrationAdvancedOptionsSection(
                    options = currentAdvanced,
                    onOptionsChange = updateAdvanced,
                )
            }
            HorizontalDivider()
            Button(
                onClick = {
                    val cleanedExtraSearchQuery = extraSearchQuery.trim().ifBlank { null }
                    onStartMigration(cleanedExtraSearchQuery)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
            ) {
                Text(text = stringRes("migrationConfigScreen.continueButtonText", "Continue"))
            }
        }
    }
}

@Composable
internal fun MigrationFlagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                )
            }
        },
    )
}

@Composable
internal fun MigrationSheetSwitchItem(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        },
        supportingContent = subtitle?.let { { Text(text = subtitle) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(text = title) },
    )
}

data class MigrationAdvancedOptions(
    val hideUnmatched: Boolean = false,
    val hideWithoutUpdates: Boolean = false,
    val deepSearchMode: Boolean = false,
    val prioritizeByChapters: Boolean = false,
) : java.io.Serializable

@Composable
internal fun MigrationAdvancedOptionsSection(
    options: MigrationAdvancedOptions,
    onOptionsChange: (MigrationAdvancedOptions) -> Unit,
) {
    HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.padding.extraSmall))
    MigrationSheetSwitchItem(
        title = stringRes("migrationConfigScreen.hideUnmatchedTitle", "Hide entries without a match"),
        subtitle = null,
        checked = options.hideUnmatched,
        onClick = { onOptionsChange(options.copy(hideUnmatched = !options.hideUnmatched)) },
    )
    MigrationSheetSwitchItem(
        title = stringRes("migrationConfigScreen.hideWithoutUpdatesTitle", "Hide entries without newer updates"),
        subtitle = stringRes(
            "migrationConfigScreen.hideWithoutUpdatesSubtitle",
            "Only show entry if the match has additional updates",
        ),
        checked = options.hideWithoutUpdates,
        onClick = { onOptionsChange(options.copy(hideWithoutUpdates = !options.hideWithoutUpdates)) },
    )
    HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.padding.extraSmall))
    Text(
        text = stringRes(
            "migrationConfigScreen.enhancedOptionsWarning",
            "These options are slow and dangerous and may lead to restrictions from sources",
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = MaterialTheme.padding.medium,
                vertical = MaterialTheme.padding.extraSmall,
            ),
    )
    MigrationSheetSwitchItem(
        title = stringRes("migrationConfigScreen.deepSearchModeTitle", "Advanced search mode"),
        subtitle = stringRes(
            "migrationConfigScreen.deepSearchModeSubtitle",
            "Breaks down the title into keywords for a wider search",
        ),
        checked = options.deepSearchMode,
        onClick = { onOptionsChange(options.copy(deepSearchMode = !options.deepSearchMode)) },
    )
    MigrationSheetSwitchItem(
        title = stringRes("migrationConfigScreen.prioritizeByChaptersTitle", "Match based on update count"),
        subtitle = stringRes(
            "migrationConfigScreen.prioritizeByChaptersSubtitle",
            "If enabled, chooses the match furthest ahead. Otherwise, picks the first match by source priority.",
        ),
        checked = options.prioritizeByChapters,
        onClick = { onOptionsChange(options.copy(prioritizeByChapters = !options.prioritizeByChapters)) },
    )
}
