package eu.kanade.tachiyomi.data.download.anime

import kotlin.math.abs

/**
 * Decides whether a converted download can replace the original: FFmpeg can exit successfully
 * after writing a truncated file (a full disk, a MediaCodec encoder that stopped early).
 */
internal object ConvertedVideoCheck {

    /** Frames decoded at the start and in the middle of the converted video. */
    const val FRAMES_PER_SAMPLE = 24

    /**
     * Whether [converted] keeps the video, every audio track and the length of [original], and
     * [decodedFrames] of its video decoded.
     */
    fun isPlayable(original: ProbedMedia, converted: ProbedMedia, decodedFrames: Int?): Boolean {
        if (converted.streamCount("video") == 0) return false
        if (converted.streamCount("audio") != original.streamCount("audio")) return false
        if (!sameLength(original.durationSeconds, converted.durationSeconds)) return false
        return (decodedFrames ?: 0) >= MIN_DECODED_FRAMES
    }

    /** Where in the video, in seconds, the second sample of frames is decoded. */
    fun middleSampleSeconds(converted: ProbedMedia): Long = ((converted.durationSeconds ?: 0.0) / 2).toLong()

    private fun sameLength(original: Double?, converted: Double?): Boolean {
        if (converted == null || converted <= 0) return false
        if (original == null) return true
        return abs(original - converted) <= maxOf(MIN_LENGTH_DIFFERENCE_SECONDS, original * MAX_LENGTH_DIFFERENCE)
    }

    // Seeking to the middle can cost a frame or two (47 of 48 with Qualcomm's encoder), but not half of them
    private const val MIN_DECODED_FRAMES = FRAMES_PER_SAMPLE * 2 * 3 / 4

    private const val MIN_LENGTH_DIFFERENCE_SECONDS = 2.0
    private const val MAX_LENGTH_DIFFERENCE = 0.01
}
