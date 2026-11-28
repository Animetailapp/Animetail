package eu.kanade.tachiyomi.ui.entries.anime

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.net.toUri
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.domain.entries.anime.model.hasCustomBackground
import eu.kanade.domain.entries.anime.model.hasCustomCover
import eu.kanade.domain.entries.anime.model.toSAnime
import eu.kanade.presentation.browse.RemoveEntryDialog
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.entries.EditCoverAction
import eu.kanade.presentation.entries.anime.AnimeAudioLanguageDialog
import eu.kanade.presentation.entries.anime.AnimeAutoDownloadDialog
import eu.kanade.presentation.entries.anime.AnimeScreen
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.entries.anime.EpisodeSettingsDialog
import eu.kanade.presentation.entries.anime.SeasonSettingsDialog
import eu.kanade.presentation.entries.anime.components.AnimeImagesDialog
import eu.kanade.presentation.entries.components.DeleteItemsDialog
import eu.kanade.presentation.entries.components.SetDateDialog
import eu.kanade.presentation.entries.components.SetIntervalDialog
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsGesturesScreen.SkipIntroLengthDialog
import eu.kanade.presentation.theme.CoverBasedTheme
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.source.anime.isLocalOrStub
import eu.kanade.tachiyomi.source.anime.isSourceForTorrents
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSearchEvent
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastMiniPlayer
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.cast.components.HideCastBubble
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.toShareIntent
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeMigrationConfigRoute
import mihon.core.navigation.AnimeNotesRoute
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.AnimeTrackInfoDialogRoute
import mihon.core.navigation.BrowseAnimeSourceRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.FallbackSourcesRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.LocalAssistUrl
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateSeasonSelectRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.WebViewRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState

@Composable
@Suppress("MagicNumber", "LongMethod", "CyclomaticComplexMethod")
fun AnimeScreen(
    animeId: Long,
    fromSource: Boolean = false,
) {
    if (!ifAnimeSourcesLoaded()) {
        LoadingScreen()
        return
    }

    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel =
        assistedMetroViewModel<AnimeViewModel, AnimeViewModel.Factory> {
            create(animeId = animeId, isFromSource = fromSource)
        }

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state is AnimeViewModel.State.Loading) {
        LoadingScreen()
        return
    }

    val successState = state as AnimeViewModel.State.Success
    // KMK -->

    val showingRelatedMangasScreen = rememberSaveable { mutableStateOf(false) }

    BackHandler(showingRelatedMangasScreen.value) {
        when {
            showingRelatedMangasScreen.value -> showingRelatedMangasScreen.value = false
        }
    }

    val content = @Composable {
        Crossfade(
            targetState = showingRelatedMangasScreen.value,
            label = "manga_related_crossfade",
        ) { showRelatedMangasScreen ->
            when (showRelatedMangasScreen) {
                true -> RelatedAnimesScreen(
                    viewModel = viewModel,
                    successState = successState,
                    navigateUp = { showingRelatedMangasScreen.value = false },
                    navigator = navigator,
                    scope = scope,
                )

                false -> AnimeDetailContent(
                    context = context,
                    viewModel = viewModel,
                    successState = successState,
                    showRelatedMangasScreen = { showingRelatedMangasScreen.value = true },
                    navigator = navigator,
                    resultEventBus = resultEventBus,
                    scope = scope,
                )
            }
        }
    }
    TachiyomiTheme {
        CoverBasedTheme(anime = successState.anime) {
            content()
        }
    }
}

