package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** How the rooms are shown: one below the other or by their covers, with all they tell or only the most important. */
internal data class RoomsView(val isCards: Boolean, val isCompact: Boolean) {
    /** The smaller they are, the more of them are needed to fill a screen. */
    val roomsAtOnce: Int
        get() = when {
            isCards && isCompact -> 24
            isCards -> 12
            isCompact -> 20
            else -> 10
        }

    /** @param widthDp what the page has for them. */
    fun columnsIn(widthDp: Int): Int = when {
        !isCards -> 1
        isCompact -> (widthDp / COMPACT_CARD_WIDTH).coerceAtLeast(3)
        else -> (widthDp / CARD_WIDTH).coerceAtLeast(2)
    }

    private companion object {
        const val CARD_WIDTH = 190
        const val COMPACT_CARD_WIDTH = 130
    }
}

/** Each choice shows behind the sheet at once. */
@Composable
internal fun RoomsViewSheet(view: RoomsView, onChange: (RoomsView) -> Unit, onDismiss: () -> Unit) {
    PartySheet(title = stringResource(TLMR.strings.watch_party_rooms_view), onDismissRequest = onDismiss) {
        Choice(
            title = stringResource(TLMR.strings.watch_party_rooms_shape),
            first = Icons.AutoMirrored.Outlined.ViewList to stringResource(TLMR.strings.watch_party_rooms_list),
            second = Icons.Outlined.GridView to stringResource(TLMR.strings.watch_party_rooms_cards),
            isSecond = view.isCards,
            onChoose = { onChange(view.copy(isCards = it)) },
        )
        Choice(
            title = stringResource(TLMR.strings.watch_party_rooms_size),
            first = Icons.Outlined.UnfoldMore to stringResource(TLMR.strings.watch_party_rooms_extended),
            second = Icons.Outlined.UnfoldLess to stringResource(TLMR.strings.watch_party_rooms_compact),
            isSecond = view.isCompact,
            onChoose = { onChange(view.copy(isCompact = it)) },
        )
    }
}

@Composable
private fun Choice(
    title: String,
    first: Pair<ImageVector, String>,
    second: Pair<ImageVector, String>,
    isSecond: Boolean,
    onChoose: (isSecond: Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(first, second).forEachIndexed { index, (icon, text) ->
                SegmentedButton(
                    selected = isSecond == (index == 1),
                    onClick = { onChoose(index == 1) },
                    shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                    icon = { Icon(icon, contentDescription = null) },
                    label = { Text(text) },
                )
            }
        }
    }
}
