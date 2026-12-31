package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.connection.LanAddress
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.PasswordTries
import eu.kanade.tachiyomi.data.watchparty.connection.RoomClient
import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.connection.RoomServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomStream
import eu.kanade.tachiyomi.data.watchparty.connection.SecureChannel
import eu.kanade.tachiyomi.data.watchparty.connection.VideoTunnel
import eu.kanade.tachiyomi.data.watchparty.connection.WayIn
import eu.kanade.tachiyomi.data.watchparty.connection.WrongHostException
import eu.kanade.tachiyomi.data.watchparty.connection.WrongPasswordException
import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.RemovalReason
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyCodec
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.random.Random

@Timeout(30)
class RoomConnectionsTest {
    private val keys = RoomKeys.generate()
    private val room = HostedRoom(keys.roomId, "Friday", "host", "Host", RoomSettings(approveJoins = false)) { 0 }
    private val left = CountDownLatch(1)
    private val ways = ConcurrentHashMap<String, WayIn>()
    private var server: RoomServer? = null

    private fun start(password: String = ""): RoomServer {
        lateinit var started: RoomServer
        started = RoomServer(
            keys,
            SecureChannel.accessKey(password, keys.roomId),
            onMessage = { id, message ->
                synchronized(room) { room.onMessage(id, message) }
                    .forEach { started.send(it.participantId, it.message) }
            },
            onDisconnected = { left.countDown() },
            onArrived = { id, way -> ways[id] = way },
            onLook = { HostMessage.Glimpse(RoomListing("Friday", "Ana", people = 2, places = 8)) },
            isTaken = { synchronized(room) { room.isTaken(it) } },
            mayRejoin = { synchronized(room) { room.mayRejoin(it) } },
            mayWatch = { it.rejoinToken == "allowed" },
            videoAddress = "127.0.0.1",
        )
        started.start()
        server = started
        return started
    }

    @AfterEach
    fun stop() {
        server?.close()
    }

    private fun join(id: String, password: String = "", roomId: String = keys.roomId): RoomClient =
        RoomClient.connect(lan(), roomId, SecureChannel.accessKey(password, roomId))
            .apply { send(ParticipantMessage.Join(id, null, id)) }

    private fun lan() = LanAddress("127.0.0.1", server!!.port)

    private inline fun <reified T : HostMessage> RoomClient.await(): T {
        while (true) (receive() as? T)?.let { return it }
    }

    @Test
    fun `what one participant writes reaches the others`() {
        start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        val luis = join("luis").apply { await<HostMessage.Welcome>() }
        ana.send(ParticipantMessage.Chat("Hello 👋"))

        val chat = luis.await<HostMessage.Chat>()
        assertEquals("ana" to "Hello 👋", chat.participantId to chat.text)
        ana.close()
        assertTrue(left.await(5, TimeUnit.SECONDS))
    }

    @Test
    fun `a device can look into the room without entering`() {
        start()
        val visitor = RoomClient.connect(lan(), keys.roomId, SecureChannel.accessKey("", keys.roomId))
        visitor.send(ParticipantMessage.Look)
        assertEquals(2, (visitor.receive() as HostMessage.Glimpse).listing.people)
        assertThrows(IOException::class.java) { visitor.receive() }
        assertTrue(ways.isEmpty())
        assertEquals(1, room.room.participants.size)
    }

    @Test
    fun `the host knows how each one came`() {
        val through = WayIn.Through(PartyServer.Public)
        val listener = ServerSocket(0)
        start()
        join("ana").await<HostMessage.Welcome>()
        val guest = Socket("127.0.0.1", listener.localPort)
        server!!.serve(RoomStream.of(listener.accept()), through)
        val channel = SecureChannel.join(
            guest.getInputStream(),
            guest.getOutputStream(),
            keys.roomId,
            SecureChannel.accessKey("", keys.roomId),
            guest,
        )
        channel.send(WatchPartyCodec.encode(ParticipantMessage.Join("luis", null, "Luis")))
        channel.receive()
        assertEquals(mapOf("ana" to WayIn.SameNetwork, "luis" to through), ways.toMap())
        listener.close()
    }

    @Test
    fun `the password is needed`() {
        start(password = "secret")
        assertTrue(join("ana", "secret").receive() is HostMessage.Welcome)
        assertThrows(WrongPasswordException::class.java) { join("luis", "guess").receive() }
        assertThrows(WrongPasswordException::class.java) { join("eva").receive() }
    }

    @Test
    fun `a wrong password is told right away, also to whoever already sent something`() {
        start(password = "secret")
        repeat(5) {
            val luis = join("luis", "guess").apply { repeat(20) { send(ParticipantMessage.Ping(it.toLong())) } }
            // Time enough for the host to have closed with everything unread.
            Thread.sleep(200)
            assertThrows(WrongPasswordException::class.java) { luis.receive() }
            luis.close()
        }
    }

    @Test
    fun `only a few passwords can be tried`() {
        start(password = "secret")
        val wrongKey = SecureChannel.accessKey("guess", keys.roomId)
        val answered = AtomicInteger()
        List(48) {
            thread {
                try {
                    RoomClient.connect(lan(), keys.roomId, wrongKey)
                        .apply { send(ParticipantMessage.Join("ana", null, "ana")) }
                        .receive()
                } catch (_: WrongPasswordException) {
                    answered.incrementAndGet()
                } catch (_: IOException) {
                    // It wasn't even looked at.
                }
            }
        }.forEach(Thread::join)
        assertEquals(PasswordTries.TRIES_AT_ONCE, answered.get())
    }

