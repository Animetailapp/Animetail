package eu.kanade.presentation.more.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.RocketLaunch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTransitions
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.InfoScreen

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val haptics = currentAppleHaptics()

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    val steps = remember {
        listOf(
            ThemeStep(),
            StorageStep(),
            PermissionStep(),
            OnlineSubtitlesStep(),
            GuidesStep(onRestoreBackup = onRestoreBackup),
        )
    }
    val isLastStep = currentStep == steps.lastIndex

    BackHandler(
        enabled = currentStep != 0,
        onBack = {
            haptics.lightImpact()
            currentStep--
        },
    )

    InfoScreen(
        icon = MaterialSymbols.Rounded.RocketLaunch,
        headingText = stringResource(MR.strings.onboarding_heading),
        subtitleText = stringResource(MR.strings.onboarding_description),
        acceptText = stringResource(
            if (isLastStep) {
                MR.strings.onboarding_action_finish
            } else {
                MR.strings.onboarding_action_next
            },
        ),
        canAccept = steps[currentStep].isComplete,
        onAcceptClick = {
            if (isLastStep) {
                haptics.confirm()
                onComplete()
            } else {
                haptics.lightImpact()
                currentStep++
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                steps.indices.forEach { index ->
                    val isReached = index <= currentStep
                    val pillColor by animateColorAsState(
                        targetValue = if (isReached) {
                            appleColors.accent
                        } else {
                            appleColors.separator.copy(alpha = 0.45f)
                        },
                        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
                        label = "onboardingStepBar",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(AppleShapes.Capsule)
                            .background(pillColor),
                    )
                }
            }

            AppleGroupedCard(
                modifier = Modifier.fillMaxSize(),
                shape = AppleShapes.Large,
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (targetState > initialState) {
                            AppleTransitions.parallaxPush(reduceMotion)
                        } else {
                            AppleTransitions.parallaxPop(reduceMotion)
                        }
                    },
                    label = "stepContent",
                ) { stepIndex ->
                    steps[stepIndex].Content()
                }
            }
        }
    }
}
