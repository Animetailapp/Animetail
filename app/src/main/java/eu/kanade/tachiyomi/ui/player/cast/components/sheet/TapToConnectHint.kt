package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Trailing "Connect" pill of an available device card; the whole card stays the touch target. */
@Composable
internal fun TapToConnectHint() {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .background(
                Brush.horizontalGradient(listOf(primary.copy(alpha = 0.24f), primary.copy(alpha = 0.06f))),
                CircleShape,
            )
            .border(1.dp, primary.copy(alpha = 0.28f), CircleShape)
            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(TLMR.strings.cast_device_connect),
            style = MaterialTheme.typography.labelLarge,
            color = primary,
            maxLines = 1,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp),
        )
    }
}