@Composable
private fun AnimeDetailContent(
    context: Context,
    viewModel: AnimeViewModel,
    successState: AnimeViewModel.State.Success,
    showRelatedMangasScreen: () -> Unit,
    navigator: Navigator,
    resultEventBus: ResultEventBus,
    scope: CoroutineScope,
) {
    // KMK <--
    val isAnimeHttpSource = remember { successState.source is AnimeHttpSource }
    val detectOpeningsEndings by viewModel.advancedPlayerPreferences.detectOpeningsEndings().collectAsState()
    var assistUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(successState.anime, viewModel.source) {
        if (isAnimeHttpSource) {
            try {
                withIOContext {
                    assistUrl = getAnimeUrl(viewModel.anime, viewModel.source)
                }
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to get anime URL" }
            }
        }
    }
    LocalAssistUrl.current(assistUrl)
    val haptic = LocalHapticFeedback.current
    val isTabletUi = isTabletUi()
    val cast = rememberAnimeCastController()
    HideCastBubble()
    AnimeCastDialogs(cast)
    AnimeScreen(

        state = successState,
        snackbarHostState = viewModel.snackbarHostState,
        nextUpdate = successState.anime.expectedNextUpdate,
        isTabletUi = isTabletUi,
        episodeSwipeStartAction = viewModel.episodeSwipeStartAction,
        episodeSwipeEndAction = viewModel.episodeSwipeEndAction,
        showNextEpisodeAirTime = viewModel.showNextEpisodeAirTime,
        alwaysUseExternalPlayer = viewModel.alwaysUseExternalPlayer,
        // AM (FILE_SIZE) -->
        showFileSize = viewModel.showFileSize,
        // <-- AM (FILE_SIZE)
        navigateUp = navigator::pop,
        onEpisodeClicked = { episode, alt ->
            if (!alt && cast.castsTappedEpisodes) {
                cast.send(successState.anime, listOf(episode))
            } else {
                scope.launchIO {
                    if (viewModel.isTorrentEnabled() &&
                        successState.source.isSourceForTorrents(context.appGraph.animeExtensionManager)
                    ) {
                        TorrentServerService.start(context)
                    }
                    val extPlayer = viewModel.alwaysUseExternalPlayer != alt
                    openEpisode(context, episode, extPlayer)
                }
            }
        },
        onDownloadEpisode = viewModel::runEpisodeDownloadActions.takeIf {
            !successState.source.isLocalOrStub() && successState.anime.fetchType == FetchType.Episodes
        },
        downloadProgressProvider = viewModel::getDownloadProgress,
        onAddToLibraryClicked = {
            if (successState.anime.favorite) {
                viewModel.requestRemoval()
            } else {
                viewModel.toggleFavorite()
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        onWebViewClicked = {
            openAnimeInWebView(
                navigator,
                viewModel.anime,
                viewModel.source,
            )
        }.takeIf { isAnimeHttpSource },
        onWebViewLongClicked = {
            copyAnimeUrl(
                context,
                viewModel.anime,
                viewModel.source,
            )
        }.takeIf { isAnimeHttpSource },
        onTrackingClicked = {
            if (!successState.hasLoggedInTrackers) {
                navigator.openSettings(SettingsTrackingScreen, isTabletUi)
            } else {
                viewModel.showTrackDialog()
            }
        },
        onTagSearch = { performGenreSearch(navigator, resultEventBus, it, viewModel.source!!) },
        onFilterButtonClicked = viewModel::showSettingsDialog,
        onRefresh = viewModel::fetchAllFromSource,
        onContinueWatching = {
            val nextEpisode = viewModel.getNextUnseenEpisode()
            if (nextEpisode != null && cast.castsTappedEpisodes) {
                cast.send(successState.anime, listOf(nextEpisode))
            } else {
                scope.launchIO {
                    continueWatching(context, nextEpisode, viewModel.alwaysUseExternalPlayer)
                }
            }
        },
        onSearch = { query, global -> performSearch(navigator, resultEventBus, query, global) },
        onCoverClicked = viewModel::showImagesDialog,
        onShareClicked = {
            shareAnime(
                context,
                viewModel.anime,
                viewModel.source,
            )
        }.takeIf { isAnimeHttpSource },
        onDownloadActionClicked = viewModel::runDownloadAction.takeIf {
            !successState.source.isLocalOrStub() && successState.anime.fetchType == FetchType.Episodes
        },
        onEditCategoryClicked = viewModel::showChangeCategoryDialog.takeIf { successState.anime.favorite },
        // SY -->
        onEditInfoClicked = viewModel::showEditAnimeInfoDialog,
        // SY <--
        onEditFetchIntervalClicked = viewModel::showSetAnimeFetchIntervalDialog.takeIf {
            successState.anime.favorite
        },
        onMigrateClicked = {
            navigator.push(AnimeMigrationConfigRoute(successState.anime.id))
        }.takeIf { successState.anime.favorite },
        onEditNotesClicked = {
            navigator.push(AnimeNotesRoute(animeId = successState.anime.id))
        },
        changeAnimeSkipIntro = viewModel::showAnimeSkipIntroDialog
            .takeIf { successState.anime.favorite && successState.anime.fetchType == FetchType.Episodes },
        changeAnimeAudioLanguage = viewModel::showAnimeAudioLanguageDialog
            .takeIf { !successState.source.isLocalOrStub() },
        changeAnimeAutoDownload = viewModel::showAnimeAutoDownloadDialog
            .takeIf { successState.anime.favorite && !successState.source.isLocalOrStub() },
        onDetectOpeningsEndingsClicked = {
            OpeningEndingDetectionJob.startNow(context, successState.anime.id)
        }.takeIf {
            detectOpeningsEndings && successState.episodes.count { it.isDownloaded } >= 2
        },
        onFallbackSourcesClicked = { navigator.push(FallbackSourcesRoute(successState.anime.id)) }
            .takeIf { !successState.source.isLocalOrStub() && successState.anime.fetchType == FetchType.Episodes },
        onMultiBookmarkClicked = viewModel::bookmarkEpisodes,
        onMultiFillermarkClicked = viewModel::fillermarkEpisodes,
        onMultiMarkAsSeenClicked = viewModel::markEpisodesSeen,
        onMarkPreviousAsSeenClicked = viewModel::markPreviousEpisodeSeen,
        onMultiDeleteClicked = viewModel::showDeleteEpisodeDialog,
        onSetDateClicked = viewModel::showSetEpisodeDateDialog,
        onMultiCastClicked = { episodes: List<Episode> ->
            val selectionOrder = viewModel.inSelectionOrder(episodes)
            viewModel.toggleAllSelection(false)
            cast.send(successState.anime, selectionOrder, ask = true)
        }.takeIf { cast.canSendEpisodes },
        castConnected = cast.isConnected,
        onCastClicked = cast::onCastButtonClicked.takeIf { cast.showsButton },
        castMiniPlayer = if (cast.showsMiniPlayer) {
            { AnimeCastMiniPlayer(cast) }
        } else {
            null
        },
        onEpisodeSwipe = viewModel::episodeSwipe,
        onEpisodeSelected = viewModel::toggleSelection,
        onAllEpisodeSelected = viewModel::toggleAllSelection,
        onInvertSelection = viewModel::invertSelection,
        onSeasonClicked = {
            navigator.push(AnimeRoute(it.id))
        },
        onContinueWatchingClicked = {
            scope.launchIO {
                val episode = viewModel.getNextUnseenEpisode(it.anime)
                episode?.let { ep ->
                    openEpisode(context, ep, viewModel.alwaysUseExternalPlayer)
                }
            }
        },
        onRelatedAnimeClicked = { relatedAnime ->
            navigator.push(AnimeRoute(relatedAnime.id, fromSource = !relatedAnime.favorite))
        },
        onRelatedAnimeLongClicked = { relatedAnime ->
            navigator.push(GlobalAnimeSearchRoute(relatedAnime.title))
        },
        relatedAnimeDisplayMode = viewModel.relatedAnimeDisplayMode,
        // KMK -->
        getAnimeState = { viewModel.getManga(initialManga = it) },
        onRelatedAnimesScreenClick = {
            if (successState.isRelatedMangasFetched == null) {
                scope.launchIO { viewModel.fetchRelatedMangasFromSource(onDemand = true) }
            }
            showRelatedMangasScreen()
        },
        onRelatedAnimeClick = {
            scope.launchIO {
                val manga = viewModel.networkToLocalAnime.getLocal(it)
                navigator.push(AnimeRoute(manga.id, true))
            }
        },
        onRelatedAnimeLongClick = {
            scope.launchIO {
                val manga = viewModel.networkToLocalAnime.getLocal(it)
            }
        },
        // KMK <--
    )

    val onDismissRequest = {
        viewModel.dismissDialog()
        if (viewModel.autoOpenTrack && viewModel.isFromChangeCategory) {
            viewModel.isFromChangeCategory = false
            viewModel.showTrackDialog()
        }
    }
    when (val dialog = successState.dialog) {
        null -> {}

        is AnimeViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.moveAnimeToCategoriesAndAddToLibrary(dialog.anime, include)
                },
            )
        }

        AnimeViewModel.Dialog.RemoveFromLibrary -> {
            RemoveEntryDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = {
                    if (successState.anime.favorite) viewModel.toggleFavorite()
                },
                entryToRemove = successState.anime.title,
            )
        }

        is AnimeViewModel.Dialog.DeleteEpisodes -> {
            DeleteItemsDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = {
                    viewModel.toggleAllSelection(false)
                    viewModel.deleteEpisodes(dialog.episodes)
                },
                isManga = false,
            )
        }

        is AnimeViewModel.Dialog.SetEpisodeDate -> {
            SetDateDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { dateMillis ->
                    viewModel.setEpisodeDateOverride(dialog.episodes, dateMillis)
                    viewModel.dismissDialog()
                },
                onRemove = {
                    viewModel.setEpisodeDateOverride(dialog.episodes, 0)
                    viewModel.dismissDialog()
                },
                initialDateMillis = dialog.episodes.firstOrNull()?.let {
                    it.dateUploadOverride.takeIf { d -> d > 0 } ?: it.dateUpload
                } ?: 0,
            )
        }

        is AnimeViewModel.Dialog.DuplicateAnime -> {
            DuplicateAnimeDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.toggleFavorite(onRemoved = {}, checkDuplicate = false) },
                onOpenAnime = { navigator.push(AnimeRoute(dialog.duplicate.id)) },
                onMigrate = {
                    viewModel.showMigrateDialog(dialog.duplicate)
                },
            )
        }

        is AnimeViewModel.Dialog.Migrate -> {
            MigrateAnimeDialog(
                oldAnime = dialog.oldAnime,
                newAnime = dialog.newAnime,
                screenModel = metroViewModel<MigrateAnimeDialogScreenModel>(),
                onDismissRequest = onDismissRequest,
                onClickTitle = { navigator.push(AnimeRoute(dialog.oldAnime.id)) },
                onClickSeasons = {
                    navigator.push(MigrateSeasonSelectRoute(dialog.oldAnime.id, dialog.newAnime.id))
                },
                // The migration target is the entry on screen: replacing the route with an equal one would keep this
                // screen and its loading dialog.
                onPopScreen = onDismissRequest,
            )
        }

        AnimeViewModel.Dialog.EpisodeSettingsSheet -> EpisodeSettingsDialog(
            onDismissRequest = onDismissRequest,
            anime = successState.anime,
            onDownloadFilterChanged = viewModel::setDownloadedFilter,
            onUnseenFilterChanged = viewModel::setUnseenFilter,
            onBookmarkedFilterChanged = viewModel::setBookmarkedFilter,
            onFillermarkedFilterChanged = viewModel::setFillermarkedFilter,
            onSortModeChanged = viewModel::setSorting,
            onDisplayModeChanged = viewModel::setDisplayMode,
            onShowPreviewsEnabled = viewModel::showEpisodePreviews,
            onShowSummariesEnabled = viewModel::showEpisodeSummaries,
            onSetAsDefault = viewModel::setCurrentSettingsAsDefault,
        )

        AnimeViewModel.Dialog.SeasonSettingsSheet -> SeasonSettingsDialog(
            onDismissRequest = onDismissRequest,
            anime = successState.anime,
            onDownloadFilterChanged = viewModel::setSeasonDownloadedFilter,
            onUnseenFilterChanged = viewModel::setSeasonUnseenFilter,
            onStartedFilterChanged = viewModel::setSeasonStartedFilter,
            onCompletedFilterChanged = viewModel::setSeasonCompletedFilter,
            onBookmarkedFilterChanged = viewModel::setSeasonBookmarkedFilter,
            onFillermarkedFilterChanged = viewModel::setSeasonFillermarkedFilter,
            onSortModeChanged = viewModel::setSeasonSorting,
            onDisplayGridModeChanged = viewModel::setSeasonDisplayGridMode,
            onDisplayGridSizeChanged = viewModel::setSeasonDisplayGridSize,
            onOverlayDownloadedChanged = viewModel::setSeasonDownloadOverlay,
            onOverlayUnseenChanged = viewModel::setSeasonUnseenOverlay,
            onOverlayLocalChanged = viewModel::setSeasonLocalOverlay,
            onOverlayLangChanged = viewModel::setSeasonLangOverlay,
            onOverlayContinueChanged = viewModel::setSeasonContinueOverlay,
            onDisplayModeChanged = viewModel::setSeasonDisplayMode,
            onSetAsDefault = viewModel::setSeasonCurrentSettingsAsDefault,
        )

        AnimeViewModel.Dialog.TrackSheet -> {
            LaunchedEffect(dialog) {
                onDismissRequest()
                navigator.push(
                    AnimeTrackInfoDialogRoute(
                        animeId = successState.anime.id,
                        animeTitle = successState.anime.title,
                        sourceId = successState.source.id,
                        // AM -->
                        isSeason = successState.anime.fetchType == FetchType.Seasons,
                        // <-- AM
                    ),
                )
            }
        }

        AnimeViewModel.Dialog.FullImages -> {
            val sm = assistedMetroViewModel<AnimeImageScreenModel, AnimeImageScreenModel.Factory> {
                create(animeId = successState.anime.id)
            }
            val anime by sm.state.collectAsStateWithLifecycle()
            if (anime != null) {
                val getContent = rememberLauncherForActivityResult(
                    ActivityResultContracts.GetContent(),
                ) {
                    if (it == null) return@rememberLauncherForActivityResult
                    sm.editImage(context, it)
                }
                AnimeImagesDialog(
                    anime = anime!!,
                    snackbarHostState = sm.snackbarHostState,
                    pagerState = sm.pagerState,
                    isCustomCover = remember(anime) { anime!!.hasCustomCover(context.appGraph.animeCoverCache) },
                    isCustomBackground = remember(anime) {
                        anime!!.hasCustomBackground(context.appGraph.animeBackgroundCache)
                    },
                    onShareClick = { sm.shareImage(context) },
                    onSaveClick = { sm.saveImage(context) },
                    onEditClick = {
                        when (it) {
                            EditCoverAction.EDIT -> getContent.launch("image/*")
                            EditCoverAction.DELETE -> sm.deleteCustomImage(context)
                        }
                    },
                    onDismissRequest = onDismissRequest,
                )
            } else {
                LoadingScreen(Modifier.systemBarsPadding())
            }
        }

        // SY -->
        is AnimeViewModel.Dialog.EditAnimeInfo -> {
            EditAnimeDialog(
                anime = dialog.anime,
                onDismissRequest = viewModel::dismissDialog,
                onPositiveClick = viewModel::updateAnimeInfo,
            )
        }

        // SY <--
        is AnimeViewModel.Dialog.SetAnimeFetchInterval -> {
            SetIntervalDialog(
                interval = dialog.anime.fetchInterval,
                nextUpdate = dialog.anime.expectedNextUpdate,
                onDismissRequest = onDismissRequest,
                isManga = false,
                onValueChanged = { interval: Int -> viewModel.setFetchInterval(dialog.anime, interval) }
                    .takeIf { viewModel.isUpdateIntervalEnabled },
            )
        }

        AnimeViewModel.Dialog.ChangeAnimeSkipIntro -> {
            fun updateSkipIntroLength(newLength: Long) {
                scope.launchIO {
                    viewModel.setAnimeViewerFlags.awaitSetSkipIntroLength(successState.anime.id, newLength)
                }
            }
            SkipIntroLengthDialog(
                initialSkipIntroLength = if (!successState.anime.skipIntroDisable &&
                    successState.anime.skipIntroLength == 0
                ) {
                    viewModel.gesturePreferences.defaultIntroLength().get()
                } else {
                    successState.anime.skipIntroLength
                },
                onDismissRequest = onDismissRequest,
                onValueChanged = {
                    updateSkipIntroLength(it.toLong())
                    onDismissRequest()
                },
            )
        }

        is AnimeViewModel.Dialog.ChangeAnimeAudioLanguage -> {
            AnimeAudioLanguageDialog(
                current = successState.anime.audioLanguage,
                originalLanguage = dialog.originalLanguage,
                globalDefault = remember { viewModel.audioPreferences.defaultAudioLanguage().get() },
                preferredLanguages = remember {
                    LanguageTags.parseList(viewModel.audioPreferences.preferredAudioLanguages().get())
                },
                onValueChanged = viewModel::setAnimeAudioLanguage,
                onDismissRequest = onDismissRequest,
            )
        }

        AnimeViewModel.Dialog.ChangeAnimeAutoDownload -> {
            AnimeAutoDownloadDialog(
                current = successState.anime.autoDownload,
                isSeason = successState.anime.parentId != null,
                onValueChanged = viewModel::setAnimeAutoDownload,
                onDismissRequest = onDismissRequest,
            )
        }

        is AnimeViewModel.Dialog.ShowQualities -> {
            val episodeTitle = if (dialog.anime.displayMode == Anime.EPISODE_DISPLAY_NUMBER) {
                stringResource(
                    AYMR.strings.display_mode_episode,
                    formatEpisodeNumber(dialog.episode.episodeNumber),
                )
            } else {
                dialog.episode.name
            }
            LaunchedEffect(dialog) {
                onDismissRequest()
                navigator.push(
                    EpisodeOptionsDialogRoute(
                        useExternalDownloader = viewModel.useExternalDownloader,
                        episodeTitle = episodeTitle,
                        episodeId = dialog.episode.id,
                        animeId = dialog.anime.id,
                        sourceId = dialog.source.id,
                    ),
                )
            }
        }
    }
}

