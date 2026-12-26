package eu.kanade.presentation.more.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.material.padding

@Composable
internal fun OnboardingScreen(
    steps: List<OnboardingStep>,
    onComplete: () -> Unit,
    onRestoreBackup: (() -> Unit)? = null,
) {
    var currentStepIndex by remember(steps) { mutableIntStateOf(0) }
    val safeIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)
    val isLastStep = safeIndex >= steps.lastIndex

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MaterialTheme.padding.medium),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                if (steps.size > 1) {
                    LinearProgressIndicator(
                        progress = { (safeIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Button(
                    enabled = currentStep?.isComplete ?: true,
                    onClick = {
                        if (isLastStep) {
                            onComplete()
                        } else {
                            currentStepIndex = safeIndex + 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isLastStep) {
                            stringRes("onboarding_action_finish", "Get started")
                        } else {
                            stringRes("onboarding_action_next", "Next")
                        },
                    )
                }
                if (safeIndex == 0 && onRestoreBackup != null) {
                    TextButton(
                        onClick = onRestoreBackup,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringRes("pref_restore_backup", "Restore backup"))
                    }
                }
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            if (currentStep != null) {
                AnimatedContent(
                    targetState = currentStep,
                    label = "onboarding_step",
                ) { step ->
                    step.Content()
                }
            }
        }
    }
}
