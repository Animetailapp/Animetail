package eu.kanade.tachiyomi.ui.player.utils

import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import kotlin.math.abs

/**
 * Pure JVM chapter segment for seekbar display and chapter merging.
 */
data class IndexedSegment(
    val name: String,
    val start: Float,
    val color: Color = Color.Unspecified,
    val index: Int = 0,
    val chapterType: ChapterType = ChapterType.Other,
)

/**
 * 1:1 desktop port of Android's `ChapterUtils`.
 */
class ChapterUtils {
    companion object {
        fun ChapterType.labelKey(): String? = when (this) {
            ChapterType.Opening -> "player_chapter_type_opening"
            ChapterType.Ending -> "player_chapter_type_ending"
            ChapterType.Recap -> "player_chapter_type_recap"
            ChapterType.MixedOp -> "player_chapter_type_mixedop"
            ChapterType.Other -> null
        }

        fun mergeChapters(
            currentChapters: List<IndexedSegment>,
            stamps: List<TimeStamp>,
            duration: Int? = null,
        ): List<IndexedSegment> {
            val sortedStamps = stamps.sortedBy { it.start }
            val chapters = sortedStamps.flatMapIndexed { i, stamp ->
                val startTime = if (i == 0 && stamp.start < 1.0) 0.0 else stamp.start
                val startChapter = IndexedSegment(
                    index = -2,
                    name = stamp.name,
                    start = startTime.toFloat(),
                    color = if (stamp.type == ChapterType.Other) Color.Unspecified else Color(0xFFD8BBDF),
                    chapterType = stamp.type,
                )
                val nextStart = sortedStamps.getOrNull(i + 1)?.start
                val isNotLastChapter = abs(stamp.end - (duration?.toDouble() ?: -2.0)) > 1.0
                val isNotAdjacent = nextStart == null || abs(stamp.end - nextStart) > 1.0
                if (isNotLastChapter && isNotAdjacent) {
                    listOf(
                        startChapter,
                        IndexedSegment(index = -1, name = "", start = stamp.end.toFloat()),
                    )
                } else {
                    listOf(startChapter)
                }
            }
            val playerChapters = currentChapters.filter { playerChapter ->
                chapters.none { chapter ->
                    abs(chapter.start - playerChapter.start) < 1.0 && chapter.index == -2
                }
            }.map {
                IndexedSegment(it.name, it.start, it.color, index = it.index, chapterType = it.chapterType)
            }.sortedBy { it.start }.mapIndexed { i, it ->
                if (i == 0 && it.start < 1.0) {
                    IndexedSegment(it.name, 0.0f, it.color, index = it.index, chapterType = it.chapterType)
                } else {
                    it
                }
            }
            val filteredChapters = chapters.filter { chapter ->
                playerChapters.none { playerChapter ->
                    abs(chapter.start - playerChapter.start) < 1.0 && chapter.index != -2
                }
            }
            val startChapter = if (
                (playerChapters + filteredChapters).isNotEmpty() &&
                playerChapters.none { it.start == 0.0f } &&
                filteredChapters.none { it.start == 0.0f }
            ) {
                listOf(IndexedSegment(index = -1, name = "", start = 0.0f))
            } else {
                emptyList()
            }

            val combined = (startChapter + playerChapters + filteredChapters).sortedBy { it.start }
            return combined.filterIndexed { index, segment ->
                if (index == 0) {
                    true
                } else {
                    val previous = combined[index - 1]
                    !(segment.name.isEmpty() && previous.name.isEmpty())
                }
            }
        }
    }
}
