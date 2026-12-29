package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import android.widget.Toast
import com.google.android.gms.cast.MediaLoadRequestData
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.toast
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore

/** How queued episodes are sent: where they were left, with a working link and again when the receiver refuses them. */
@OptIn(ExperimentalCoroutinesApi::class)
class DirectCastSendingTest {

    private val main = newSingleThreadContext("main")
    private val tv = FakeCastReceiver()
    private lateinit var controller: DirectCastController

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(main)
        mockkStatic("eu.kanade.tachiyomi.util.system.NetworkExtensionsKt")
        mockkStatic("eu.kanade.tachiyomi.util.system.ToastExtensionsKt")
        mockkConstructor(EpisodeCastSender::class)
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        every { any<Context>().isOnline() } returns true
        every { any<Context>().toast(any<StringResource>(), any(), any()) } returns
            mockk<Toast>()
        coEvery { anyConstructed<EpisodeCastSender>().linkWorks(any()) } returns true
        coEvery { anyConstructed<EpisodeCastSender>().savedPositionMs(any()) } returns null
        controller = DirectCastController(context, PlayerPreferences(InMemoryPreferenceStore()))
    }

    @AfterEach
    fun tearDown() {
        controller.closeWith(main)
        tv.close()
        unmockkAll()
        Dispatchers.resetMain()
        main.close()
    }

    @Test
    fun `a refused episode plays from another server without being picked again`() = runBlocking {
        queueEpisodes("one", "two")
        tv.refusedVideos += listOf("two", "two-fresh")
        retriesWith("two-fresh", "two-other")

        controller.skipToNext()

        assertEquals(listOf("one", "two", "two-fresh", "two-other"), sentVideos())
        assertEquals("two-other", controller.queue.value.current?.contentId)
        assertEquals(2, controller.queue.value.items.size)
        assertFalse(controller.isRetrying.value)
    }

    @Test
    fun `an episode no server can play is marked and the queue goes on`() = runBlocking {
        queueEpisodes("one", "two", "three")
        tv.refusedVideos += "two"
        retriesWith()

        assertThrows(CastVideoRefusedException::class.java) { runBlocking { controller.skipToNext() } }

        withTimeout(5_000) { controller.queue.first { it.current?.contentId == "three" } }
        val queue = controller.queue.value
        assertEquals(listOf("two"), queue.items.filter { it.id in queue.failedIds }.map { it.contentId })
        assertEquals(3, queue.items.size)
    }

    @Test
    fun `going back to an episode continues where it was left`() = runBlocking {
        queueEpisodes("one", "two")
        controller.skipToNext()
        coEvery { anyConstructed<EpisodeCastSender>().savedPositionMs(1) } returns 390_000

        controller.skipToPrevious()

        assertEquals(listOf("one", "two", "one"), sentVideos())
        assertEquals(390.0, tv.loads.last().getValue("currentTime").jsonPrimitive.double)
    }

    @Test
    fun `an expired link is replaced before the receiver gets it`() = runBlocking {
        queueEpisodes("one", "two")
        coEvery { anyConstructed<EpisodeCastSender>().linkWorks("two") } returns false
        coEvery { anyConstructed<EpisodeCastSender>().freshRequest(2) } returns request("two-fresh", episodeId = 2)

        controller.skipToNext()

        assertEquals(listOf("one", "two-fresh"), sentVideos())
        coVerify(exactly = 0) { anyConstructed<EpisodeCastSender>().retryRequest(any(), any()) }
    }

    private suspend fun queueEpisodes(vararg contentIds: String) {
        controller.connect(DirectCastDevice(id = "tv", name = "TV", host = "127.0.0.1", port = tv.port))
        contentIds.forEachIndexed { index, contentId ->
            val request = loadRequest(contentId, episodeId = index + 1L)
            if (index == 0) controller.play(request) else controller.enqueue(request)
        }
    }

    private fun retriesWith(vararg contentIds: String) {
        val requests = contentIds.map { request(it, episodeId = 2) }
        coEvery { anyConstructed<EpisodeCastSender>().retryRequest(2, any()) } returnsMany requests + null
    }

    private fun request(contentId: String, episodeId: Long): MediaLoadRequestData = mockk {
        every { toJson().toString() } returns loadRequest(contentId, episodeId)
    }

    private fun loadRequest(contentId: String, episodeId: Long) =
        """{"media":{"contentId":"$contentId","customData":{"episodeId":$episodeId}}}"""

    private fun sentVideos() =
        tv.loads.map { it.getValue("media").jsonObject.getValue("contentId").jsonPrimitive.content }
}
