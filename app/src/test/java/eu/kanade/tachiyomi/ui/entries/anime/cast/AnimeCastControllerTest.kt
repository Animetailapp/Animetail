package eu.kanade.tachiyomi.ui.entries.anime.cast

import android.content.Context
import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.framework.CastSession
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import mihon.app.di.appGraph
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

class AnimeCastControllerTest {

    private val context = mockk<Context>()
    private val castManager = mockk<CastManager>()
    private val sendState = mockk<CastSendState>(relaxed = true)
    private val episodes = listOf(mockk<CastEpisode>())
    private val onDispatched = {}

    private var onDevicePicked: ((CastSession) -> Unit)? = null

    @BeforeEach
    fun setUp() {
        // The Cast SDK calls these Android statics while its classes load, and the android.jar stubs throw.
        mockkStatic(SystemClock::class, TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        every { SystemClock.elapsedRealtime() } returns 0L
        mockkStatic("mihon.app.di.AppGraphUtilsKt", "eu.kanade.tachiyomi.ui.player.cast.CastConnectionKt")
        every { castManager.backend } returns CastBackend.GOOGLE_CAST
        every { castWhenConnected(any(), any()) } answers { onDevicePicked = secondArg() }
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(SystemClock::class, TextUtils::class)
        unmockkStatic("mihon.app.di.AppGraphUtilsKt", "eu.kanade.tachiyomi.ui.player.cast.CastConnectionKt")
    }

    private fun controller(customPicker: Boolean): AnimeCastController {
        every { context.appGraph.playerPreferences.googleCastCustomPicker().get() } returns customPicker
        every { context.appGraph.playerPreferences.enableDlnaCast().get() } returns false
        return AnimeCastController(context, castManager, sendState)
    }

    private fun verifySent(times: Int) = verify(exactly = times) {
        sendState.send(episodes, video = any(), ask = any(), onDispatched = onDispatched)
    }

    @Test
    fun `dismissing Google's picker sends nothing`() {
        controller(customPicker = false).send(episodes, onDispatched = onDispatched)

        // Backing out of the dialog never runs the connection callback.
        verify(exactly = 1) { castWhenConnected(context, any()) }
        verifySent(times = 0)
    }

    @Test
    fun `the episodes are sent once a device is picked in Google's picker`() {
        controller(customPicker = false).send(episodes, onDispatched = onDispatched)

        onDevicePicked?.invoke(mockk())

        verifySent(times = 1)
    }

    @Test
    fun `dismissing the cast sheet drops the episodes`() {
        val controller = controller(customPicker = true)
        controller.send(episodes, onDispatched = onDispatched)

        controller.dismissDevicePicker()
        controller.connected = ConnectedCast.GOOGLE_CAST
        controller.onConnectionChanged()

        verifySent(times = 0)
    }

    @Test
    fun `a chosen video waits for a device and goes with its episode`() {
        val controller = controller(customPicker = true)
        val anime = mockk<Anime>()
        val episode = mockk<Episode>()
        val video = mockk<Video>()
        fun verifyVideoSent(times: Int) = verify(exactly = times) {
            sendState.send(listOf(CastEpisode(anime, episode)), video, any(), any(), onDispatched)
        }

        controller.send(anime, episode, video, onDispatched)

        assertTrue(controller.showDevicePicker)
        verifyVideoSent(times = 0)

        controller.connected = ConnectedCast.GOOGLE_CAST
        controller.onConnectionChanged()

        assertFalse(controller.showDevicePicker)
        verifyVideoSent(times = 1)
        verify(exactly = 0) { castWhenConnected(any(), any()) }
    }
}
