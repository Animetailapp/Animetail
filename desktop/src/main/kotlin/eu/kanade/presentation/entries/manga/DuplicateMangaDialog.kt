package eu.kanade.presentation.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog

@Composable
fun DuplicateMangaDialog(
    duplicate: MediaEntry,
    sourceName: String,
    onDismiss: () -> Unit,
    onShowExisting: () -> Unit,
    onMigrate: () -> Unit,
    onAddAnyway: () -> Unit,
) {
    DuplicateAnimeDialog(
        duplicate = duplicate,
        sourceName = sourceName,
        onDismiss = onDismiss,
        onShowExisting = onShowExisting,
        onMigrate = onMigrate,
        onAddAnyway = onAddAnyway,
    )
}
