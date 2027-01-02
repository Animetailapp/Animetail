package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.presentation.core.i18n.stringResource

data class MediaSegment(val icon: ImageVector, val labelRes: StringResource)

/**
 * Equal-width segments with an icon and a label; the selected one is tinted with [accent] and underlined with
 * [indicator].
 * [background] is read while drawing so a caller can animate it without recomposing the tabs.
 */
@Composable
fun MediaSegmentTabs(
    segments: List<MediaSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    background: () -> Color,
    accent: Color,
    inactiveContent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
    indicator: Color = accent,
) {
    Column(modifier.fillMaxWidth().drawBehind { drawRect(background()) }) {
        HorizontalDivider(color = accent.copy(alpha = 0.16f))
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .selectableGroup(),
        ) {
            segments.forEachIndexed { index, segment ->
                val active = index == selectedIndex
                val foreground = if (active) accent else inactiveContent
                Box(
                    Modifier.weight(1f)
                        .drawBehind { if (active) drawRect(lerp(background(), accent, 0.07f)) }
                        .selectable(active, enabled = enabled, role = Role.Tab) { onSelect(index) }
                        .heightIn(min = minHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            segment.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = foreground,
                        )
                        Text(
                            stringResource(segment.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = foreground,
                        )
                    }
                    if (active) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(indicator))
                    }
                }
            }
        }
    }
}