private suspend fun continueWatching(
    context: Context,
    unseenEpisode: Episode?,
    useExternalPlayer: Boolean,
) {
    if (unseenEpisode != null) openEpisode(context, unseenEpisode, useExternalPlayer)
}

private suspend fun openEpisode(context: Context, episode: Episode, useExternalPlayer: Boolean) {
    withIOContext {
        MainActivity.startPlayerActivity(
            context,
            episode.animeId,
            episode.id,
            useExternalPlayer,
        )
    }
}

private fun getAnimeUrl(anime_: Anime?, source_: AnimeSource?): String? {
    val anime = anime_ ?: return null
    val source = source_ as? AnimeHttpSource ?: return null

    return try {
        source.getAnimeUrl(anime.toSAnime())
    } catch (e: Exception) {
        null
    }
}

private fun openAnimeInWebView(navigator: Navigator, anime_: Anime?, source_: AnimeSource?) {
    getAnimeUrl(anime_, source_)?.let { url ->
        navigator.push(
            WebViewRoute(
                url = url,
                initialTitle = anime_?.title,
                sourceId = source_?.id,
            ),
        )
    }
}

private fun shareAnime(context: Context, anime_: Anime?, source_: AnimeSource?) {
    try {
        getAnimeUrl(anime_, source_)?.let { url ->
            val intent = url.toUri().toShareIntent(context, type = "text/plain")
            context.startActivity(
                Intent.createChooser(
                    intent,
                    context.stringResource(MR.strings.action_share),
                ),
            )
        }
    } catch (e: Exception) {
        context.toast(e.message)
    }
}

