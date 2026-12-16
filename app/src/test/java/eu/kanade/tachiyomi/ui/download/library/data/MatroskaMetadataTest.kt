package eu.kanade.tachiyomi.ui.download.library.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MatroskaMetadataTest {
    @Test
    fun `reads the tracks listed after other elements`() {
        val video = element(0xAE, element(0x83, 1) + element(0x86, "V_MPEGH/ISO/HEVC") + resolution(1920, 1080))
        val audio = element(0xAE, element(0x83, 2) + element(0x86, "A_AAC"))
        val subtitles = element(0xAE, element(0x83, 17))
        val tracks = element(0x1654AE6B, video + audio + subtitles + subtitles)
        val file = element(0x1A45DFA3, ByteArray(5)) + element(0x18538067, element(0xEC, ByteArray(40)) + tracks)

        val metadata = readMatroskaMetadata(file.inputStream())

        assertEquals(1920, metadata?.width)
        assertEquals(1080, metadata?.height)
        assertEquals("video/hevc", metadata?.videoMime)
        assertEquals("audio/mp4a-latm", metadata?.audioMime)
        assertEquals(1, metadata?.videoTrackCount)
        assertEquals(1, metadata?.audioTrackCount)
        assertEquals(2, metadata?.subtitleTrackCount)
    }

    @Test
    fun `finds nothing in other files or without tracks`() {
        assertNull(readMatroskaMetadata(ByteArray(64).inputStream()))
        assertNull(readMatroskaMetadata(element(0x18538067, element(0xEC, ByteArray(8))).inputStream()))
    }

    private fun resolution(width: Int, height: Int) =
        element(0xE0, element(0xB0, width.twoBytes()) + element(0xBA, height.twoBytes()))

    private fun element(id: Long, value: Int) = element(id, byteArrayOf(value.toByte()))

    private fun element(id: Long, text: String) = element(id, text.toByteArray())

    private fun element(id: Long, content: ByteArray): ByteArray {
        val idBytes = id.toBigInteger().toByteArray().dropWhile { it == 0.toByte() }.toByteArray()
        return idBytes + (0x4000 or content.size).twoBytes() + content
    }

    private fun Int.twoBytes() = byteArrayOf((this shr 8).toByte(), toByte())
}