    @Test
    fun `another device can't pose as the host`() {
        start()
        assertThrows(WrongHostException::class.java) { join("ana", roomId = RoomKeys.generate().roomId) }
    }

    @Test
    fun `whoever uses the id of the host can't do anything with it`() {
        start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        val impostor = join("host")
        // Without waiting for the answer, as an app made for this would do.
        runCatching {
            impostor.send(ParticipantMessage.Rename("Eve"))
            impostor.send(ParticipantMessage.Chat("I'm the host"))
        }
        assertThrows(IOException::class.java) { while (true) impostor.receive() }

        ana.send(ParticipantMessage.Chat("Hello"))
        assertEquals("Hello", ana.await<HostMessage.Chat>().text)
        assertEquals("Host", room.room.participants.first().name)
    }

    @Test
    fun `whoever sends without end is cut, and the others go on`() {
        start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        val noisy = join("noisy").apply { await<HostMessage.Welcome>() }
        assertThrows(IOException::class.java) { repeat(100_000) { noisy.send(ParticipantMessage.Ping(0)) } }

        ana.send(ParticipantMessage.Chat("Hello"))
        assertEquals("Hello", ana.await<HostMessage.Chat>().text)
    }

    @Test
    fun `garbage doesn't stop the room`() {
        start()
        Socket("127.0.0.1", server!!.port).use { it.getOutputStream().write(ByteArray(500) { 7 }) }
        assertTrue(join("ana").receive() is HostMessage.Welcome)
    }

    @Test
    fun `a connected participant keeps its place`() {
        start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        val another = join("ana")
        assertEquals(HostMessage.Removed(RemovalReason.Refused), another.receive())
        assertThrows(IOException::class.java) { another.receive() }
        ana.send(ParticipantMessage.Ping(5))
        assertEquals(5, ana.await<HostMessage.Pong>().sentAtMillis)
    }

    @Test
    fun `whoever goes silent is nudged before being taken for lost`() {
        start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        repeat(2) { ana.await<HostMessage.StillThere>() }
        assertEquals(1, left.count)
    }

    @Test
    fun `whoever changes networks comes back before the old connection is lost`() {
        start()
        val token = join("ana").await<HostMessage.Welcome>().rejoinToken
        val back = RoomClient.connect(lan(), keys.roomId, SecureChannel.accessKey("", keys.roomId))
        back.send(ParticipantMessage.Join("ana", token, "ana"))
        back.await<HostMessage.Welcome>()
        assertFalse(left.await(1, TimeUnit.SECONDS))
        back.send(ParticipantMessage.Ping(5))
        assertEquals(5, back.await<HostMessage.Pong>().sentAtMillis)
    }

    /** What a player gets through the tunnel of a participant with [token]. */
    private fun watch(
        token: String,
        video: ByteArray,
    ): ByteArray = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).use { videoServer ->
        thread(isDaemon = true) {
            runCatching {
                videoServer.accept().use {
                    it.getInputStream().read()
                    it.getOutputStream().write(video)
                }
            }
        }
        // The same port at another address, as both ends are the same device here.
        VideoTunnel({
            RoomStream.connect(lan(), 1_000)
        }, keys.roomId, ByteArray(0), "ana", { token }, address = "::1").use { tunnel ->
            tunnel.open(videoServer.localPort)
            Socket("::1", videoServer.localPort).use {
                it.getOutputStream().write(1)
                it.getInputStream().readBytes()
            }
        }
    }

    @Test
    fun `the video arrives whole through the tunnel, only with permission`() {
        start()
        val video = Random(1).nextBytes(3_000_000)
        assertArrayEquals(video, watch("allowed", video))
        assertEquals(0, watch("guess", video).size)
    }

    @Test
    fun `closing the room also closes who was still entering`() {
        val room = start()
        Socket("127.0.0.1", room.port).use { silent ->
            silent.soTimeout = 5_000
            // Time for the host to attend it, as it says nothing.
            Thread.sleep(300)
            room.close()
            assertEquals(-1, silent.getInputStream().read())
        }
    }

    @Test
    fun `whoever leaves without trying a password doesn't use up the tries`() {
        val room = start(password = "secret")
        repeat(PasswordTries.TRIES_AT_ONCE + 2) {
            RoomClient.connect(lan(), keys.roomId, SecureChannel.accessKey("", keys.roomId)).close()
            Thread.sleep(20)
        }
        join("ana", password = "secret").await<HostMessage.Welcome>()
        room.close()
    }

    @Test
    fun `everyone in the room is told its servers`() {
        val room = start()
        val ana = join("ana").apply { await<HostMessage.Welcome>() }
        synchronized(this.room) { this.room.useServers(listOf("a", "p")) }
            .forEach { room.send(it.participantId, it.message) }
        val told = generateSequence { ana.await<HostMessage.RoomChanged>().room.servers }
        assertEquals(listOf("a", "p"), told.first(List<String>::isNotEmpty))
        assertEquals(listOf("a", "p"), join("luis").await<HostMessage.Welcome>().room.servers)
    }
}
