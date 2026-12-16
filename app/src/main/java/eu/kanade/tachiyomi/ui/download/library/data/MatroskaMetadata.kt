package eu.kanade.tachiyomi.ui.download.library.data

import java.io.BufferedInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads the tracks of a Matroska file from its header, for the devices whose media extractor leaves some out.
 *
 * @return null if [input] isn't a Matroska file or ends before its track list.
 */
internal fun readMatroskaMetadata(input: InputStream): DownloadedVideoMetadata? {
    return runCatching {
        input.use { source ->
            val reader = EbmlReader(BufferedInputStream(source))
            val segment = reader.seek(EBML_SEGMENT_ID) ?: return@use null
            val tracks = reader.seek(EBML_TRACKS_ID, segment.size) ?: return@use null
            reader.readTracks(tracks.size).toVideoMetadata()
        }
    }.getOrNull()
}

private class EbmlReader(private val input: InputStream) {
    /** Skips the elements before the next one with [id], within the [limit] bytes of its parent. */
    fun seek(id: Long, limit: Long = Long.MAX_VALUE): EbmlElement? {
        var remaining = limit
        while (remaining > 0) {
            val element = readHeader() ?: return null
            if (element.id == id) return element
            skip(element.size)
            remaining -= element.headerSize + element.size
        }
        return null
    }

    fun readHeader(): EbmlElement? {
        val first = input.read().takeIf { it >= 0 } ?: return null
        val idLength = variableLength(first)
        val id = readValue(first, idLength, keepMarker = true)
        val sizeFirst = input.read().takeIf { it >= 0 } ?: return null
        val sizeLength = variableLength(sizeFirst)
        val size = readValue(sizeFirst, sizeLength, keepMarker = false)
        return EbmlElement(id, size, idLength + sizeLength)
    }

    fun readTracks(size: Long): MatroskaMetadata {
        var remaining = size
        var videoTrackCount = 0
        var audioTrackCount = 0
        var subtitleTrackCount = 0
        var video: MatroskaTrack? = null
        var audio: MatroskaTrack? = null
        while (remaining > 0) {
            val entry = readHeader() ?: break
            if (entry.id != EBML_TRACK_ENTRY_ID) {
                skip(entry.size)
            } else {
                val track = readTrack(entry.size)
                when (track.type) {
                    1L -> {
                        videoTrackCount++
                        if (video == null) video = track
                    }

                    2L -> {
                        audioTrackCount++
                        if (audio == null) audio = track
                    }

                    17L -> subtitleTrackCount++
                }
            }
            remaining -= entry.headerSize + entry.size
        }
        return MatroskaMetadata(videoTrackCount, audioTrackCount, subtitleTrackCount, video, audio)
    }

    private fun readTrack(size: Long): MatroskaTrack {
        var remaining = size
        var type: Long? = null
        var codec: String? = null
        var defaultDuration: Long? = null
        var video = MatroskaVideo()
        var audio = MatroskaAudio()
        while (remaining > 0) {
            val field = readHeader() ?: break
            when (field.id) {
                EBML_TRACK_TYPE_ID -> type = readUnsigned(field.size)
                EBML_CODEC_ID -> codec = readString(field.size)
                EBML_DEFAULT_DURATION_ID -> defaultDuration = readUnsigned(field.size)
                EBML_VIDEO_ID -> video = readVideo(field.size)
                EBML_AUDIO_ID -> audio = readAudio(field.size)
                else -> skip(field.size)
            }
            remaining -= field.headerSize + field.size
        }
        return MatroskaTrack(type, codec, defaultDuration, video, audio)
    }

    private fun readVideo(size: Long): MatroskaVideo {
        var remaining = size
        var width: Int? = null
        var height: Int? = null
        var frameRate: Float? = null
        while (remaining > 0) {
            val field = readHeader() ?: break
            when (field.id) {
                EBML_PIXEL_WIDTH_ID -> width = readUnsigned(field.size)?.toInt()
                EBML_PIXEL_HEIGHT_ID -> height = readUnsigned(field.size)?.toInt()
                EBML_FRAME_RATE_ID -> frameRate = readFloat(field.size)
                else -> skip(field.size)
            }
            remaining -= field.headerSize + field.size
        }
        return MatroskaVideo(width, height, frameRate)
    }

    private fun readAudio(size: Long): MatroskaAudio {
        var remaining = size
        var sampleRate: Int? = null
        var channels: Int? = null
        while (remaining > 0) {
            val field = readHeader() ?: break
            when (field.id) {
                EBML_SAMPLING_FREQUENCY_ID -> sampleRate = readFloat(field.size)?.toInt()
                EBML_CHANNELS_ID -> channels = readUnsigned(field.size)?.toInt()
                else -> skip(field.size)
            }
            remaining -= field.headerSize + field.size
        }
        return MatroskaAudio(sampleRate, channels)
    }

