package eu.kanade.presentation.entries.anime.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.components.MediaPosterCard

@Composable
fun AnimeSeasonListItem(
    season: MediaEntry,
    onClick: () -> Unit,
    width: Dp = 136.dp,
) {
    MediaPosterCard(
        title = season.effectiveTitle,
        thumbnailUrl = season.effectiveCoverUrl,
        mediaType = season.mediaType,
        badgeCount = season.unreadOrUnseenCount,
        width = width,
        onClick = onClick,
    )
}
