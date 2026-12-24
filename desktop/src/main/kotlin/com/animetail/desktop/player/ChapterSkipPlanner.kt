package com.animetail.desktop.player

import com.animetail.desktop.core.SkipMode
import kotlin.math.floor

/**
 * 1:1 desktop port of Android's ChapterSkipPlanner.
 * Decides what to do when playback enters an opening, ending, or recap chapter.
 * Each chapter is acted on automatically at most once per episode: after it was skipped,
 * its countdown was cancelled, or the user seeked backwards into it, re-entering only
 * shows the skip button.
 */
class ChapterSkipPlanner {

    data class Chapter(
        val start: Double,
        val end: Double,
        val kind: String,
        val title: String,
    )

    data class Settings(
        val openingMode: SkipMode,
        val endingMode: SkipMode,
        val recapMode: SkipMode,
        val countdownSeconds: Int,
        val hasNextEpisode: Boolean,
    )

    sealed interface Action {
        data object None : Action
        data class ShowSkipButton(val chapter: Chapter) : Action
        data class CountingDown(
            val chapter: Chapter,
            val secondsLeft: Int,
            val started: Boolean,
            val playNext: Boolean,
        ) : Action
        data class SkipTo(val chapter: Chapter, val position: Double) : Action
        data class EndOfEpisode(val chapter: Chapter) : Action
        data class PlayNext(val chapter: Chapter) : Action
    }

    private class Countdown(val chapterStart: Double, val startPosition: Double)

    private var episodeKey: Any? = null
    private var lastPosition: Double? = null
    private val handledChapterStarts = mutableSetOf<Double>()
    private var countdown: Countdown? = null

    @Synchronized
    fun reset() {
        episodeKey = null
        lastPosition = null
        handledChapterStarts.clear()
        countdown = null
    }

    @Synchronized
    fun onPosition(
        episodeKey: Any?,
        position: Double,
        duration: Double,
        chapters: List<Chapter>,
        settings: Settings,
    ): Action {
        if (episodeKey != this.episodeKey) {
            this.episodeKey = episodeKey
            lastPosition = null
            handledChapterStarts.clear()
            countdown = null
        }
        val seekedBackwards = lastPosition?.let { position < it - BACKWARD_SEEK_TOLERANCE } == true
        val seekedForwards = lastPosition?.let { position > it + FORWARD_SEEK_TOLERANCE } == true
        lastPosition = position

        val (chapter, end) = chapterAt(position, duration, chapters)
            ?: return none()
        val mode = modeFor(chapter, settings)
        if (mode == null || mode == SkipMode.OFF) return none()

        if (seekedBackwards) handledChapterStarts += chapter.start
        if (seekedForwards && countdown?.chapterStart == chapter.start) {
            handledChapterStarts += chapter.start
        }
        if (chapter.start in handledChapterStarts) {
            countdown = null
            return Action.ShowSkipButton(chapter)
        }

        return when (mode) {
            SkipMode.OFF, SkipMode.BUTTON -> {
                countdown = null
                Action.ShowSkipButton(chapter)
            }

            SkipMode.AUTO -> {
                countdown = null
                handledChapterStarts += chapter.start
                skip(chapter, end, duration)
            }

            SkipMode.COUNTDOWN, SkipMode.PLAY_NEXT -> {
                val current = countdown?.takeIf { it.chapterStart == chapter.start }
                val active = current ?: Countdown(chapter.start, position).also { countdown = it }
                val elapsed = floor(position - active.startPosition).toInt().coerceAtLeast(0)
                val secondsLeft = settings.countdownSeconds.coerceAtLeast(1) - elapsed
                val playNext = mode == SkipMode.PLAY_NEXT
                if (secondsLeft <= 0) {
                    countdown = null
                    handledChapterStarts += chapter.start
                    if (playNext) Action.PlayNext(chapter) else skip(chapter, end, duration)
                } else {
                    Action.CountingDown(
                        chapter = chapter,
                        secondsLeft = secondsLeft,
                        started = current == null,
                        playNext = playNext,
                    )
                }
            }
        }
    }

    /** Cancels a running countdown (returning ShowSkipButton), or skips the current chapter. */
    @Synchronized
    fun onButtonPressed(position: Double, duration: Double, chapters: List<Chapter>): Action {
        val (chapter, end) = chapterAt(position, duration, chapters)
            ?: return none()
        if (chapter.kind == "other") return none()
        handledChapterStarts += chapter.start
        if (countdown?.chapterStart == chapter.start) {
            countdown = null
            return Action.ShowSkipButton(chapter)
        }
        return skip(chapter, end, duration)
    }

    @Synchronized
    fun cancelCountdown(position: Double, duration: Double, chapters: List<Chapter>): Action {
        val (chapter, _) = chapterAt(position, duration, chapters) ?: return none()
        handledChapterStarts += chapter.start
        countdown = null
        return Action.ShowSkipButton(chapter)
    }

    private fun none(): Action {
        countdown = null
        return Action.None
    }

    private fun modeFor(chapter: Chapter, settings: Settings): SkipMode? = when (chapter.kind) {
        "opening" -> settings.openingMode.takeUnless { it == SkipMode.PLAY_NEXT } ?: SkipMode.BUTTON

        "recap" -> settings.recapMode.takeUnless { it == SkipMode.PLAY_NEXT } ?: SkipMode.BUTTON

        "ending" -> if (settings.endingMode == SkipMode.PLAY_NEXT && !settings.hasNextEpisode) {
            SkipMode.BUTTON
        } else {
            settings.endingMode
        }

        else -> null
    }

    private fun skip(chapter: Chapter, end: Double?, duration: Double): Action = when {
        end == null -> Action.ShowSkipButton(chapter)
        duration > 0.0 && end >= duration - END_TOLERANCE -> Action.EndOfEpisode(chapter)
        else -> Action.SkipTo(chapter, end)
    }

    private fun chapterAt(position: Double, duration: Double, chapters: List<Chapter>): Pair<Chapter, Double?>? {
        val chapter = chapters.filter { it.start <= position }.maxByOrNull { it.start } ?: return null
        val explicitEnd = chapter.end.takeIf { it > chapter.start }
        val nextStart = chapters.filter { it.start > chapter.start }.minOfOrNull { it.start }
        val end = explicitEnd ?: nextStart ?: duration.takeIf { it > chapter.start }
        if (end != null && position >= end - 0.35) return null
        return chapter to end
    }

    companion object {
        const val BACKWARD_SEEK_TOLERANCE = 1.5
        const val FORWARD_SEEK_TOLERANCE = 3.0
        const val END_TOLERANCE = 1.0
    }
}