/**
 * Perform a search using the provided query.
 *
 * @param query the search query to the parent controller
 */
private fun performSearch(
    navigator: Navigator,
    resultEventBus: ResultEventBus,
    query: String,
    global: Boolean,
) {
    if (global) {
        navigator.push(GlobalAnimeSearchRoute(query))
        return
    }

    when (navigator.previous) {
        is HomeRoute -> {
            navigator.pop()
            resultEventBus.sendResult<TabEvent>(TabEvent.AnimeLibrary(query = query))
        }

        is BrowseAnimeSourceRoute -> {
            navigator.pop()
            resultEventBus.sendResult(BrowseAnimeSearchEvent(query))
        }
    }
}

/**
 * Performs a genre search using the provided genre name.
 *
 * @param genreName the search genre to the parent controller
 */
private fun performGenreSearch(
    navigator: Navigator,
    resultEventBus: ResultEventBus,
    genreName: String,
    source: AnimeSource,
) {
    if (navigator.previous is BrowseAnimeSourceRoute && source is AnimeHttpSource) {
        navigator.pop()
        resultEventBus.sendResult(BrowseAnimeSearchEvent(genreName, genre = true))
    } else {
        performSearch(navigator, resultEventBus, genreName, global = false)
    }
}

/**
 * Copy Anime URL to Clipboard
 */
private fun copyAnimeUrl(context: Context, anime_: Anime?, source_: AnimeSource?) {
    val anime = anime_ ?: return
    val source = source_ as? AnimeHttpSource ?: return
    val url = source.getAnimeUrl(anime.toSAnime())
    context.copyToClipboard(url, url)
}
