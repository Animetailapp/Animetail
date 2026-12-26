package eu.kanade.tachiyomi.ui.browse.manga.migration.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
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
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.entries.manga.model.hasCustomCover
import eu.kanade.domain.entries.manga.model.toSManga
import eu.kanade.domain.items.chapter.interactor.SyncChaptersWithSource
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.track.EnhancedMangaTracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.ui.browse.manga.migration.MangaMigrationFlags
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.manga.interactor.SetMangaCategories
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.interactor.UpdateChapter
import tachiyomi.domain.items.chapter.model.toChapterUpdate
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.interactor.InsertMangaTrack
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MigrateMangaDialog(
    oldManga: Manga,
    newManga: Manga,
    screenModel: MigrateMangaDialogScreenModel,
    onDismissRequest: () -> Unit,
    onClickTitle: () -> Unit,
    onPopScreen: () -> Unit,
) {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val scope = rememberCoroutineScope()
    val state by screenModel.state.collectAsState()

    val flags = remember {
        MangaMigrationFlags.getFlags(
            oldManga,
            screenModel.migrateFlags.get(),
            appGraph.mangaCoverCache,
            appGraph.mangaDownloadCache,
        )
    }
    val selectedFlags = remember { flags.map { it.isDefaultSelected }.toMutableStateList() }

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
                            Text(text = stringResource(AYMR.strings.action_show_manga))
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        TextButton(
                            onClick = {
                                haptics.lightImpact()
                                scope.launchIO {
                                    screenModel.migrateManga(
                                        oldManga,
                                        newManga,
                                        false,
                                        MangaMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags),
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
                                    screenModel.migrateManga(
                                        oldManga,
                                        newManga,
                                        true,
                                        MangaMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags),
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
                },
            )
        }
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MigrateMangaDialogScreenModel(
    private val sourceManager: MangaSourceManager,
    private val downloadManager: MangaDownloadManager,
    private val updateManga: UpdateManga,
    private val getChaptersByMangaId: GetChaptersByMangaId,
    private val syncChaptersWithSource: SyncChaptersWithSource,
    private val updateChapter: UpdateChapter,
    private val getCategories: GetMangaCategories,
    private val setMangaCategories: SetMangaCategories,
    private val getTracks: GetMangaTracks,
    private val insertTrack: InsertMangaTrack,
    private val coverCache: MangaCoverCache,
    private val preferenceStore: PreferenceStore,
    private val trackerManager: TrackerManager,
) : ViewModel() {

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    val migrateFlags: Preference<Int> by lazy {
        preferenceStore.getInt("migrate_flags", Int.MAX_VALUE)
    }

    private val enhancedServices by lazy {
        trackerManager.trackers.filterIsInstance<EnhancedMangaTracker>()
    }

    suspend fun migrateManga(
        oldManga: Manga,
        newManga: Manga,
        replace: Boolean,
        flags: Int,
    ) {
        migrateFlags.set(flags)
        val source = sourceManager.get(newManga.source) ?: return
        val prevSource = sourceManager.get(oldManga.source)

        mutableState.update { it.copy(isMigrating = true) }

        try {
            val chapters = try {
                source.getMangaUpdate(
                    manga = newManga.toSManga(),
                    chapters = emptyList(),
                    fetchDetails = false,
                    fetchChapters = true,
                ).chapters
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e)
                emptyList()
            }

            migrateMangaInternal(
                oldSource = prevSource,
                newSource = source,
                oldManga = oldManga,
                newManga = newManga,
                sourceChapters = chapters,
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

    private suspend fun migrateMangaInternal(
        oldSource: MangaSource?,
        newSource: MangaSource,
        oldManga: Manga,
        newManga: Manga,
        sourceChapters: List<SChapter>,
        replace: Boolean,
        flags: Int,
    ) {
        val migrateChapters = MangaMigrationFlags.hasChapters(flags)
        val migrateCategories = MangaMigrationFlags.hasCategories(flags)
        val migrateCustomCover = MangaMigrationFlags.hasCustomCover(flags)
        val deleteDownloaded = MangaMigrationFlags.hasDeleteDownloaded(flags)
        val migrateNotes = MangaMigrationFlags.hasNotes(flags)

        try {
            syncChaptersWithSource.await(sourceChapters, newManga, newSource)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
            // Worst case, chapters won't be synced
        }

        // Update chapters read, bookmark and dateFetch
        if (migrateChapters) {
            val prevMangaChapters = getChaptersByMangaId.await(oldManga.id)
            val mangaChapters = getChaptersByMangaId.await(newManga.id)

            val maxChapterRead = prevMangaChapters
                .filter { it.read }
                .maxOfOrNull { it.chapterNumber }

            val updatedMangaChapters = mangaChapters.map { mangaChapter ->
                var updatedChapter = mangaChapter
                if (updatedChapter.isRecognizedNumber) {
                    val prevChapter = prevMangaChapters
                        .find { it.isRecognizedNumber && it.chapterNumber == updatedChapter.chapterNumber }

                    if (prevChapter != null) {
                        updatedChapter = updatedChapter.copy(
                            dateFetch = prevChapter.dateFetch,
                            bookmark = prevChapter.bookmark,
                            lastPageRead = prevChapter.lastPageRead,
                        )
                    }

                    if (prevChapter?.read == true ||
                        (maxChapterRead != null && updatedChapter.chapterNumber <= maxChapterRead)
                    ) {
                        updatedChapter = updatedChapter.copy(read = true)
                    }
                }

                updatedChapter
            }

            val chapterUpdates = updatedMangaChapters.map { it.toChapterUpdate() }
            updateChapter.awaitAll(chapterUpdates)
        }

        // Update categories
        if (migrateCategories) {
            val categoryIds = getCategories.await(oldManga.id).map { it.id }
            setMangaCategories.await(newManga.id, categoryIds)
        }

        // Update track
        getTracks.await(oldManga.id).mapNotNull { track ->
            val updatedTrack = track.copy(mangaId = newManga.id)

            val service = enhancedServices
                .firstOrNull { it.isTrackFrom(updatedTrack, oldManga, oldSource) }

            if (service != null) {
                try {
                    service.migrateTrack(updatedTrack, newManga, newSource)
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
                    downloadManager.deleteManga(oldManga, oldSource)
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    logcat(LogPriority.ERROR, e)
                }
            }
        }

        if (replace) {
            updateManga.awaitUpdateFavorite(oldManga.id, favorite = false)
        }

        // Update custom cover (recheck if custom cover exists)
        if (migrateCustomCover && oldManga.hasCustomCover(coverCache)) {
            try {
                coverCache.setCustomCoverToCache(
                    newManga,
                    coverCache.getCustomCoverFile(oldManga.id).inputStream(),
                )
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e)
            }
        }

        updateManga.await(
            MangaUpdate(newManga.id) {
                favoriteAt = oldManga.favoriteAt?.takeIf { replace } ?: java.time.Instant.now().toEpochMilli()
                chapterFlags = oldManga.chapterFlags
                viewerFlags = oldManga.viewerFlags
                if (migrateNotes) notes = oldManga.notes
            },
        )
    }

    @Immutable
    data class State(
        val isMigrating: Boolean = false,
    )
}
