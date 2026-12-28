/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.FilledControlsButton
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import `is`.xyz.mpv.MPV
import mihon.app.di.appGraph
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.appleSmokedGlass
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun BottomRightPlayerControls(
    mpv: MPV,
    customButton: CustomButton?,
    customButtonTitle: String,
    skipIntroButton: String?,
    onPressSkipIntroButton: () -> Unit,
    isVideoZoomed: Boolean,
    onResetZoomClick: () -> Unit,
    isPipAvailable: Boolean,
    onAspectClick: () -> Unit,
    onPipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerPreferences = remember(context) { context.appGraph.playerPreferences }
    val countdownSeconds by playerPreferences.waitingTimeIntroSkip().collectAsState()
    val dontSkipLabel = stringResource(AYMR.strings.player_aniskip_dontskip)

    Row(
        modifier = modifier.padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (skipIntroButton != null) {
            val isCountingDown = skipIntroButton == dontSkipLabel
            FilledControlsButton(
                text = skipIntroButton,
                onClick = onPressSkipIntroButton,
                onLongClick = {},
                isCountingDown = isCountingDown,
                countdownSeconds = countdownSeconds,
                showSkipIcon = !isCountingDown,
            )
        } else if (customButton != null) {
            FilledControlsButton(
                text = customButtonTitle,
                onClick = { customButton.execute(mpv) },
                onLongClick = { customButton.executeLongPress(mpv) },
            )
        }

        Row(
            modifier = Modifier
                .appleSmokedGlass(shape = AppleShapes.Capsule, alpha = 0.68f)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isVideoZoomed) {
                ControlsButton(
                    icon = Icons.Default.ZoomInMap,
                    onClick = onResetZoomClick,
                    title = stringResource(TLMR.strings.player_reset_zoom),
                    horizontalSpacing = 10.dp,
                )
            }

            if (isPipAvailable) {
                ControlsButton(
                    icon = Icons.Default.PictureInPictureAlt,
                    onClick = onPipClick,
                    horizontalSpacing = 10.dp,
                )
            }

            ControlsButton(
                icon = Icons.Default.AspectRatio,
                onClick = onAspectClick,
                horizontalSpacing = 10.dp,
            )
        }
    }
}
