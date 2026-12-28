package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.download.service.DownloadAudioFormat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadConversionPreset
import tachiyomi.domain.download.service.DownloadConversionQuality
import tachiyomi.domain.download.service.DownloadVideoCodec

class DownloadConversionPlanTest {

    private fun plan(container: DownloadContainer, videoCodec: DownloadVideoCodec, maxHeight: Int? = null) =
        DownloadConversionPlan(ConversionTarget(container, videoCodec, maxHeight = maxHeight))

    private val anime1080p = ProbedMedia(
        durationSeconds = 1420.0,
        bitRate = 3_000_000,
        streams = listOf(
            ProbedStream(0, "video", "hevc", height = 1080),
            ProbedStream(1, "audio", "opus"),
            ProbedStream(2, "audio", "aac"),
            ProbedStream(3, "subtitle", "ass"),
            ProbedStream(4, "subtitle", "hdmv_pgs_subtitle"),
        ),
    )

    @Test
    fun `nothing to do when the video already matches`() {
        assertNull(
            plan(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL).outputArguments(anime1080p),
        )
        assertNull(plan(DownloadContainer.MKV, DownloadVideoCodec.H265).outputArguments(anime1080p))
    }

    @Test
    fun `an MP4 is only repacked when another container was chosen`() {
        val mp4 = DownloadContainer.MP4
        val original = DownloadVideoCodec.ORIGINAL
        val automatic = ConversionTarget(DownloadContainer.MKV, DownloadVideoCodec.H264, onlyUndecodable = true)

        assertNull(plan(DownloadContainer.MP4, original).outputArguments(anime1080p, mp4))
        assertNull(DownloadConversionPlan(automatic).outputArguments(anime1080p, mp4))
        assertTrue(plan(DownloadContainer.MKV, original).outputArguments(anime1080p, mp4)!!.contains("matroska"))
    }

    @Test
    fun `remuxing to MP4 copies the video and converts what MP4 can't hold`() {
        val arguments = plan(DownloadContainer.MP4, DownloadVideoCodec.ORIGINAL)
            .outputArguments(anime1080p)!!
            .joinToString(" ")

        assertTrue("-c:v copy -tag:v hvc1" in arguments, arguments)
        assertTrue("-c:a:0 copy -c:a:1 copy" in arguments, arguments)
        assertTrue("-map 0:3 -c:s mov_text" in arguments, arguments)
        assertFalse("0:4" in arguments, arguments)
        assertTrue(arguments.endsWith("-movflags +faststart -f mp4"), arguments)
    }

    @Test
    fun `re-encodes to H264 with the hardware encoder at an equivalent bitrate`() {
        val plan = plan(DownloadContainer.MP4, DownloadVideoCodec.H264)
        val arguments = plan.outputArguments(anime1080p)!!.joinToString(" ")

        assertTrue("-map 0:V -c:v h264_mediacodec -b:v 5000000 -pix_fmt yuv420p" in arguments, arguments)
        assertNull(plan.encodedVideoArguments(anime1080p))
    }

    @Test
    fun `re-encodes to MKV through an MP4 with only the video`() {
        val plan = plan(DownloadContainer.MKV, DownloadVideoCodec.H264)
        val video = plan.encodedVideoArguments(anime1080p)!!.joinToString(" ")
        val output = plan.outputArguments(anime1080p)!!.joinToString(" ")

        assertTrue(video.startsWith("-map 0:V -c:v h264_mediacodec -b:v 5000000"), video)
        assertTrue(video.endsWith("-f mp4"), video)
        assertEquals(
            "-map 1:V -c:v copy -map 0:a? -c:a:0 copy -c:a:1 copy -map 0:s? -map 0:t? -c:s copy -f matroska",
            output,
        )
    }

    @Test
    fun `a video that is only copied to MKV needs no MP4`() {
        val target =
            ConversionTarget(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL, audio = DownloadAudioFormat.AAC)

        assertNull(DownloadConversionPlan(target).encodedVideoArguments(anime1080p))
    }

    @Test
    fun `MP4 turns audio MP4 players can't play into AAC`() {
        val media = anime1080p.copy(
            streams = listOf(ProbedStream(0, "video", "h264"), ProbedStream(1, "audio", "vorbis")),
        )
        val arguments = plan(DownloadContainer.MP4, DownloadVideoCodec.H264)
            .outputArguments(media)!!

        assertEquals(listOf("-c:a:0", "aac", "-b:a:0", "192k"), arguments.dropWhile { it != "-c:a:0" }.take(4))
    }

    @Test
    fun `never re-encodes HDR or Dolby Vision`() {
        val hdr = anime1080p.copy(streams = listOf(ProbedStream(0, "video", "hevc", isHdr = true)))

        assertNull(plan(DownloadContainer.MKV, DownloadVideoCodec.H264).outputArguments(hdr))
        val arguments = plan(DownloadContainer.MP4, DownloadVideoCodec.H264).outputArguments(hdr)!!
        assertTrue("copy" in arguments.dropWhile { it != "-c:v" }.take(2), arguments.joinToString(" "))
    }

