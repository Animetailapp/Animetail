package eu.kanade.presentation.browse.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox
import com.animetail.desktop.ui.components.ItemCoverBook

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlobalSearchCardRowItem(
    title: String,
    coverUrl: String?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ItemCoverBook(
                url = coverUrl,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isFavorite) 0.34f else 1f),
            )
            if (isFavorite) {
                BadgeGroup(modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                    BadgeIconBox(
                        icon = Icons.Default.CollectionsBookmark,
                        color = MaterialTheme.colorScheme.secondary,
                        iconColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
