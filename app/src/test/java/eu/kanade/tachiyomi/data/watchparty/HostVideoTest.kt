package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.connection.VideoTunnel
import eu.kanade.tachiyomi.data.watchparty.room.Delivery
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.sharing.toAvailable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HostVideoTest {
    private val video = HostMessage.SharedVideo(port = 40_000, path = "/file/abc", fileSizeBytes = 10)
    private val room = HostedRoom("room", "Friday", "host", "Host", RoomSettings(approveJoins = false)) { 0 }

    private fun join(id: String) = room.onMessage(id, ParticipantMessage.Join(id, null, "Name of $id"))

    private fun ask(id: String) = room.onMessage(id, ParticipantMessage.AskForVideo)

    @Test
    fun `only those the host accepts get the video`() {
        join("ana")
        join("luis")
        room.shareVideo(video)
        assertTrue(ask("ana").isEmpty())
        assertEquals(listOf(Delivery("ana", video)), room.answerVideoRequest("ana", accept = true))

        ask("luis")
        assertEquals(
            listOf(Delivery("luis", HostMessage.VideoRefused)),
            room.answerVideoRequest("luis", accept = false),
        )
        val next = video.copy(path = "/file/def")
        assertEquals(listOf(Delivery("ana", next)), room.shareVideo(next))
    }

    @Test
    fun `strangers and those who left don't get it`() {
        ask("stranger")
        assertTrue(room.answerVideoRequest("stranger", accept = true).isEmpty())

        join("ana")
        ask("ana")
        room.answerVideoRequest("ana", accept = true)
        room.expel("ana")
        assertTrue(room.shareVideo(video).isEmpty())
    }

    @Test
    fun `whoever stops asking doesn't get it, even if it was accepted`() {
        val stop = ParticipantMessage.StopAskingForVideo
        join("ana")
        ask("ana")
        room.onMessage("ana", stop)
        assertTrue(room.videoRequests.isEmpty())

        ask("ana")
        room.answerVideoRequest("ana", accept = true)
        room.onMessage("ana", stop)
        assertFalse(room.hasVideoViewers)
        assertTrue(room.shareVideo(video).isEmpty())
    }

    @Test
    fun `nothing is delivered while there is nothing to share`() {
        join("ana")
        room.shareVideo(video)
        room.shareVideo(null)
        ask("ana")
        assertTrue(room.answerVideoRequest("ana", accept = true).isEmpty())
    }

    @Test
    fun `the servers of the host only open for those it accepted`() {
        val welcome = join("ana").first().message as HostMessage.Welcome
        room.shareVideo(video)
        val request = ParticipantMessage.OpenVideo("ana", welcome.rejoinToken, video.port)
        assertFalse(room.mayWatch(request))
        ask("ana")
        room.answerVideoRequest("ana", accept = true)
        assertTrue(room.mayWatch(request))
        assertFalse(room.mayWatch(request.copy(port = 22)))
        assertFalse(room.mayWatch(request.copy(rejoinToken = "guess")))
        room.shareVideo(null)
        assertFalse(room.mayWatch(request))
        room.shareVideo(video)
        room.expel("ana")
        assertFalse(room.mayWatch(request))
    }

    @Test
    fun `a message can't lead to another device`() {
        val url = "http://${VideoTunnel.VIDEO_ADDRESS}:40000/file/abc"
        assertEquals(url, video.toAvailable("Title")?.request?.url)
        assertNull(video.copy(port = 80).toAvailable("Title"))
        assertNull(video.copy(path = "@evil.com/").toAvailable("Title"))
        val disguised = video.copy(path = "//evil.com/video").toAvailable("Title")
        assertTrue(disguised!!.request.url.startsWith("http://${VideoTunnel.VIDEO_ADDRESS}:40000/"))
    }
}
