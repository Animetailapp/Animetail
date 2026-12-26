package eu.kanade.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkSelectionToolbar(
    selectedCount: Int,
    onClickCancelSelection: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(text = selectedCount.toString())
        },
        navigationIcon = {
            IconButton(onClick = onClickCancelSelection) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringRes("action_cancel", "Cancel"),
                )
            }
        },
        actions = {
            IconButton(onClick = onClickSelectAll) {
                Icon(
                    imageVector = Icons.Outlined.SelectAll,
                    contentDescription = stringRes("action_select_all", "Select all"),
                )
            }
            IconButton(onClick = onClickInvertSelection) {
                Icon(
                    imageVector = Icons.Outlined.FlipToBack,
                    contentDescription = stringRes("action_select_inverse", "Invert selection"),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}
