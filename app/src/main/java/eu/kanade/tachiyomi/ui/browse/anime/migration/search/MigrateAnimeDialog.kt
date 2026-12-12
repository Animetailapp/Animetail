package eu.kanade.tachiyomi.ui.browse.anime.migration.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.entries.anime.model.hasCustomBackground
import eu.kanade.domain.entries.anime.model.hasCustomCover
import eu.kanade.presentation.components.IndicatorSize
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.track.EnhancedAnimeTracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.ui.browse.anime.migration.AnimeMigrationFlags
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Error
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.anime.interactor.SetAnimeCategories
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.interactor.UpdateEpisode
import tachiyomi.domain.items.episode.model.toEpisodeUpdate
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.interactor.InsertAnimeTrack
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MigrateAnimeDialog(
    oldAnime: Anime,
    newAnime: Anime,
    screenModel: MigrateAnimeDialogScreenModel,
    onDismissRequest: () -> Unit,
    onClickTitle: () -> Unit,
    onClickSeasons: () -> Unit,
    onPopScreen: () -> Unit,
) {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val scope = rememberCoroutineScope()
    val state by screenModel.state.collectAsState()

    val flags = remember {
        AnimeMigrationFlags.getFlags(
            oldAnime,
            screenModel.migrateFlags.get(),
            appGraph.animeCoverCache,
            appGraph.animeBackgroundCache,
            appGraph.animeDownloadCache,
        )
    }
    val selectedFlags = remember { flags.map { it.isDefaultSelected }.toMutableStateList() }
    val canMigrate = remember { oldAnime.fetchType == newAnime.fetchType }

    if (state.isMigrating) {
        BasicAlertDialog(onDismissRequest = {}) {
            AlertDialogContent(
                content = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppleActivitySpinner(modifier = Modifier.size(32.dp))
                    }
                },
            )
        }
    } else {
        BasicAlertDialog(onDismissRequest = onDismissRequest) {
            AlertDialogContent(
                title = {
                    Text(text = stringResource(MR.strings.migration_dialog_what_to_include))
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        if (canMigrate) {
                            flags.forEachIndexed { index, flag ->
                                LabeledCheckbox(
                                    label = stringResource(flag.titleId),
                                    checked = selectedFlags[index],
                                    onCheckedChange = {
                                        haptics.segmentTick()
                                        selectedFlags[index] = it
                                    },
                                )
                            }
                        } else {
                            val message = if (oldAnime.fetchType == FetchType.Seasons) {
                                AYMR.strings.label_cant_migrate_season
                            } else {
                                AYMR.strings.label_cant_migrate_episode
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(IndicatorSize),
                                    tint = appleColors.destructive,
                                )
                                Text(
                                    text = stringResource(message),
                                    style = AppleTypography.callout,
                                    color = appleColors.destructive,
                                )
                            }
                        }
                    }
                },
                buttons = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    ) {
                        TextButton(
                            onClick = {
                                haptics.lightImpact()
                                onDismissRequest()
                                onClickTitle()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                        ) {
                            Text(text = stringResource(AYMR.strings.action_show_anime))
                        }

                        if (newAnime.fetchType != FetchType.Episodes) {
                            TextButton(
                                onClick = {
                                    haptics.lightImpact()
                                    onDismissRequest()
                                    onClickSeasons()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                            ) {
                                Text(text = stringResource(AYMR.strings.label_show_seasons))
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (canMigrate) {
                            TextButton(
                                onClick = {
                                    haptics.lightImpact()
                                    scope.launchIO {
                                        screenModel.migrateAnime(
                                            oldAnime,
                                            newAnime,
                                            false,
                                            AnimeMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags),
                                        )
                                        withUIContext { onPopScreen() }
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                            ) {
                                Text(text = stringResource(MR.strings.copy))
                            }
                            TextButton(
                                onClick = {
                                    haptics.confirm()
                                    scope.launchIO {
                                        screenModel.migrateAnime(
                                            oldAnime,
                                            newAnime,
                                            true,
                                            AnimeMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags),
                                        )

                                        withUIContext { onPopScreen() }
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                            ) {
                                Text(
                                    text = stringResource(MR.strings.migrate),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}

@Inject @ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
internal class MigrateAnimeDialogScreenModel(
    private val sourceManager: AnimeSourceManager,
    private val downloadManager: AnimeDownloadManager,
    private val updateAnime: UpdateAnime,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val updateEpisode: UpdateEpisode,
    private val getCategories: GetAnimeCategories,
    private val setAnimeCategories: SetAnimeCategories,
    private val getTracks: GetAnimeTracks,
    private val insertTrack: InsertAnimeTrack,
    private val coverCache: AnimeCoverCache,
    private val backgroundCache: AnimeBackgroundCache,
    private val preferenceStore: PreferenceStore,
    private val updateAnimeFromRemote: UpdateAnimeFromRemote,
    private val trackerManager: TrackerManager,
) : ViewModel() {

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    val migrateFlags: Preference<Int> by lazy {
        preferenceStore.getInt("migrate_flags", Int.MAX_VALUE)
    }

    private val enhancedServices by lazy {
        trackerManager.trackers.filterIsInstance<EnhancedAnimeTracker>()
    }

    suspend fun migrateAnime(
        oldAnime: Anime,
        newAnime: Anime,
        replace: Boolean,
        flags: Int,
    ) {
        migrateFlags.set(flags)
        val source = sourceManager.get(newAnime.source) ?: return
        val prevSource = sourceManager.get(oldAnime.source)

        mutableState.update { it.copy(isMigrating = true) }

        try {
            migrateAnimeInternal(
                oldSource = prevSource,
                newSource = source,
                oldAnime = oldAnime,
                newAnime = newAnime,
                replace = replace,
                flags = flags,
            )
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
        } finally {
            // The entry screen keeps this view model after a migration, so a later dialog must not open loading.
            mutableState.update { it.copy(isMigrating = false) }
        }
    }

    private suspend fun migrateAnimeInternal(
        oldSource: AnimeSource?,
        newSource: AnimeSource,
        oldAnime: Anime,
        newAnime: Anime,
        replace: Boolean,
        flags: Int,
    ) {
        val migrateEpisodes = AnimeMigrationFlags.hasEpisodes(flags)
        val migrateCategories = AnimeMigrationFlags.hasCategories(flags)
        val migrateCustomCover = AnimeMigrationFlags.hasCustomCover(flags)
        val migrateCustomBackground = AnimeMigrationFlags.hasCustomBackground(flags)
        val deleteDownloaded = AnimeMigrationFlags.hasDeleteDownloaded(flags)
        val migrateNotes = AnimeMigrationFlags.hasNotes(flags)

        updateAnimeFromRemote.awaitEpisodesUpdate(
            source = newSource,
            anime = newAnime,
            fetchEpisodes = true,
        ).getOrThrow()

        // Update chapters read, bookmark and dateFetch
        if (migrateEpisodes) {
            val prevAnimeEpisodes = getEpisodesByAnimeId.await(oldAnime.id)
            val animeEpisodes = getEpisodesByAnimeId.await(newAnime.id)

            val maxEpisodeSeen = prevAnimeEpisodes
                .filter { it.seen }
                .maxOfOrNull { it.episodeNumber }

            val updatedAnimeEpisodes = animeEpisodes.map { animeEpisode ->
                var updatedEpisode = animeEpisode
                if (updatedEpisode.isRecognizedNumber) {
                    val prevEpisode = prevAnimeEpisodes
                        .find { it.isRecognizedNumber && it.episodeNumber == updatedEpisode.episodeNumber }

                    if (prevEpisode != null) {
                        updatedEpisode = updatedEpisode.copy(
                            dateFetch = prevEpisode.dateFetch,
                            bookmark = prevEpisode.bookmark,
                            fillermark = prevEpisode.fillermark,
                            lastSecondSeen = prevEpisode.lastSecondSeen,
                            totalSeconds = prevEpisode.totalSeconds,
                        )
                    }

                    if (prevEpisode?.seen == true ||
                        (maxEpisodeSeen != null && updatedEpisode.episodeNumber <= maxEpisodeSeen)
                    ) {
                        updatedEpisode = updatedEpisode.copy(seen = true)
                    }
                }

                updatedEpisode
            }

            val episodeUpdates = updatedAnimeEpisodes.map { it.toEpisodeUpdate() }
            updateEpisode.awaitAll(episodeUpdates)
        }

        // Update categories
        if (migrateCategories) {
            val categoryIds = getCategories.await(oldAnime.id).map { it.id }
            setAnimeCategories.await(newAnime.id, categoryIds)
        }

        // Update track
        getTracks.await(oldAnime.id).mapNotNull { track ->
            val updatedTrack = track.copy(animeId = newAnime.id)

            val service = enhancedServices
                .firstOrNull { it.isTrackFrom(updatedTrack, oldAnime, oldSource) }

            if (service != null) {
                try {
                    service.migrateTrack(updatedTrack, newAnime, newSource)
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    logcat(LogPriority.ERROR, e)
                    updatedTrack
                }
            } else {
                updatedTrack
            }
        }
            .takeIf { it.isNotEmpty() }
            ?.let { insertTrack.awaitAll(it) }

        // Delete downloaded
        if (deleteDownloaded) {
            if (oldSource != null) {
                try {
                    downloadManager.deleteAnime(oldAnime, oldSource)
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    logcat(LogPriority.ERROR, e)
                }
            }
        }

        if (replace) {
            updateAnime.awaitUpdateFavorite(oldAnime.id, favorite = false)
        }

        // Update custom cover (recheck if custom cover exists)
        if (migrateCustomCover && oldAnime.hasCustomCover(coverCache)) {
            try {
                coverCache.setCustomCoverToCache(
                    newAnime,
                    coverCache.getCustomCoverFile(oldAnime.id).inputStream(),
                )
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e)
            }
        }

        // Update custom background (recheck if custom background exists)
        if (migrateCustomBackground && oldAnime.hasCustomBackground(backgroundCache)) {
            try {
                backgroundCache.setCustomBackgroundToCache(
                    newAnime,
                    backgroundCache.getCustomBackgroundFile(oldAnime.id).inputStream(),
                )
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e)
            }
        }

        updateAnime.await(
            AnimeUpdate(
                id = newAnime.id,
                favorite = true,
                episodeFlags = oldAnime.episodeFlags,
                viewerFlags = oldAnime.viewerFlags,
                dateAdded = if (replace) oldAnime.dateAdded else Instant.now().toEpochMilli(),
                notes = if (migrateNotes) oldAnime.notes else null,
            ),
        )
    }

    @Immutable
    data class State(
        val isMigrating: Boolean = false,
    )
}
