package eu.kanade.tachiyomi.data.download.anime

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tachiyomi.domain.download.service.DownloadAudioFormat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadVideoCodec

/**
 * The FFmpeg output arguments that convert a downloaded Matroska video to [target], keeping every
 * stream the target container can hold.
 *
 * Video is encoded with the device's MediaCodec encoder, only when its codec, bit depth or height
 * doesn't match [target] (or, for [ConversionTarget.onlyUndecodable], when [deviceDecodes] says the
 * device can't play it). MP4 can't hold image subtitles or font attachments, so those are dropped,
 * text subtitles become mov_text and audio codecs MP4 players don't support become AAC.
 */
internal class DownloadConversionPlan(
    private val target: ConversionTarget,
    private val deviceDecodes: (ProbedStream) -> Boolean = { true },
) {
    private val container = target.container

    /**
     * The output arguments that write only the re-encoded video of [media] to a temporary MP4, or null
     * when [outputArguments] does everything at once. Matroska needs the codec's parameter sets before
     * the first frame, and the encoder only sends them with it in the mode of [ASYNC_ENCODING].
     */
    fun encodedVideoArguments(media: ProbedMedia): List<String>? {
        if (container != DownloadContainer.MKV) return null
        val video = media.streams.firstOrNull { it.codecType == "video" } ?: return null
        val encoder = encoderFor(video) ?: return null
        return listOf("-map", "0:V") + videoArguments(video, encoder, media.bitRate) + listOf("-f", "mp4")
    }

    /**
     * The output arguments for the media ffprobe described, or null when it already matches. The video
     * is copied from a second input when [encodedVideoArguments] wrote it.
     *
     * @param mediaContainer the container of [media]. Only changing it isn't worth it when the target is
     *   just a video this device can play.
     */
    fun outputArguments(
        media: ProbedMedia,
        mediaContainer: DownloadContainer = DownloadContainer.MKV,
    ): List<String>? {
        val video = media.streams.firstOrNull { it.codecType == "video" } ?: return null
        val encoder = encoderFor(video)
        val audio = media.streams.filter { it.codecType == "audio" }
        val keepsContainer = mediaContainer == container || target.onlyUndecodable
        if (keepsContainer && encoder == null && audio.none(::encodesAudio)) return null

        return buildList {
            // V, unlike v, leaves out cover images, which the video encoder can't take
            if (encoder != null && container == DownloadContainer.MKV) {
                addAll(listOf("-map", "1:V", "-c:v", "copy"))
            } else {
                add("-map")
                add("0:V")
                addAll(videoArguments(video, encoder, media.bitRate))
            }
            add("-map")
            add("0:a?")
            addAll(audioArguments(audio))
            when (container) {
                DownloadContainer.MKV -> {
                    addAll(listOf("-map", "0:s?", "-map", "0:t?", "-c:s", "copy", "-f", "matroska"))
                }

                DownloadContainer.MP4 -> {
                    addAll(mp4SubtitleArguments(media.streams.filter { it.codecType == "subtitle" }))
                    addAll(listOf("-movflags", "+faststart", "-f", "mp4"))
                }
            }
        }
    }

    /**
     * The input arguments that decode the video of [media] on the device's video chip, several times
     * faster than FFmpeg's own decoders. Empty when it is only copied or the chip can't decode it.
     */
    fun hardwareDecodingArguments(media: ProbedMedia): List<String> {
        val video = media.streams.firstOrNull { it.codecType == "video" } ?: return emptyList()
        val decoder = HARDWARE_DECODERS[video.codecName] ?: return emptyList()
        if (encoderFor(video) == null || !deviceDecodes(video)) return emptyList()
        return listOf("-c:v:0", decoder)
    }

    private fun encoderFor(video: ProbedStream): VideoEncoder? {
        // MediaCodec encoders only take 8-bit SDR input: HDR would come out with washed-out colors
        if (video.isHdr) return null
        val scale = needsScaling(video)
        val encoder = when (target.videoCodec) {
            DownloadVideoCodec.ORIGINAL -> if (scale) VideoEncoder.forSource(video.codecName) else return null
            DownloadVideoCodec.H264 -> VideoEncoder.H264
            DownloadVideoCodec.H265 -> VideoEncoder.HEVC
        }
        if (target.onlyUndecodable) return encoder.takeUnless { deviceDecodes(video) }
        // 10-bit H.264 (Hi10P, common in fansubs) has no hardware decoder, unlike 10-bit HEVC
        val alreadyEncoded = encoder.codecName == video.codecName &&
            !(encoder == VideoEncoder.H264 && video.isHighBitDepth)
        return encoder.takeIf { scale || !alreadyEncoded }
    }

    private fun needsScaling(video: ProbedStream): Boolean {
        val maxHeight = target.maxHeight ?: return false
        return (video.shortSide ?: 0) > maxHeight
    }

    private fun videoArguments(video: ProbedStream, encoder: VideoEncoder?, formatBitRate: Long?): List<String> {
        val outputCodec = encoder?.codecName ?: video.codecName
        // Apple players only recognize HEVC in MP4 with the hvc1 tag; FFmpeg writes hev1 otherwise.
        val mp4Hevc = container == DownloadContainer.MP4 && outputCodec == "hevc"
        val tag = if (mp4Hevc) listOf("-tag:v", "hvc1") else emptyList()
        if (encoder == null) return listOf("-c:v", "copy") + tag

        val scaledHeight = target.maxHeight.takeIf { needsScaling(video) }
        val height = scaledHeight ?: video.shortSide
        val sourceBitRate = (video.bitRate ?: formatBitRate)?.let { bitRate ->
            // A smaller picture needs proportionally fewer bits
            val sourceHeight = video.shortSide
            if (scaledHeight != null && sourceHeight != null) bitRate * scaledHeight / sourceHeight else bitRate
        }
        val bitRate = (targetBitRate(encoder, video.codecName, sourceBitRate, height) * target.quality.bitRateFactor)
            .toLong()
            .coerceAtLeast(MIN_BIT_RATE)
        val scaling = scaledHeight?.let {
            listOf("-vf", "scale='if(gt(iw,ih),-2,$it)':'if(gt(iw,ih),$it,-2)'")
        }.orEmpty()
        // MediaCodec encoders take 8-bit 4:2:0 input only, and anime is often encoded in 10-bit
        val encoding = listOf("-c:v", encoder.ffmpegName, "-b:v", bitRate.toString(), "-pix_fmt", "yuv420p")
        return scaling + encoding + ASYNC_ENCODING + tag
    }

    /** Whether [stream] is encoded to AAC rather than copied. */
    private fun encodesAudio(stream: ProbedStream): Boolean = when {
        target.audio == DownloadAudioFormat.AAC -> stream.codecName != "aac"
        container == DownloadContainer.MP4 -> stream.codecName !in MP4_AUDIO_CODECS
        else -> false
    }

    private fun audioArguments(audio: List<ProbedStream>): List<String> {
        return audio.flatMapIndexed { i, stream ->
            if (!encodesAudio(stream)) {
                listOf("-c:a:$i", "copy")
            } else {
                listOf("-c:a:$i", "aac", "-b:a:$i", AAC_BIT_RATE)
            }
        }
    }

    private fun mp4SubtitleArguments(subtitles: List<ProbedStream>): List<String> {
        val text = subtitles.filter { it.codecName in TEXT_SUBTITLE_CODECS }
        if (text.isEmpty()) return emptyList()
        return text.flatMap { listOf("-map", "0:${it.index}") } + listOf("-c:s", "mov_text")
    }

    private enum class VideoEncoder(val codecName: String, val ffmpegName: String) {
        H264("h264", "h264_mediacodec"),
        HEVC("hevc", "hevc_mediacodec"),
        ;

        companion object {
            /** The encoder that keeps [codecName] when only scaling, H.264 for codecs without one. */
            fun forSource(codecName: String?): VideoEncoder = entries.firstOrNull { it.codecName == codecName } ?: H264
        }
    }

    companion object {
        /** ffprobe arguments that print what [parse] reads. */
        const val FFPROBE_ARGS = "-v quiet -show_entries " +
            "format=duration,bit_rate:stream=index,codec_type,codec_name,width,height,bit_rate,pix_fmt,color_transfer" +
            ":stream_side_data=side_data_type -of json"

        private val HARDWARE_DECODERS = mapOf(
            "h264" to "h264_mediacodec",
            "hevc" to "hevc_mediacodec",
            "vp9" to "vp9_mediacodec",
            "av1" to "av1_mediacodec",
        )

        // FFmpeg's default mode marks the wrong frames as key frames, which breaks seeking in HEVC
        private val ASYNC_ENCODING = listOf("-ndk_codec", "1", "-ndk_async", "1")

        /**
         * Asks the video chip for 480 frames per second instead of its playback pace, about a fifth
         * faster on a Snapdragon. Encoders may reject the rate, so the retry goes without it.
         */
        val FAST_ENCODING = listOf("-operating_rate", "480")

        private const val AAC_BIT_RATE = "192k"
        private val MP4_AUDIO_CODECS = setOf("aac", "mp3", "ac3", "eac3", "opus", "flac", "alac")
        private val TEXT_SUBTITLE_CODECS = setOf("subrip", "ass", "ssa", "webvtt", "mov_text", "text")

        /** The bitrate each codec needs for about the same quality, relative to H.264. */
        private val CODEC_EFFICIENCY = mapOf("h264" to 1.0, "hevc" to 0.6, "vp9" to 0.6, "av1" to 0.5)

        /** PQ (HDR10, HDR10+, most Dolby Vision) and HLG. */
        private val HDR_TRANSFERS = setOf("smpte2084", "arib-std-b67")
        private const val DOLBY_VISION_SIDE_DATA = "DOVI configuration record"

        private val json = Json { ignoreUnknownKeys = true }

        /** Parses ffprobe output written with [FFPROBE_ARGS], or null if it can't be read. */
        fun parse(output: String): ProbedMedia? {
            val result = runCatching { json.decodeFromString<Output>(output) }.getOrNull() ?: return null
            return ProbedMedia(
                durationSeconds = result.format?.duration?.toDoubleOrNull(),
                bitRate = result.format?.bitRate?.toLongOrNull(),
                streams = result.streams.map {
                    ProbedStream(
                        index = it.index,
                        codecType = it.codecType,
                        codecName = it.codecName,
                        width = it.width,
                        height = it.height,
                        bitRate = it.bitRate?.toLongOrNull(),
                        pixelFormat = it.pixelFormat,
                        isHdr = it.colorTransfer in HDR_TRANSFERS ||
                            it.sideData.any { data -> data.type == DOLBY_VISION_SIDE_DATA },
                    )
                },
            )
        }

        /**
         * A bitrate for [encoder] close to what the source spends on the same picture, so converting
         * doesn't blow up the file, capped by a usual bitrate for the resolution.
         */
        private fun targetBitRate(
            encoder: VideoEncoder,
            sourceCodec: String?,
            sourceBitRate: Long?,
            height: Int?,
        ): Long {
            val usual = when {
                height == null -> 4_000_000L
                height >= 1440 -> 12_000_000L
                height >= 1080 -> 5_000_000L
                height >= 720 -> 2_500_000L
                else -> 1_200_000L
            }
            val targetEfficiency = CODEC_EFFICIENCY.getValue(encoder.codecName)
            val cap = (usual * targetEfficiency).toLong()
            // Older codecs (MPEG-4 Part 2, VP8) need more than H.264
            val sourceEfficiency = CODEC_EFFICIENCY[sourceCodec] ?: 1.2
            val equivalent = sourceBitRate?.let { (it * targetEfficiency / sourceEfficiency).toLong() } ?: cap
            return minOf(cap, equivalent)
        }

        private const val MIN_BIT_RATE = 500_000L
    }

    @Serializable
    private data class Output(
        val format: Format? = null,
        val streams: List<Stream> = emptyList(),
    )

    @Serializable
    private data class Format(
        val duration: String? = null,
        @SerialName("bit_rate") val bitRate: String? = null,
    )

    @Serializable
    private data class Stream(
        val index: Int,
        @SerialName("codec_type") val codecType: String? = null,
        @SerialName("codec_name") val codecName: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        @SerialName("bit_rate") val bitRate: String? = null,
        @SerialName("pix_fmt") val pixelFormat: String? = null,
        @SerialName("color_transfer") val colorTransfer: String? = null,
        @SerialName("side_data_list") val sideData: List<SideData> = emptyList(),
    )

    @Serializable
    private data class SideData(@SerialName("side_data_type") val type: String? = null)
}

internal data class ProbedMedia(
    val durationSeconds: Double?,
    val bitRate: Long?,
    val streams: List<ProbedStream>,
) {
    fun streamCount(codecType: String): Int = streams.count { it.codecType == codecType }
}

internal data class ProbedStream(
    val index: Int,
    val codecType: String?,
    val codecName: String?,
    val height: Int? = null,
    val bitRate: Long? = null,
    val pixelFormat: String? = null,
    val isHdr: Boolean = false,
    val width: Int? = null,
) {
    /** What "1080p" refers to: the height, or the width of a vertical video. */
    val shortSide: Int? get() = listOfNotNull(width, height).minOrNull()

    /** 10 or 12 bits per sample, like yuv420p10le or p010le. */
    val isHighBitDepth: Boolean get() = pixelFormat?.let { "10" in it || "12" in it } == true
}
