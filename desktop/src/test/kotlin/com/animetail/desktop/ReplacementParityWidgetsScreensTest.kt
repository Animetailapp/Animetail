package com.animetail.desktop

import androidx.compose.ui.graphics.Color
import aniyomi.core.common.torrent.DisabledTorrServerException
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.theme.generateSeedColorScheme
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.presentation.history.anime.AnimeHistoryUiState
import eu.kanade.presentation.history.anime.HistoryDayGroup
import eu.kanade.presentation.manga.DownloadAction
import eu.kanade.presentation.manga.EditCoverAction
import eu.kanade.presentation.manga.MangaScreenItem
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.theme.colorscheme.CustomColorScheme
import eu.kanade.presentation.theme.colorscheme.CustomCompatColorScheme
import eu.kanade.presentation.track.anime.AnimeTrackInfoDialogHomePreviewProvider
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.presentation.util.toDurationString
import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.core.common.preference.asCheckboxState
import tachiyomi.core.common.preference.mapAsCheckboxState
import tachiyomi.domain.items.chapter.model.NoChaptersException
import tachiyomi.domain.items.episode.model.NoEpisodesException
import java.io.IOException
import java.net.UnknownHostException
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Parity tests verifying Group 3A/3B/3C/3D presentation widget, settings preference,
 * theme, util, history, entries, and track preview replacements against Android behavior.
 */
class ReplacementParityWidgetsScreensTest {

    @Test
    fun preferenceModelsAndCheckboxStatesMatchAndroidTransitions() {
        val flag = MutableStateFlow(true)
        var lastSet: Boolean? = null
        val switchPref = Preference.PreferenceItem.SwitchPreference(
            value = flag,
            onSet = { lastSet = it },
            title = "Auto update",
            subtitle = "Check daily",
        )
        switchPref.onSet(false)
        assertEquals(false, lastSet)
        assertTrue(switchPref.enabled)

        val sliderPref = Preference.PreferenceItem.SliderPreference(
            value = 3,
            title = "Preload",
            valueRange = 1..5,
        )
        assertEquals(3, sliderPref.steps)

        val listPref = Preference.PreferenceItem.ListPreference(
            value = "DARK",
            entries = mapOf("LIGHT" to "Light", "DARK" to "Dark"),
            title = "Theme",
        )
        assertEquals("Dark", listPref.entries[listPref.value])

        // CheckboxState binary cycle: None -> Checked -> None
        val binaryNone = "a".asCheckboxState { false }
        assertFalse(binaryNone.isChecked)
        val binaryChecked = binaryNone.next() as CheckboxState.State<String>
        assertTrue(binaryChecked.isChecked)
        assertFalse((binaryChecked.next() as CheckboxState.State<String>).isChecked)

        // TriState cycle: None -> Include -> Exclude -> None
        val tri0: CheckboxState.TriState<String> = CheckboxState.TriState.None("tag")
        val tri1 = tri0.next()
        val tri2 = tri1.next()
        val tri3 = tri2.next()
        assertTrue(tri1 is CheckboxState.TriState.Include)
        assertTrue(tri2 is CheckboxState.TriState.Exclude)
        assertTrue(tri3 is CheckboxState.TriState.None)

        val mapped = listOf(1, 2, 3).mapAsCheckboxState { it % 2 == 1 }
        assertEquals(listOf(true, false, true), mapped.map { it.isChecked })
    }

    @Test
    fun customColorSchemeMatchesDesktopSeedColorSchemeAcrossLightAndDarkModes() {
        val seedArgb = 0xFF3F51B5.toInt()
        val seedColor = Color(seedArgb)
        for (style in listOf(ThemeStyle.TONAL_SPOT, ThemeStyle.VIBRANT, ThemeStyle.FIDELITY)) {
            val androidScheme = CustomColorScheme(seed = seedArgb, style = style)
            val expectedLight = generateSeedColorScheme(seed = seedColor, isDark = false, amoled = false, style = style)
            val expectedDark = generateSeedColorScheme(seed = seedColor, isDark = true, amoled = false, style = style)

            assertEquals(expectedLight.primary, androidScheme.lightScheme.primary)
            assertEquals(expectedLight.secondary, androidScheme.lightScheme.secondary)
            assertEquals(expectedLight.background, androidScheme.lightScheme.background)
            assertEquals(expectedLight.surface, androidScheme.lightScheme.surface)

            assertEquals(expectedDark.primary, androidScheme.darkScheme.primary)
            assertEquals(expectedDark.secondary, androidScheme.darkScheme.secondary)
            assertEquals(expectedDark.background, androidScheme.darkScheme.background)
            assertEquals(expectedDark.surface, androidScheme.darkScheme.surface)

            val compatLight = CustomCompatColorScheme.generateColorSchemeFromSeed(
                seedColor,
                dark = false,
                style = style,
            )
            assertEquals(expectedLight.primary, compatLight.primary)
        }
    }

