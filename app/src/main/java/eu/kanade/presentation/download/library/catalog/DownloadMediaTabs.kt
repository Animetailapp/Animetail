package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadMediaTabs(
    anime: Boolean,
    enabled: Boolean,
    followsCarousel: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (followsCarousel) DownloadLibraryColors.accent(anime) else colors.primary
    val background = if (followsCarousel) {
        lerp(DownloadLibraryColors.ink(anime), accent, 0.09f)
    } else {
        colors.surfaceContainer
    }
    val inactiveContent = if (followsCarousel) {
        DownloadLibraryColors.foreground.copy(
            alpha = 0.78f,
        )
    } else {
        colors.onSurfaceVariant
    }
    Column(Modifier.fillMaxWidth().background(background)) {
        HorizontalDivider(color = accent.copy(alpha = 0.16f))
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .selectableGroup(),
        ) {
            listOf(true, false).forEach { isAnime ->
                val active = anime == isAnime
                val foreground = if (active) accent else inactiveContent
                Box(
                    Modifier.weight(1f)
                        .background(if (active) lerp(background, accent, 0.07f) else background)
                        .selectable(active, enabled = enabled, role = Role.Tab) { onSelect(isAnime) }
                        .heightIn(min = 52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (isAnime) Icons.Outlined.VideoLibrary else Icons.Outlined.Book,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = foreground,
                        )
                        Text(
                            stringResource(if (isAnime) MR.strings.label_anime else MR.strings.label_manga),
                            style = MaterialTheme.typography.labelLarge,
                            color = foreground,
                        )
                    }
                    if (active) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(accent))
                    }
                }
            }
        }
    }
}
