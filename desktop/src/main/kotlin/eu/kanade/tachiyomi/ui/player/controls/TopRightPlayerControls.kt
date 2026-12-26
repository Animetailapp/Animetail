package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.player.controls.components.AutoPlaySwitch
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton

/**
 * 1:1 desktop port of Android's `TopRightPlayerControls`.
 */
@Composable
fun TopRightPlayerControls(
    autoPlayEnabled: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    onSubtitlesClick: () -> Unit,
    onAudioClick: () -> Unit,
    onQualityClick: () -> Unit,
    isEpisodeOnline: Boolean,
    onMoreClick: () -> Unit,
    isCastEnabled: Boolean,
    isCastConnected: Boolean,
    onCastClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AutoPlaySwitch(
            isToggled = autoPlayEnabled,
            onToggleAutoPlay = onToggleAutoPlay,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        if (isCastEnabled) {
            ControlsButton(
                icon = if (isCastConnected) Icons.Default.CastConnected else Icons.Default.Cast,
                onClick = onCastClick,
                selected = isCastConnected,
                contentDescription = stringRes("action_cast", "Cast"),
            )
        }
        ControlsButton(
            icon = Icons.Default.Subtitles,
            onClick = onSubtitlesClick,
            contentDescription = stringRes("player_sheets_subtitles_settings_title", "Subtitles"),
        )
        ControlsButton(
            icon = Icons.Default.Audiotrack,
            onClick = onAudioClick,
            contentDescription = stringRes("pref_player_audio", "Audio"),
        )
        if (isEpisodeOnline) {
            ControlsButton(
                icon = Icons.Default.HighQuality,
                onClick = onQualityClick,
                contentDescription = stringRes("choose_video_quality", "Quality"),
            )
        }
        ControlsButton(
            icon = Icons.Default.MoreVert,
            onClick = onMoreClick,
            contentDescription = stringRes("player_sheets_more_title", "More"),
        )
    }
}
