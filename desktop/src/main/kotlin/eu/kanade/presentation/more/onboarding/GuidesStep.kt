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

internal class GuidesStep(
    private val onOpenAnimeGuide: () -> Unit,
    private val onOpenMangaGuide: () -> Unit,
) : OnboardingStep {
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
                text = stringRes(
                    "onboarding_guides_new_user",
                    "New to %s? We recommend checking out the getting started guide.",
                ).format("Animetail"),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onOpenAnimeGuide,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringRes("getting_started_guide", "Getting started guide"))
            }
            Button(
                onClick = onOpenMangaGuide,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringRes("label_help", "Help"))
            }
        }
    }
}
