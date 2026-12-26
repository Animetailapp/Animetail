package eu.kanade.presentation.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar

@Composable
fun SourceFeedAddDialog(
    sources: List<DesktopSourceDescriptor>,
    onAdd: (DesktopSourceDescriptor, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(sources.firstOrNull()) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringRes("action_add", "Add")} — ${stringRes("feed", "Feed")}") },
        text = {
            Column(modifier = Modifier.width(440.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringRes("label_sources", "Sources"), style = MaterialTheme.typography.labelLarge)
                Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(sources, key = { "${it.mediaType}_${it.id}" }) { src ->
                            val active = selected?.id == src.id && selected?.mediaType == src.mediaType
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier.fillMaxWidth().clickable { selected = src },
                            ) {
                                Text(
                                    text = "${src.name} (${src.mediaType.name} · ${src.lang.uppercase()})",
                                    modifier = Modifier.padding(10.dp),
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringRes("name", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringRes("action_search", "Search")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { selected?.let { onAdd(it, name, query) } },
                enabled = selected != null,
            ) { Text(stringRes("action_add", "Add")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) } },
    )
}
