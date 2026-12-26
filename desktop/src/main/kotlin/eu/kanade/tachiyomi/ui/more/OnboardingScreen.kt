package eu.kanade.tachiyomi.ui.more

import androidx.compose.runtime.Composable
import eu.kanade.presentation.more.onboarding.OnboardingScreen as OnboardingPresentationScreen
import eu.kanade.presentation.more.onboarding.OnboardingStep

internal class OnboardingScreen(
    private val steps: List<OnboardingStep> = emptyList(),
    private val onComplete: () -> Unit,
    private val onRestoreBackup: (() -> Unit)? = null,
) {
    @Composable
    fun Content() {
        OnboardingPresentationScreen(
            steps = steps,
            onComplete = onComplete,
            onRestoreBackup = onRestoreBackup,
        )
    }
}