    fun skip(size: Long) {
        var remaining = size
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else if (input.read() < 0) {
                return
            } else {
                remaining--
            }
        }
    }

    private fun readUnsigned(size: Long): Long? {
        if (size !in 1L..8L) {
            skip(size)
            return null
        }
        var value = 0L
        repeat(size.toInt()) { value = (value shl 8) or (input.read().toLong() and 0xFF) }
        return value
    }

    private fun readString(size: Long): String? {
        if (size !in 1L..256L) {
            skip(size)
            return null
        }
        val bytes = ByteArray(size.toInt())
        var offset = 0
        while (offset < bytes.size) {
            val read = input.read(bytes, offset, bytes.size - offset)
            if (read < 0) return null
            offset += read
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun readFloat(size: Long): Float? {
        if (size != 4L && size != 8L) {
            skip(size)
            return null
        }
        val bytes = ByteArray(size.toInt())
        var offset = 0
        while (offset < bytes.size) {
            val read = input.read(bytes, offset, bytes.size - offset)
            if (read < 0) return null
            offset += read
        }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        return if (size == 4L) buffer.float else buffer.double.toFloat()
    }

    private fun readValue(first: Int, length: Int, keepMarker: Boolean): Long {
        var value = if (keepMarker) first.toLong() else (first and (0xFF ushr length)).toLong()
        repeat(length - 1) { value = (value shl 8) or (input.read().toLong() and 0xFF) }
        return value
    }

    private fun variableLength(first: Int): Int = Integer.numberOfLeadingZeros(first) - 23
}

private data class EbmlElement(val id: Long, val size: Long, val headerSize: Int)

private data class MatroskaMetadata(
    val videoTrackCount: Int,
    val audioTrackCount: Int,
    val subtitleTrackCount: Int,
    val video: MatroskaTrack?,
    val audio: MatroskaTrack?,
)

private data class MatroskaTrack(
    val type: Long?,
    val codec: String?,
    val defaultDuration: Long?,
    val video: MatroskaVideo,
    val audio: MatroskaAudio,
)

private data class MatroskaVideo(val width: Int? = null, val height: Int? = null, val frameRate: Float? = null)

private data class MatroskaAudio(val sampleRate: Int? = null, val channels: Int? = null)

private fun MatroskaMetadata.toVideoMetadata(): DownloadedVideoMetadata {
    val videoTrack = video
    val audioTrack = audio
    val videoCodec = videoTrack?.codec.toVideoMime()
    val audioCodec = audioTrack?.codec.toAudioMime()
    val frameRate = videoTrack?.video?.frameRate ?: videoTrack?.defaultDuration
        ?.takeIf { it > 0 }?.let { 1_000_000_000f / it }
    return DownloadedVideoMetadata(
        width = videoTrack?.video?.width,
        height = videoTrack?.video?.height,
        videoMime = videoCodec,
        videoBitrate = null,
        frameRate = frameRate,
        audioMime = audioCodec,
        audioBitrate = null,
        audioSampleRate = audioTrack?.audio?.sampleRate,
        audioChannels = audioTrack?.audio?.channels,
        videoTrackCount = videoTrackCount,
        audioTrackCount = audioTrackCount,
        subtitleTrackCount = subtitleTrackCount,
    )
}

private fun String?.toVideoMime(): String? = when (this) {
    "V_MPEG4/ISO/AVC" -> "video/avc"
    "V_MPEGH/ISO/HEVC" -> "video/hevc"
    "V_AV1" -> "video/av01"
    "V_VP9" -> "video/x-vnd.on2.vp9"
    "V_VP8" -> "video/x-vnd.on2.vp8"
    "V_MPEG4/ISO/SP", "V_MPEG4/ISO/ASP" -> "video/mp4v-es"
    else -> null
}

private fun String?.toAudioMime(): String? = when (this) {
    "A_AAC" -> "audio/mp4a-latm"
    "A_OPUS" -> "audio/opus"
    "A_VORBIS" -> "audio/vorbis"
    "A_FLAC" -> "audio/flac"
    "A_AC3" -> "audio/ac3"
    "A_EAC3" -> "audio/eac3"
    "A_DTS" -> "audio/vnd.dts"
    "A_MPEG/L3" -> "audio/mpeg"
    "A_MPEG/L2" -> "audio/mpeg-L2"
    else -> null
}

private const val EBML_SEGMENT_ID = 0x18538067L
private const val EBML_TRACKS_ID = 0x1654AE6BL
private const val EBML_TRACK_ENTRY_ID = 0xAEL
private const val EBML_TRACK_TYPE_ID = 0x83L
private const val EBML_CODEC_ID = 0x86L
private const val EBML_DEFAULT_DURATION_ID = 0x23E383L
private const val EBML_VIDEO_ID = 0xE0L
private const val EBML_AUDIO_ID = 0xE1L
private const val EBML_PIXEL_WIDTH_ID = 0xB0L
private const val EBML_PIXEL_HEIGHT_ID = 0xBAL
private const val EBML_FRAME_RATE_ID = 0x2383E3L
private const val EBML_SAMPLING_FREQUENCY_ID = 0xB5L
private const val EBML_CHANNELS_ID = 0x9FL
