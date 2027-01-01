package eu.kanade.presentation.more.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.material.padding

internal class PermissionStep : OnboardingStep {
    override val isComplete: Boolean = true

    @Composable
    override fun Content() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = stringRes("onboarding_permission_action_grant", "Permissions"),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringRes(
                    "onboarding_permission_notifications_description",
                    "Desktop notifications and local storage access are enabled automatically.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