    @Test
    fun `re-encodes 10-bit H264 to H264 but leaves 10-bit HEVC`() {
        val hi10p = anime1080p.copy(streams = listOf(ProbedStream(0, "video", "h264", pixelFormat = "yuv420p10le")))
        val hevc10 = anime1080p.copy(streams = listOf(ProbedStream(0, "video", "hevc", pixelFormat = "yuv420p10le")))

        val arguments = plan(DownloadContainer.MKV, DownloadVideoCodec.H264).encodedVideoArguments(hi10p)!!
        assertTrue("h264_mediacodec" in arguments)
        assertNull(plan(DownloadContainer.MKV, DownloadVideoCodec.H265).outputArguments(hevc10))
    }

    @Test
    fun `scales down to the highest height with a proportional bitrate, never up`() {
        val arguments = plan(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL, maxHeight = 720)
            .encodedVideoArguments(anime1080p)!!
            .joinToString(" ")

        assertTrue("-vf $SCALE_TO_720 -c:v hevc_mediacodec -b:v 1500000" in arguments, arguments)
        assertNull(
            plan(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL, maxHeight = 2160).outputArguments(anime1080p),
        )
    }

    @Test
    fun `encodes in the mode that marks the right key frames`() {
        val arguments = plan(DownloadContainer.MKV, DownloadVideoCodec.H264).encodedVideoArguments(anime1080p)!!

        assertTrue("-ndk_codec 1 -ndk_async 1" in arguments.joinToString(" "))
    }

    @Test
    fun `decodes in hardware only what is re-encoded and the device supports`() {
        val av1 = anime1080p.copy(streams = listOf(ProbedStream(0, "video", "av1", height = 1080)))
        val toH264 = ConversionTarget(DownloadContainer.MP4, DownloadVideoCodec.H264)
        val copied = ConversionTarget(DownloadContainer.MP4, DownloadVideoCodec.ORIGINAL)

        assertEquals(
            listOf("-c:v:0", "av1_mediacodec"),
            DownloadConversionPlan(toH264).hardwareDecodingArguments(av1),
        )
        assertEquals(emptyList<String>(), DownloadConversionPlan(toH264) { false }.hardwareDecodingArguments(av1))
        assertEquals(emptyList<String>(), DownloadConversionPlan(copied).hardwareDecodingArguments(av1))
    }

    @Test
    fun `a vertical video is measured by its width`() {
        fun vertical(width: Int, height: Int) =
            anime1080p.copy(streams = listOf(ProbedStream(0, "video", "hevc", width = width, height = height)))
        val upTo720p = plan(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL, maxHeight = 720)

        assertNull(upTo720p.outputArguments(vertical(720, 1280)))
        assertTrue(SCALE_TO_720 in upTo720p.encodedVideoArguments(vertical(1080, 1920))!!)
    }

    @Test
    fun `quality scales the bitrate`() {
        val small =
            ConversionTarget(DownloadContainer.MKV, DownloadVideoCodec.H264, quality = DownloadConversionQuality.SMALL)
        val arguments = DownloadConversionPlan(small).encodedVideoArguments(anime1080p)!!

        assertEquals("3000000", arguments[arguments.indexOf("-b:v") + 1])
    }

    @Test
    fun `AAC audio re-encodes only the tracks that aren't AAC`() {
        val target =
            ConversionTarget(DownloadContainer.MKV, DownloadVideoCodec.ORIGINAL, audio = DownloadAudioFormat.AAC)
        val arguments = DownloadConversionPlan(target).outputArguments(anime1080p)!!.joinToString(" ")

        assertTrue("-c:v copy" in arguments, arguments)
        assertTrue("-c:a:0 aac -b:a:0 192k -c:a:1 copy" in arguments, arguments)
    }

    @Test
    fun `automatic only re-encodes video the device can't decode`() {
        val automatic = ConversionTarget.of(
            DownloadConversionPreset.AUTOMATIC,
            custom = ConversionTarget(DownloadContainer.MP4, DownloadVideoCodec.H265),
        )
        val av1 = anime1080p.copy(streams = listOf(ProbedStream(0, "video", "av1", height = 1080)))

        assertNull(DownloadConversionPlan(automatic) { true }.outputArguments(av1))
        val arguments = DownloadConversionPlan(automatic) { false }.encodedVideoArguments(av1)!!
        assertTrue("h264_mediacodec" in arguments)
        assertTrue("matroska" in DownloadConversionPlan(automatic) { false }.outputArguments(av1)!!)
    }

    @Test
    fun `parses ffprobe output`() {
        val output = """
            {"streams": [
                {"index": 0, "codec_type": "video", "codec_name": "h264", "height": 720},
                {"index": 1, "codec_type": "video", "codec_name": "hevc", "pix_fmt": "yuv420p10le",
                 "side_data_list": [{"side_data_type": "DOVI configuration record"}]}
             ],
             "format": {"duration": "1420.5", "bit_rate": "1200000"}}
        """.trimIndent()

        assertEquals(
            ProbedMedia(
                1420.5,
                1_200_000,
                listOf(
                    ProbedStream(0, "video", "h264", height = 720),
                    ProbedStream(1, "video", "hevc", pixelFormat = "yuv420p10le", isHdr = true),
                ),
            ),
            DownloadConversionPlan.parse(output),
        )
    }

    private companion object {
        const val SCALE_TO_720 = "scale='if(gt(iw,ih),-2,720)':'if(gt(iw,ih),720,-2)'"
    }
}
