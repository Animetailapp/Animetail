package eu.kanade.tachiyomi.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamSource

object NetworkStreamScreen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Content(
        onPlayUrl: (String) -> Unit,
        onNavigateUp: () -> Unit,
    ) {
        var url by remember { mutableStateOf("") }
        Scaffold(
            topBar = {
                AppBar(
                    title = stringRes("action_play", NetworkStreamSource.name),
                    navigateUp = onNavigateUp,
                )
            },
        ) { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = NetworkStreamSource.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = url.trim().isNotEmpty(),
                    onClick = {
                        val trimmed = url.trim()
                        val request = NetworkStreamRequest(url = trimmed, title = trimmed)
                        onPlayUrl(request.toVideo().videoUrl)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringRes("action_play", "Play"))
                }
            }
        }
    }
}
