package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

/** The whole queue in a sheet, reachable from the top bar whatever the layout shows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CastQueueSheet(controls: DirectCastControls, onDismiss: () -> Unit) {
    var showPlayed by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            castQueue(controls, showPlayed, onToggleHistory = { showPlayed = !showPlayed })
        }
    }
}
