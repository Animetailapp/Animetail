package eu.kanade.presentation.more.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.material.padding

internal class StorageStep(
    private val currentPath: String,
    private val onPickDirectory: () -> Unit,
) : OnboardingStep {
    override val isComplete: Boolean
        get() = currentPath.isNotBlank()

    @Composable
    override fun Content() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = stringRes("onboarding_storage_action_select", "Select a folder"),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = currentPath.ifBlank { stringRes("none", "None") },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onPickDirectory,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringRes("onboarding_storage_action_select", "Select a folder"))
            }
        }
    }
}
