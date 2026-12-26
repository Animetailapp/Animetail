package eu.kanade.presentation.entries.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr

@Composable
fun EpisodeOptionsDialogScreen(
    episode: EpisodeItem,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onPlayInternally: () -> Unit,
    onPlayExternally: () -> Unit,
    onToggleSeen: () -> Unit,
    onDownloadOrDelete: () -> Unit,
    onChangeDate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(episode.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onPlayInternally, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringRes("action_play_internally", "Play internally"))
                    }
                }
                TextButton(onClick = onPlayExternally, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringRes("action_play_externally", "Play externally"))
                    }
                }
                TextButton(onClick = onToggleSeen, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (episode.seen) {
                                stringRes("action_mark_as_unseen", "Mark as unseen")
                            } else {
                                stringRes("action_mark_as_seen", "Mark as seen")
                            },
                        )
                    }
                }
                TextButton(onClick = onDownloadOrDelete, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isDownloaded) Icons.Default.Delete else Icons.Default.Download,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (isDownloaded) {
                                stringRes("action_delete", "Delete download")
                            } else {
                                stringRes("action_download", "Download")
                            },
                        )
                    }
                }
                TextButton(onClick = onChangeDate, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(tr("desktop_change_date"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_cancel", "Close"))
            }
        },
    )
}
