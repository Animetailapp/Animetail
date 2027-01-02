package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DirectCastTopBar(
    deviceName: String,
    queueCount: Int,
    onShowQueue: () -> Unit,
    onMinimize: () -> Unit,
    onSubtitleSettings: (() -> Unit)?,
    onDisconnect: () -> Unit,
    disconnected: Boolean = false,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            IconButton(onClick = onMinimize) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(TLMR.strings.cast_minimize))
            }
        },
        title = {
            Column {
                Text(
                    text = stringResource(
                        if (disconnected) TLMR.strings.cast_no_device_connected else TLMR.strings.cast_now_casting,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = with(MaterialTheme.colorScheme) { if (disconnected) error else primary },
                )
                if (deviceName.isNotEmpty()) {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onShowQueue) {
                BadgedBox(badge = { if (queueCount > 0) Badge { Text(queueCount.toString()) } }) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = stringResource(TLMR.strings.cast_up_next),
                    )
                }
            }
            if (onSubtitleSettings != null) {
                IconButton(onClick = onSubtitleSettings) {
                    Icon(
                        Icons.Default.ClosedCaption,
                        contentDescription = stringResource(TLMR.strings.cast_subtitle_settings),
                    )
                }
            }
            if (disconnected) {
                CloseLostCastButton(onClose = onDisconnect)
            } else {
                CastSessionMenu(deviceName = deviceName, onDisconnect = onDisconnect)
            }
        },
    )
}
