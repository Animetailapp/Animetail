package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.player.MpvChapter
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import java.util.Locale
import kotlin.math.abs

data class MergedChapter(
    val title: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val kind: String,
) {
    val key: String get() = "$kind:${startSeconds.toInt()}:${endSeconds.toInt()}"
    val isSkipSegment: Boolean get() = kind == "opening" || kind == "ending" || kind == "recap"

    fun localizedKind(strings: DesktopStrings): String = when (kind) {
        "opening" -> strings.getOrDefault("player_chapter_type_opening", "Opening")
        "ending" -> strings.getOrDefault("player_chapter_type_ending", "Ending")
        "recap" -> strings.getOrDefault("player_chapter_type_recap", "Recap")
        else -> title
    }

    fun skipLabel(strings: DesktopStrings): String =
        strings.getOrDefault("player_skip_action", "Skip %1\$s", localizedKind(strings))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkipModeSelectorRow(
    label: String,
    selected: SkipMode,
    options: List<SkipMode>,
    onSelect: (SkipMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { mode ->
                FilterChip(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    label = { Text(mode.localizedLabel(), fontSize = 11.sp) },
                )
            }
        }
    }
}

fun mergeChapters(
    mpvChapters: List<MpvChapter>,
    videoTimestamps: List<TimeStamp>,
    externalTimestamps: List<TimeStamp>,
    durationSeconds: Double,
): List<MergedChapter> {
    val result = mutableListOf<MergedChapter>()
    mpvChapters.forEach { ch ->
        val end = if (ch.endSeconds > ch.startSeconds) ch.endSeconds else durationSeconds
        result.add(MergedChapter(ch.title, ch.startSeconds, end, ch.type))
    }
    (videoTimestamps + externalTimestamps).forEach { ts ->
        val kind = when (ts.type) {
            ChapterType.Opening, ChapterType.MixedOp -> "opening"
            ChapterType.Ending -> "ending"
            ChapterType.Recap -> "recap"
            ChapterType.Other -> "other"
        }
        val dup = result.any { abs(it.startSeconds - ts.start) < 3.0 && it.kind == kind }
        if (!dup && ts.end > ts.start) {
            result.add(
                MergedChapter(
                    title = ts.name.ifBlank { kind.replaceFirstChar { it.uppercase(Locale.ROOT) } },
                    startSeconds = ts.start,
                    endSeconds = ts.end,
                    kind = kind,
                ),
            )
        }
    }
    return result.sortedBy { it.startSeconds }
}
