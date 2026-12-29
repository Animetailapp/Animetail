package mihon.feature.upcoming.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.i18n.LocaleManager
import mihon.feature.upcoming.anime.components.UpcomingAnimeItem
import mihon.feature.upcoming.components.calendar.Calendar
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.LocalDate
import java.util.Locale

@Composable
fun UpcomingAnimeScreenContent(
    state: UpcomingAnimeScreenState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateClick: (LocalDate) -> Unit,
    onEntryClick: (MediaEntry) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = LocaleManager.currentStrings.value.locale,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Calendar(
            selectedYearMonth = state.selectedYearMonth,
            selectedDate = state.selectedDate,
            releaseCountsByDate = state.events,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onDateClick = onDateClick,
            locale = locale,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 12.dp),
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = stringResource(MR.strings.no_results_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(
                    items = state.items,
                    key = { model ->
                        when (model) {
                            is UpcomingAnimeUIModel.Header -> "h:${model.label}"
                            is UpcomingAnimeUIModel.Item -> "i:${model.entry.entry.id}:${model.entry.releaseDate}"
                        }
                    },
                ) { model ->
                    when (model) {
                        is UpcomingAnimeUIModel.Header -> Text(
                            text = model.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )

                        is UpcomingAnimeUIModel.Item -> UpcomingAnimeItem(
                            item = model.entry,
                            onClick = { onEntryClick(model.entry.entry) },
                        )
                    }
                }
            }
        }
    }
}
