package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopRoute
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.library.LibraryJobState
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.base.delegate.ThemingDelegateImpl
import eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType
import eu.kanade.tachiyomi.ui.setting.connections.DiscordLoginActivity
import eu.kanade.tachiyomi.ui.setting.track.GoogleDriveLoginActivity
import eu.kanade.tachiyomi.ui.setting.track.TrackLoginActivity
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

class Group3UiPresentationWiringTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `ThemingDelegateImpl resolves dark mode across Light Dark and System`() {
        val delegate = ThemingDelegateImpl()
        delegate.resolveDarkTheme(ThemeMode.LIGHT, systemDark = true) shouldBe false
        delegate.resolveDarkTheme(ThemeMode.LIGHT, systemDark = false) shouldBe false
        delegate.resolveDarkTheme(ThemeMode.DARK, systemDark = false) shouldBe true
        delegate.resolveDarkTheme(ThemeMode.DARK, systemDark = true) shouldBe true
        delegate.resolveDarkTheme(ThemeMode.SYSTEM, systemDark = true) shouldBe true
        delegate.resolveDarkTheme(ThemeMode.SYSTEM, systemDark = false) shouldBe false
    }

    @Test
    fun `ExceptionFormatter and LibraryJobProgress work cleanly on pure JVM`() {
        IllegalArgumentException("bad input").formattedMessage shouldBe "IllegalArgumentException: bad input"
        val progress = LibraryJobProgress()
        progress.state.value.isRunning shouldBe false
        progress.update(
            LibraryJobState(
                isRunning = true,
                current = 3,
                total = 10,
                currentTitle = "Frieren",
            ),
        )
        progress.state.value.isRunning shouldBe true
        progress.state.value.current shouldBe 3
        progress.state.value.total shouldBe 10
        progress.state.value.currentTitle shouldBe "Frieren"
    }

    @Test
    fun `Group 3A routes and OAuth helpers instantiate cleanly with AppGraph`() {
        InjektBootstrap.initForTest(tempDir)
        val paths = AppPaths(tempDir).also { it.ensureDirectories() }
        val dbDir = File(tempDir, "sql").apply { mkdirs() }
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val settingsStore = SettingsStore(paths.settingsFile)
        val extManager = ExtensionManager(
            paths = paths,
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            localAnimeDirProvider = { paths.localAnimeDir },
            localMangaDirProvider = { paths.localMangaDir },
        )
        val network = Injekt.get<NetworkHelper>()
        sqlDelight.use {
            extrasStore.use {
                AppGraph.reinitializeForTest(paths, sqlDelight, extrasStore, settingsStore, extManager, network)
                AppGraph.resolve<MihonViewModelFactory>().shouldNotBeNull()
                TrackLoginActivity().shouldNotBeNull()
                DiscordLoginActivity().shouldNotBeNull()
                GoogleDriveLoginActivity().shouldNotBeNull()

                DesktopRoute.CustomButtons.shouldNotBeNull()
                DesktopRoute.ExtensionStores.shouldNotBeNull()
                DesktopRoute.MpvEditor.shouldNotBeNull()
                val deepLink = DesktopRoute.DeepLink(DeepLinkScreenType.ANIME, "Frieren")
                deepLink.type shouldBe DeepLinkScreenType.ANIME
                deepLink.query shouldBe "Frieren"
            }
        }
    }
}
