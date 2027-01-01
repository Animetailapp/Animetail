package eu.kanade.presentation.category.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton

/**
 * Desktop counterpart of Android `CategoryFloatingActionButton.kt`.
 */
@Composable
fun CategoryFloatingActionButton(
    onCreate: () -> Unit,
    expanded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onCreate,
        expanded = expanded,
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = { Text(stringRes("action_add", "Add")) },
        modifier = modifier,
    )
}
