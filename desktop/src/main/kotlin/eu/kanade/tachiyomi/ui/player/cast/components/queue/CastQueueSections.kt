package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class CastQueueSnapshot(
    val played: List<CastQueueEntry> = emptyList(),
    val current: CastQueueEntry? = null,
    val upcoming: List<CastQueueEntry> = emptyList(),
    val removed: List<CastQueueEntry> = emptyList(),
) {
    fun withFailed(failedIds: Set<Int>): CastQueueSnapshot = copy(
        played = played.map { it.copy(failed = it.id in failedIds) },
        current = current?.copy(failed = current.id in failedIds),
        upcoming = upcoming.map { it.copy(failed = it.id in failedIds) },
        removed = removed.map { it.copy(failed = it.id in failedIds) },
    )

    companion object {
        fun <T> split(
            items: List<T>,
            currentIndex: Int,
            transform: (T, Int) -> CastQueueEntry,
        ): CastQueueSnapshot {
            val entries = items.mapIndexed { index, item -> transform(item, index) }
            if (currentIndex !in entries.indices) {
                return CastQueueSnapshot(upcoming = entries)
            }
            return CastQueueSnapshot(
                played = entries.take(currentIndex),
                current = entries[currentIndex],
                upcoming = entries.drop(currentIndex + 1),
            )
        }
    }
}

@Composable
fun CastQueueSectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
