package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.DataInputStream

class CastV2ProtocolTest {

    @Test
    fun `cast message encodes the required proto2 enums even though they are zero`() {
        val message = CastV2Message(
            sourceId = "s",
            destinationId = "d",
            namespace = "n",
            payloadUtf8 = "{}",
        )

        // Hand-encoded cast_channel.proto: receivers reject frames missing the required fields 1 and 5.
        val expected = byteArrayOf(
            0x08, 0x00, // protocol_version = CASTV2_1_0
            0x12, 0x01, 's'.code.toByte(),
            0x1A, 0x01, 'd'.code.toByte(),
            0x22, 0x01, 'n'.code.toByte(),
            0x28, 0x00, // payload_type = STRING
            0x32, 0x02, '{'.code.toByte(), '}'.code.toByte(),
        )
        assertArrayEquals(expected, CastV2Message.encode(message))
    }

    @Test
    fun `frames round trip with a big-endian length prefix`() {
        val message = CastV2Message(
            sourceId = "sender-1",
            destinationId = CastV2Protocol.RECEIVER_ID,
            namespace = CastV2Protocol.NS_RECEIVER,
            payloadUtf8 = CastV2Protocol.launch(requestId = 3),
        )
        val out = ByteArrayOutputStream()
        CastV2Message.writeFrame(out, message)
        val bytes = out.toByteArray()

        val bodyLength = CastV2Message.encode(message).size
        assertEquals(bodyLength, ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF))
        assertEquals(message, CastV2Message.readFrame(DataInputStream(bytes.inputStream())))
    }

    @Test
    fun `load sends the Google Cast SDK request as is, addressed to our receiver session`() {
        // What MediaLoadRequestData.toJson() produces for a proxied HLS episode with one subtitle.
        val sdkRequest = """
            {"media":{"contentId":"http://192.168.0.10:39213/token/aHR0cHM/index.m3u8","streamType":"BUFFERED",
            "contentType":"application/x-mpegURL","metadata":{"metadataType":1,"title":"Show","subtitle":"Episode 3"},
            "tracks":[{"trackId":0,"type":"TEXT","subtype":"SUBTITLES","trackContentId":"https://subs/en.vtt",
            "name":"English"}],"customData":{"episodeId":42,"sourceId":7}},
            "autoplay":true,"currentTime":61.5,"activeTrackIds":[0],"requestId":0}
        """.trimIndent()

        val load = parse(CastV2Protocol.load(requestId = 7, sessionId = "app-session", loadRequest = sdkRequest))
        val media = load["media"]!!.jsonObject

        assertEquals("LOAD", load.str("type"))
        assertEquals(7, load["requestId"]!!.jsonPrimitive.int, "our request id replaces the SDK's placeholder")
        assertEquals("app-session", load.str("sessionId"))
        assertEquals(61.5, load["currentTime"]!!.jsonPrimitive.content.toDouble())
        assertEquals("http://192.168.0.10:39213/token/aHR0cHM/index.m3u8", media.str("contentId"))
        assertEquals("https://subs/en.vtt", media["tracks"]!!.jsonArray.single().jsonObject.str("trackContentId"))
        assertEquals(42, media["customData"]!!.jsonObject["episodeId"]!!.jsonPrimitive.int)
    }

    @Test
    fun `android ARGB colors become cast RRGGBBAA`() {
        assertEquals("#FFFFFFFF", CastV2Protocol.cssColor(0xFFFFFFFF.toInt()))
        assertEquals("#00000000", CastV2Protocol.cssColor(0x00000000))
        assertEquals("#11223380", CastV2Protocol.cssColor(0x80112233.toInt()))
    }

    @Test
    fun `receiver status lists running apps and volume`() {
        val status = CastV2Protocol.receiverStatus(
            parse(
                """
                {"requestId":2,"status":{"applications":[{"appId":"CC1AD845","displayName":"Default Media Receiver",
                "sessionId":"sess-1","transportId":"web-5","namespaces":[{"name":"urn:x-cast:com.google.cast.media"}]}],
                "volume":{"level":0.4,"muted":false}},"type":"RECEIVER_STATUS"}
                """,
            ),
        )

        assertEquals("web-5", status.app(CastV2Protocol.DEFAULT_MEDIA_RECEIVER_APP_ID)?.transportId)
        assertEquals(0.4, status.volumeLevel)
    }

    @Test
    fun `media status parses player state, position and metadata`() {
        val statuses = CastV2Protocol.mediaStatuses(
            parse(
                """
                {"type":"MEDIA_STATUS","requestId":0,"status":[{"mediaSessionId":4,"playerState":"PLAYING",
                "currentTime":12.5,"activeTrackIds":[1],"media":{"duration":596.4,"customData":{"episodeId":42},
                "metadata":{"title":"Big Buck Bunny","images":[{"url":"https://img"}]}}}]}
                """,
            ),
        )

        val status = statuses.single()
        assertEquals(4, status.mediaSessionId)
        assertEquals(CastV2Protocol.PlayerState.PLAYING, status.playerState)
        assertEquals(12.5, status.currentTimeSeconds)
        assertEquals(596.4, status.durationSeconds)
        assertEquals(listOf(1L), status.activeTrackIds)
        assertEquals("https://img", status.imageUrl)
        assertEquals(42, status.customData!!["episodeId"]!!.jsonPrimitive.int)
    }

    private fun parse(payload: String): JsonObject = Json.parseToJsonElement(payload.trimIndent()).jsonObject

    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content
}
