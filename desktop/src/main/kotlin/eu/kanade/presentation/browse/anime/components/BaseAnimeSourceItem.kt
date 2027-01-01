package eu.kanade.presentation.browse.anime.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import eu.kanade.presentation.browse.SOURCE_BADGE_COLORS
import eu.kanade.presentation.browse.anime.formatLanguageGroupLabel
import java.io.File
import java.util.Locale
import kotlin.math.abs

@Composable
fun BaseAnimeSourceItem(
    source: DesktopSourceDescriptor,
    isPinned: Boolean,
    showLatestButton: Boolean = true,
    onClick: () -> Unit,
    onOpenLatest: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val strings = LocalStrings.current
    val badgeColor = remember(source.id, source.name) {
        val idx = abs((source.id xor source.name.hashCode().toLong()).toInt()) % SOURCE_BADGE_COLORS.size
        SOURCE_BADGE_COLORS[idx]
    }
    val monogram = remember(source.name) {
        val parts = source.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0][0]}${parts[1][0]}".uppercase(Locale.ROOT)
            source.name.length >= 2 -> source.name.take(2).uppercase(Locale.ROOT)
            else -> source.name.ifBlank { "?" }.uppercase(Locale.ROOT)
        }
    }
    val langDisplay = remember(source.lang, strings.languageTag) {
        formatLanguageGroupLabel(source.lang.lowercase(Locale.ROOT), strings)
    }
    val iconFile = remember(source.iconPath) {
        source.iconPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }

    eu.kanade.presentation.browse.BaseBrowseItem(
        onClickItem = onClick,
        icon = {
            if (iconFile != null) {
                AsyncImage(
                    model = iconFile,
                    contentDescription = source.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (source.isLocal) {
                        Icon(
                            imageVector = if (source.mediaType == MediaType.ANIME) {
                                Icons.Default.Movie
                            } else {
                                Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(24.dp),
                        )
                    } else {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                        )
                    }
                }
            }
        },
        content = {
            Text(
                text = source.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = langDisplay,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        action = {
            if (source.supportsLatest && showLatestButton) {
                TextButton(onClick = onOpenLatest) {
                    Text(
                        text = stringRes("latest", "Latest"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (isPinned) {
                        stringRes("action_unpin", "Unpin")
                    } else {
                        stringRes("action_pin", "Pin")
                    },
                    tint = if (isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA)
                    },
                )
            }
        },
    )
}
