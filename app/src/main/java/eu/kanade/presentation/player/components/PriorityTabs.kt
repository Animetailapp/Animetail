package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityTabs(showOptions: Boolean, onSelect: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !showOptions,
            onClick = { onSelect(false) },
            shape = SegmentedButtonDefaults.itemShape(0, count = 2),
        ) {
            Text(stringResource(AYMR.strings.hoster_priority_servers))
        }
        SegmentedButton(
            selected = showOptions,
            onClick = { onSelect(true) },
            shape = SegmentedButtonDefaults.itemShape(1, count = 2),
        ) {
            Text(stringResource(AYMR.strings.hoster_priority_video_options))
        }
    }
}
