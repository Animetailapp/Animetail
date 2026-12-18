package eu.kanade.presentation.components.libraryprogress

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.library.LibraryJobState
import tachiyomi.domain.library.service.LibraryPreferences.ProgressBannerStyle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.text.NumberFormat

val LibraryProgressBannerBackgroundColor: Color
    @Composable get() = MaterialTheme.colorScheme.primaryContainer

/**
 * Banner for running library jobs: updates, syncs, backups and restores. Both styles show the main
 * job with its percentage and a progress bar; [ProgressBannerStyle.DETAILED] can also expand into a
 * section per job with its counts, figures and the entries it works on.
 *
 * @param expanded whether the detailed style shows its sections; kept by the caller across launches.
 * @param onCancel stops the running updates and syncs; shown while [LibraryJobState.isCancellable].
 */
@Composable
fun LibraryProgressBanner(
    state: LibraryJobState,
    style: ProgressBannerStyle,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val detailed = style == ProgressBannerStyle.DETAILED
    val showDetails = detailed && expanded
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val main = state.running.firstOrNull() ?: return

    Box(
        modifier = Modifier
            .background(LibraryProgressBannerBackgroundColor)
            .fillMaxWidth()
            .then(modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (detailed) Modifier.clickable { onExpandedChange(!expanded) } else Modifier)
                .padding(horizontal = 16.dp, vertical = if (showDetails) 12.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (showDetails) 12.dp else 6.dp),
        ) {
            BannerHeader(
                state = state,
                expandable = detailed,
                expanded = showDetails,
                contentColor = contentColor,
                onCancel = onCancel,
            )
            JobProgressBar(
                fraction = state.fractionOf(main),
                color = contentColor,
                height = if (showDetails) 6.dp else 4.dp,
            )
            AnimatedVisibility(
                visible = showDetails,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                LibraryProgressDetails(state = state, contentColor = contentColor)
            }
        }
    }
}

@Composable
private fun BannerHeader(
    state: LibraryJobState,
    expandable: Boolean,
    expanded: Boolean,
    contentColor: Color,
    onCancel: () -> Unit,
) {
    val main = state.running.firstOrNull() ?: return
    val percentFormat = remember { NumberFormat.getPercentInstance() }
    val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    val others = state.running.size - 1
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = state.iconOf(main),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(state.titleOf(main)) + if (others > 0) "  +$others" else "",
            modifier = Modifier.weight(1f),
            color = contentColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        state.fractionOf(main)?.let {
            Text(
                text = percentFormat.format(it),
                color = contentColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        if (state.isCancellable) {
            IconButton(onClick = onCancel, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(MR.strings.action_cancel),
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (expandable) {
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) {
                        TLMR.strings.progress_banner_hide_details
                    } else {
                        TLMR.strings.progress_banner_show_details
                    },
                ),
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(arrowRotation),
            )
        }
    }
}
