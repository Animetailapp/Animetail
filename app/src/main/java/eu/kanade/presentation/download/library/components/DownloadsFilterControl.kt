package eu.kanade.presentation.download.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlowRowScope.DownloadsFilterControl(
    label: String,
    active: Boolean,
    icon: ImageVector,
    compact: Boolean = false,
    options: @Composable (() -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.weight(1f).fillMaxRowHeight(), propagateMinConstraints = true) {
        val shape = MaterialTheme.shapes.medium
        Box(
            Modifier.matchParentSize().background(
                brush = if (active) {
                    Brush.horizontalGradient(listOf(colors.primary, colors.tertiary))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            colors.surfaceContainerHigh.copy(alpha = 0.72f),
                            colors.surfaceContainerHigh.copy(alpha = 0.48f),
                        ),
                    )
                },
                shape = shape,
            ),
        )
        Surface(
            onClick = { expanded = true },
            color = Color.Transparent,
            contentColor = if (active) colors.onPrimary else colors.onSurface,
            shape = shape,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 14.dp else 18.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options { expanded = false } }
    }
}

@Composable
internal fun DownloadsFilterMenuHeading(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun DownloadsFilterOption(
    label: String,
    close: () -> Unit,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        modifier = if (selected) Modifier.semantics { this.selected = true } else Modifier,
        trailingIcon = if (selected) ({ Icon(Icons.Outlined.Check, contentDescription = null) }) else null,
        onClick = {
            onClick()
            close()
        },
    )
}
