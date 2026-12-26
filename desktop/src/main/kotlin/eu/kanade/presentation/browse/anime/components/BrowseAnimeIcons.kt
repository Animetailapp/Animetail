package eu.kanade.presentation.browse.anime.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox

@Composable
fun BrowseAnimeInLibraryBadge(modifier: Modifier = Modifier) {
    BadgeGroup(modifier = modifier) {
        BadgeIconBox(
            icon = Icons.Default.CollectionsBookmark,
            color = MaterialTheme.colorScheme.secondary,
            iconColor = MaterialTheme.colorScheme.onSecondary,
        )
    }
}
