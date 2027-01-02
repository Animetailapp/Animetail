package eu.kanade.tachiyomi.data.download.anime

import android.media.MediaCodecInfo
import android.media.MediaCodecInfo.CodecProfileLevel
import android.media.MediaCodecList
import android.os.Build

/**
 * The video this device decodes in hardware, which external players and casting rely on. The
 * app's own player decodes the rest in software, slowly and draining the battery.
 */
internal object DeviceVideoDecoders {

    private val decoders: List<MediaCodecInfo> by lazy {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder && it.isHardware() }
    }

    fun decodes(video: ProbedStream): Boolean {
        val mimeType = MIME_TYPES[video.codecName] ?: return false
        val candidates = decoders.filter { codec ->
            codec.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
        }
        if (!video.isHighBitDepth) return candidates.isNotEmpty()
        val tenBitProfiles = TEN_BIT_PROFILES[mimeType] ?: return false
        return candidates.any { codec ->
            codec.getCapabilitiesForType(mimeType).profileLevels.any { it.profile in tenBitProfiles }
        }
    }

    private fun MediaCodecInfo.isHardware(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return isHardwareAccelerated
        return !name.startsWith("OMX.google.") && !name.startsWith("c2.android.")
    }

    private val MIME_TYPES = mapOf(
        "h264" to "video/avc",
        "hevc" to "video/hevc",
        "vp9" to "video/x-vnd.on2.vp9",
        "av1" to "video/av01",
        "mpeg4" to "video/mp4v-es",
    )

    private val TEN_BIT_PROFILES = mapOf(
        "video/avc" to setOf(CodecProfileLevel.AVCProfileHigh10),
        "video/hevc" to setOf(CodecProfileLevel.HEVCProfileMain10, CodecProfileLevel.HEVCProfileMain10HDR10),
        "video/x-vnd.on2.vp9" to setOf(CodecProfileLevel.VP9Profile2),
        "video/av01" to setOf(CodecProfileLevel.AV1ProfileMain10),
    )
}
