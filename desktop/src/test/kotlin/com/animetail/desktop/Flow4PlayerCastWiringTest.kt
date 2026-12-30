package com.animetail.desktop

import aniyomi.core.common.torrent.TorrentPreferences
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.DlnaCastService
import com.animetail.desktop.player.LanStreamRelay
import com.animetail.desktop.player.TorrentStreamService
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.opdetect.EpisodeAudioReader
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.ExternalIntents
import eu.kanade.tachiyomi.ui.player.PlayerObserver
import eu.kanade.tachiyomi.ui.player.PlayerUtils
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.PlayerWindowLayoutObserver
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastServerRetry
import eu.kanade.tachiyomi.ui.player.cast.HlsFormatProbe
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot
import eu.kanade.tachiyomi.ui.player.cast.components.queue.toSummary
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaAutoAdvance
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaMedia
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPlayback
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaQueue
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaQueueItem
import eu.kanade.tachiyomi.ui.player.loader.HosterCacheStore
import eu.kanade.tachiyomi.ui.player.loader.HosterStateWriter
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideoStore
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracksStore
import eu.kanade.tachiyomi.ui.player.loader.SourceServerNames
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.player.utils.AniSkipApi
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils
import eu.kanade.tachiyomi.ui.player.utils.IndexedSegment
import eu.kanade.tachiyomi.ui.player.utils.PlayerVideoTrack
import eu.kanade.tachiyomi.ui.player.utils.RememberedTrack
import eu.kanade.tachiyomi.ui.player.utils.TrackSelect
import eu.kanade.tachiyomi.ui.player.utils.VideoAspectMpv
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow4PlayerCastWiringTest {
    @Test
    fun appGraphResolvesPlayerCastOpdetectAndTorrentStackEndToEnd() = runBlocking {
        val tempRoot = Files.createTempDirectory("animetail-flow4-test").toFile()
        val paths = AppPaths(tempRoot)
        InjektBootstrap.init(paths)
        val sqlDelight = AndroidSqlDelightStore(tempRoot)
        val extrasStore = DesktopExtrasStore(File(tempRoot, "desktop_extras.db"))
        try {
            val settingsStore = SettingsStore(paths.settingsFile)
            val extManager = ExtensionManager(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                localAnimeDirProvider = { paths.localAnimeDir },
                localMangaDirProvider = { paths.localMangaDir },
            )
            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                settingsStore = settingsStore,
                extensionManager = extManager,
                networkHelper = Injekt.get<NetworkHelper>(),
                json = Injekt.get<Json>(),
            )

            // All 6 player preference stores resolve cleanly
            assertNotNull(AppGraph.resolve<PlayerPreferences>())
            assertNotNull(AppGraph.resolve<AudioPreferences>())
            assertNotNull(AppGraph.resolve<SubtitlePreferences>())
            assertNotNull(AppGraph.resolve<DecoderPreferences>())
            assertNotNull(AppGraph.resolve<GesturePreferences>())
            assertNotNull(AppGraph.resolve<CastSubtitlePreferences>())

            // Torrent, opdetect, Cast & player helper singletons resolve cleanly
            assertNotNull(AppGraph.resolve<TorrentServerApi>())
            assertNotNull(AppGraph.resolve<TorrentPreferences>())
            assertNotNull(AppGraph.resolve<TorrentServerUtils>())
            assertNotNull(AppGraph.resolve<TorrentStreamService>())
            assertNotNull(AppGraph.resolve<EpisodeAudioReader>())
            assertNotNull(AppGraph.resolve<OpeningEndingDetectionJob>())
            assertNotNull(AppGraph.resolve<CastManager>())
            assertNotNull(AppGraph.resolve<DlnaCastService>())
            assertNotNull(AppGraph.resolve<LanStreamRelay>())
            assertNotNull(AppGraph.resolve<DlnaPlayback>())
            assertNotNull(AppGraph.resolve<CastProgressSync>())
            assertNotNull(AppGraph.resolve<GoogleCastServerRetry>())
            assertNotNull(AppGraph.resolve<EpisodeCastSender>())
            assertNotNull(AppGraph.resolve<DirectCastController>())
            assertNotNull(AppGraph.resolve<HlsFormatProbe>())
            assertNotNull(AppGraph.resolve<PlayerWindowLayoutObserver>())
            assertNotNull(AppGraph.resolve<PlayerObserver>())
            assertNotNull(AppGraph.resolve<HosterStateWriter>())
            assertNotNull(AppGraph.resolve<TrackSelect>())
            assertNotNull(AppGraph.resolve<AniSkipApi>())
            assertNotNull(AppGraph.resolve<HosterCacheStore>())
            assertNotNull(AppGraph.resolve<SourceServerNames>())
            assertNotNull(AppGraph.resolve<LastPlayedVideoStore>())
            assertNotNull(AppGraph.resolve<RememberedTracksStore>())

            // Seed anime, episodes, and custom button in temp AndroidSqlDelightStore
            val animeId = sqlDelight.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 42L,
                    url = "/anime/flow4",
                    title = "Flow 4 Test Anime",
                    favorite = true,
                ),
            )
            sqlDelight.upsertEpisodesByAnimeId(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/ep/1", name = "Episode 1", episodeNumber = 1.0),
                    EpisodeItem(animeId = animeId, url = "/ep/2", name = "Episode 2", episodeNumber = 2.0),
                ),
            )
            sqlDelight.upsertCustomButton(
                CustomButtonItem(name = "Toggle Deband", content = "cycle deband"),
            )

            // Resolve PlayerViewModel through MihonViewModelFactory
            val vm = AppGraph.resolve<MihonViewModelFactory>().create<PlayerViewModel>()
            assertEquals(2, vm.loadEpisodesForAnime(animeId).size)
            val customButtons = vm.loadCustomButtons()
            // Includes Android's pre-seeded "+85 s" button from custom_buttons.sq plus "Toggle Deband"
            assertEquals(2, customButtons.size)
            assertTrue(customButtons.any { it.name == "+85 s" })
            assertTrue(customButtons.any { it.name == "Toggle Deband" })
            assertTrue(vm.loadEpisodeSegments(animeId).isEmpty())

            // Exercise playback state & AV1 cast filtering
            vm.setMediaTitles("Flow 4 Test Anime", "Episode 1")
            vm.setSpeed(1.5)
            assertEquals(1.5, vm.state.value.currentSpeed, 0.001)
            val castVideos = vm.prepareForCast(
                listOf(
                    Video(videoUrl = "https://example.com/a.mp4", videoTitle = "1080p AV1"),
                    Video(videoUrl = "https://example.com/b.mp4", videoTitle = "1080p H264"),
                ),
                skipAv1 = true,
            )
            assertEquals(1, castVideos.size)
            assertEquals("1080p H264", castVideos.first().videoTitle)

            // Exercise CastQueueSnapshot + summary + DLNA queue + auto-advance
            val snapshot = CastQueueSnapshot(
                played = listOf(CastQueueEntry(1, 0, "Ep 1")),
                current = CastQueueEntry(2, 1, "Ep 2"),
                upcoming = listOf(CastQueueEntry(3, 2, "Ep 3", failed = true)),
            )
            val summary = snapshot.toSummary()
            assertEquals(3, summary.totalActive)
            assertEquals(1, summary.failedCount)

            var dlnaQueue = DlnaQueue()
                .append(DlnaQueueItem(DlnaMedia(title = "Ep 1", url = "http://lan/1")))
                .append(DlnaQueueItem(DlnaMedia(title = "Ep 2", url = "http://lan/2")))
                .jumpTo(1)
            assertEquals("Ep 2", dlnaQueue.next?.media?.title)
            dlnaQueue = dlnaQueue.advance()
            assertEquals("Ep 2", dlnaQueue.current?.media?.title)
            assertTrue(DlnaAutoAdvance.isNearEnd(1180.0, 1200.0))

            // Exercise RememberedTrack, TrackSelect, VideoAspectMpv, ChapterUtils, ExternalIntents & PlayerUtils
            val tracks = listOf(
                PlayerVideoTrack(1, "English (Track 12)", "en"),
                PlayerVideoTrack(2, "Japanese", "ja"),
            )
            val remembered = RememberedTrack.of(tracks.first())
            assertEquals(1, remembered.findIn(tracks)?.id)
            assertEquals(
                1,
                AppGraph.resolve<TrackSelect>().getPreferredTrackIndex(tracks, preferredLanguages = "en")?.id,
            )
            assertEquals("1.0", VideoAspectMpv.propertiesFor(PlayerAspectMode.CROP, 16.0 / 9.0)["panscan"])
            val merged = ChapterUtils.mergeChapters(
                currentChapters = listOf(IndexedSegment("Intro", 0f)),
                stamps = listOf(TimeStamp(85.0, 175.0, "Opening", ChapterType.Opening)),
                duration = 1440,
            )
            assertTrue(merged.any { it.chapterType == ChapterType.Opening })
            val cmd = ExternalIntents.buildCommand(
                "mpv",
                "https://example.com/v.mp4",
                title = "Ep 1",
                startSeconds = 30,
            )
            assertTrue(cmd.contains("--start=30"))
            assertEquals("01:30", PlayerUtils.prettyTime(90))
            assertFalse(TorrentStreamService.isTorrentUrl("https://example.com/v.mp4"))
            assertTrue(TorrentStreamService.isTorrentUrl("magnet:?xt=urn:btih:0123456789abcdef"))
            assertEquals(CastPlaybackStatus.DISCONNECTED, CastPlaybackStatus.DISCONNECTED)
        } finally {
            runCatching { sqlDelight.close() }
            runCatching { extrasStore.close() }
            runCatching { tempRoot.deleteRecursively() }
        }
    }
}
