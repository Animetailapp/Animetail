package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.DlnaRenderer
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceCard
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceStatus
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.castDeviceType

@Composable
fun DlnaPicker(
    devices: List<DlnaRenderer>,
    onSelect: (DlnaRenderer) -> Unit,
    modifier: Modifier = Modifier,
    connectedEndpoint: String? = null,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(devices, key = { it.endpoint }) { device ->
            CastDeviceCard(
                name = device.name,
                type = castDeviceType(
                    name = device.name,
                    model = device.model.takeIf { it.isNotBlank() },
                    manufacturer = device.manufacturer.takeIf { it.isNotBlank() },
                    dlna = true,
                ),
                status = if (connectedEndpoint == device.endpoint) {
                    CastDeviceStatus.CONNECTED
                } else {
                    CastDeviceStatus.AVAILABLE
                },
                onClick = { onSelect(device) },
            )
        }
    }
}