    @Test
    fun presentationFormattersAndExceptionMessagesMatchAndroidBehavior() {
        val prevLang = LocaleManager.currentStrings.value.languageTag
        try {
            LocaleManager.setLanguage("en")

            // ItemNumberFormatter parity
            assertEquals("1", formatChapterNumber(1.0))
            assertEquals("12.5", formatChapterNumber(12.5))
            assertEquals("10.125", formatChapterNumber(10.125))
            assertEquals("24", formatEpisodeNumber(24.0))
            assertEquals("3.5", formatEpisodeNumber(3.5))

            // TimeUtils Duration formatting vs CommonComponents.formatDuration
            assertEquals("0s", 0.seconds.toDurationString("0s"))
            assertTrue(45.seconds.toDurationString("0s").contains("45"))
            assertTrue((2.hours + 15.minutes).toDurationString("0s").contains("2"))
            assertTrue((1.days + 3.hours).toDurationString("0s").contains("1"))
            assertEquals("2:15", formatDuration(135L))
            assertEquals("1:01:01", formatDuration(3661L))

            // ExceptionFormatter parity
            assertTrue(DisabledTorrServerException().formattedMessage.isNotBlank())
            assertTrue(HttpException(404).formattedMessage.contains("404"))
            assertTrue(UnknownHostException("example.invalid").formattedMessage.contains("example.invalid"))
            assertTrue(NoChaptersException().formattedMessage.isNotBlank())
            assertTrue(NoEpisodesException().formattedMessage.isNotBlank())
            assertEquals("disk full", IOException("disk full").formattedMessage)
            assertEquals("IllegalStateException: bad state", IllegalStateException("bad state").formattedMessage)
        } finally {
            LocaleManager.setLanguage(prevLang)
        }
    }

    @Test
    fun commonComponentsRelativeDateMatchesLocaleManagerAcrossEnAndEs() {
        val todayMillis = LocalDate.now()
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val fixedMillis = LocalDate.of(2025, 3, 14)
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val enStrings = LocaleManager.forLanguage("en")
        val esStrings = LocaleManager.forLanguage("es")
        val enRel = AppSettings(
            appExtra = com.animetail.desktop.core.AppExtraSettings(
                dateFormat = "yyyy-MM-dd",
                relativeTimestamps = true,
            ),
        )
        val enAbs = AppSettings(
            appExtra = com.animetail.desktop.core.AppExtraSettings(
                dateFormat = "yyyy-MM-dd",
                relativeTimestamps = false,
            ),
        )
        assertEquals("Today", enStrings.formatRelativeDate(todayMillis, enRel.dateFormat, enRel.relativeTimestamps))
        assertEquals(
            "2025-03-14",
            enStrings.formatRelativeDate(fixedMillis, enAbs.dateFormat, enAbs.relativeTimestamps),
        )

        val esToday = esStrings.formatRelativeDate(todayMillis, enRel.dateFormat, enRel.relativeTimestamps)
        assertNotEquals("Today", esToday)
        assertTrue(esToday.isNotBlank())
        assertEquals(
            "2025-03-14",
            esStrings.formatRelativeDate(fixedMillis, enAbs.dateFormat, enAbs.relativeTimestamps),
        )
    }

    @Test
    fun trackPreviewHistoryCastAndMangaConstantsModelsPreserveAndroidSemantics() {
        // Track preview provider fixtures mirror live AnimeTrackUiEntry structure
        val sampleTracks = AnimeTrackInfoDialogHomePreviewProvider.sampleEntries
        assertEquals(2, sampleTracks.size)
        assertTrue(sampleTracks[0].track != null)
        assertEquals(null, sampleTracks[1].track)

        // History UI state wrapper mirrors Android AnimeHistoryViewModelStateProvider
        val emptyHistory = AnimeHistoryUiState()
        assertTrue(emptyHistory.isEmpty)
        val nonEmptyHistory = emptyHistory.copy(
            groups = listOf(
                HistoryDayGroup(
                    dayKey = 20250314L,
                    label = "Today",
                    items = listOf(
                        HistoryItem(
                            id = 1L,
                            mediaType = MediaType.ANIME,
                            sourceId = 1L,
                            entryId = 10L,
                            itemId = 100L,
                            entryTitle = "Frieren",
                            itemName = "Episode 1",
                            thumbnailUrl = null,
                            lastReadAt = 1_700_000_000_000L,
                        ),
                    ),
                ),
            ),
        )
        assertFalse(nonEmptyHistory.isEmpty)

        // CastSendState parity
        val castSend = CastSendState(
            queue = listOf(CastQueueItem(id = "ep-1", title = "Frieren - Ep 1")),
            isSending = true,
        )
        assertEquals(1, castSend.queue.size)
        assertTrue(castSend.isSending)

        // MangaScreenConstants enums preserved from appPureJvm
        assertEquals(6, DownloadAction.entries.size)
        assertEquals(2, EditCoverAction.entries.size)
        assertEquals(5, MangaScreenItem.entries.size)
    }
}
