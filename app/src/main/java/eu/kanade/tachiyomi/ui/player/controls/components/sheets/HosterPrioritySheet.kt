package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.player.components.HosterPriorityList
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.ui.player.loader.VideoOptionPriority
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The order the priority sheet edits, highest priority first, with what is turned off.
 *
 * @property options the audio and quality options read from the video titles, see [VideoOptionPriority].
 *   Empty when the user left them as they were, so they aren't saved.
 */
data class PriorityChoice(
    val hosters: List<String>,
    val disabledHosters: Set<String>,
    val options: List<String>,
    val disabledOptions: Set<String>,
)

/**
 * Lets the user reorder the hosters of the current episode and the audio and quality options of
 * their videos, and turn some of them off.
 */
@Composable
fun HosterPrioritySheet(
    initial: PriorityChoice,
    onSave: (PriorityChoice) -> Unit,
    onDismissRequest: () -> Unit,
    dismissSheet: Boolean,
    modifier: Modifier = Modifier,
) {
    var order by remember { mutableStateOf(initial.hosters) }
    var disabled by remember { mutableStateOf(initial.disabledHosters) }
    var options by remember { mutableStateOf(initial.options) }
    var disabledOptions by remember { mutableStateOf(initial.disabledOptions) }

    PlayerSheet(
        onDismissRequest = onDismissRequest,
        dismissEvent = dismissSheet,
        modifier = modifier,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = MaterialTheme.padding.medium,
                        start = MaterialTheme.padding.medium,
                        end = MaterialTheme.padding.small,
                    ),
            ) {
                Text(
                    text = stringResource(AYMR.strings.pref_hosters_priority),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        val optionsChanged = options != initial.options || disabledOptions != initial.disabledOptions
                        onSave(
                            PriorityChoice(
                                hosters = order,
                                disabledHosters = disabled,
                                options = if (optionsChanged) options else emptyList(),
                                disabledOptions = if (optionsChanged) disabledOptions else emptySet(),
                            ),
                        )
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_save))
                }
            }
            Text(
                text = stringResource(AYMR.strings.player_hoster_priority_info),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
            )
            HosterPriorityList(
                order = order,
                disabled = disabled,
                onOrderChange = { order = it },
                onDisabledChange = { disabled = it },
                contentPadding = PaddingValues(
                    horizontal = MaterialTheme.padding.small,
                    vertical = MaterialTheme.padding.small,
                ),
                // Each list gets room in proportion to its rows when both don't fit
                modifier = Modifier.weight(order.size.coerceAtLeast(1).toFloat(), fill = false),
            )
            if (options.isNotEmpty()) {
                Text(
                    text = stringResource(TLMR.strings.player_video_option_priority),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
                )
                HosterPriorityList(
                    order = options,
                    disabled = disabledOptions,
                    onOrderChange = { options = it },
                    onDisabledChange = { disabledOptions = it },
                    contentPadding = PaddingValues(
                        horizontal = MaterialTheme.padding.small,
                        vertical = MaterialTheme.padding.small,
                    ),
                    modifier = Modifier.weight(options.size.toFloat(), fill = false),
                )
            }
        }
    }
}
