package eu.kanade.tachiyomi.ui.entries.manga.track

import android.content.Context
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.track.manga.interactor.RefreshMangaTracks
import eu.kanade.domain.track.manga.model.toDbTrack
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.track.TrackDateSelector
import eu.kanade.presentation.track.TrackItemSelector
import eu.kanade.presentation.track.TrackScoreSelector
import eu.kanade.presentation.track.TrackStatusSelector
import eu.kanade.presentation.track.manga.MangaTrackInfoDialogHome
import eu.kanade.presentation.track.manga.MangaTrackerSearch
import eu.kanade.tachiyomi.data.track.DeletableMangaTracker
import eu.kanade.tachiyomi.data.track.EnhancedMangaTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.canTrack
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.util.lang.convertEpochMillisZone
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.rememberNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.track.manga.interactor.DeleteMangaTrack
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import tachiyomi.domain.track.manga.model.MangaTrack as DbMangaTrack

@Serializable
private data class MangaTrackInfoDialogHomeRoute(
    val mangaId: Long,
    val mangaTitle: String,
    val sourceId: Long,
) : NavKey

@Composable
private fun TrackInfoDialogHomeScreen(
    mangaId: Long,
    mangaTitle: String,
    sourceId: Long,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val locale = LocalLocale.current
    val viewModel =
        assistedMetroViewModel<MangaTrackInfoDialogHomeViewModel, MangaTrackInfoDialogHomeViewModel.Factory> {
            create(mangaId = mangaId, sourceId = sourceId)
        }

    val dateFormat = remember {
        UiPreferences.dateFormat(
            context.appGraph.uiPreferences.dateFormat.get(),
            locale.platformLocale,
        )
    }
    val state by viewModel.state.collectAsState()

    MangaTrackInfoDialogHome(
        trackItems = state.trackItems,
        dateFormat = dateFormat,
        onStatusClick = {
            navigator.push(
                TrackStatusSelectorRoute(
                    track = it.track!!,
                    serviceId = it.tracker.id,
                ),
            )
        },
        onChapterClick = {
            navigator.push(
                TrackChapterSelectorRoute(
                    track = it.track!!,
                    serviceId = it.tracker.id,
                ),
            )
        },
        onScoreClick = {
            navigator.push(
                TrackScoreSelectorRoute(
                    track = it.track!!,
                    serviceId = it.tracker.id,
                ),
            )
        },
        onStartDateEdit = {
            navigator.push(
                TrackDateSelectorRoute(
                    track = it.track!!,
                    serviceId = it.tracker.id,
                    start = true,
                ),
            )
        },
        onEndDateEdit = {
            navigator.push(
                TrackDateSelectorRoute(
                    track = it.track!!,
                    serviceId = it.tracker.id,
                    start = false,
                ),
            )
        },
        onNewSearch = {
            if (it.tracker is EnhancedMangaTracker) {
                viewModel.registerEnhancedTracking(it)
            } else {
                navigator.push(
                    TrackerSearchRoute(
                        mangaId = mangaId,
                        initialQuery = it.track?.title ?: mangaTitle,
                        currentUrl = it.track?.remoteUrl,
                        serviceId = it.tracker.id,
                    ),
                )
            }
        },
        onOpenInBrowser = { openTrackerInBrowser(context, it) },
        onRemoved = {
            navigator.push(
                TrackerRemoveRoute(
                    mangaId = mangaId,
                    track = it.track!!,
                    serviceId = it.tracker.id,
                ),
            )
        },
        onCopyLink = { context.copyTrackerLink(it) },
        onTogglePrivate = viewModel::togglePrivate,
    )
}

/**
 * Opens registered tracker url in browser
 */
private fun openTrackerInBrowser(context: Context, trackItem: MangaTrackItem) {
    val url = trackItem.track?.remoteUrl ?: return
    if (url.isNotBlank()) {
        context.openInBrowser(url)
    }
}

private fun Context.copyTrackerLink(trackItem: MangaTrackItem) {
    val url = trackItem.track?.remoteUrl ?: return
    if (url.isNotBlank()) {
        copyToClipboard(url, url)
    }
}

@AssistedInject
class MangaTrackInfoDialogHomeViewModel(
    @Assisted private val mangaId: Long,
    @Assisted private val sourceId: Long,
    private val context: Context,
    private val getTracks: GetMangaTracks,
    private val getManga: GetManga,
    private val trackerManager: TrackerManager,
    private val sourceManager: MangaSourceManager,
    private val refreshTracks: RefreshMangaTracks,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(
            mangaId: Long,
            sourceId: Long,
        ): MangaTrackInfoDialogHomeViewModel
    }

    init {
        viewModelScope.launch {
            refreshTrackers()
        }

        viewModelScope.launch {
            getTracks.subscribe(mangaId)
                .catch {
                    logcat(LogPriority.ERROR, it)
                    emit(emptyList())
                }
                .distinctUntilChanged()
                .map { it.mapToTrackItem() }
                .collectLatest { trackItems -> state.update { it.copy(trackItems = trackItems) } }
        }
    }

    fun registerEnhancedTracking(item: MangaTrackItem) {
        item.tracker as EnhancedMangaTracker
        viewModelScope.launchNonCancellable {
            val manga = getManga.await(mangaId) ?: return@launchNonCancellable
            try {
                val matchResult = item.tracker.match(manga) ?: throw Exception()
                item.tracker.mangaService.register(matchResult, mangaId)
            } catch (_: Exception) {
                withUIContext {
                    context.toast(MR.strings.error_no_match)
                }
            }
        }
    }

    private suspend fun refreshTrackers() {
        refreshTracks.await(mangaId)
            .filter { it.first != null }
            .forEach { (track, e) ->
                logcat(LogPriority.ERROR, e) {
                    "Failed to refresh track data mangaId=$mangaId for service ${track!!.name}"
                }
                withUIContext {
                    context.toast(
                        context.stringResource(
                            MR.strings.track_error,
                            track!!.name,
                            e.message ?: "",
                        ),
                    )
                }
            }
    }

    fun togglePrivate(item: MangaTrackItem) {
        viewModelScope.launchNonCancellable {
            (item.tracker as? MangaTracker)?.setRemotePrivate(item.track!!.toDbTrack(), !item.track.private)
        }
    }

    private suspend fun List<MangaTrack>.mapToTrackItem(): List<MangaTrackItem> {
        val source = sourceManager.getOrStub(sourceId)
        return trackerManager.loggedInTrackers()
            .filter { it.canTrack(source) }
            .map { service -> MangaTrackItem(find { it.trackerId == service.id }, service) }
    }

    @Immutable
    data class State(
        /** Null until they are loaded. */
        val trackItems: List<MangaTrackItem>? = null,
    )
}

@Serializable
private data class TrackStatusSelectorRoute(
    val track: DbMangaTrack,
    val serviceId: Long,
) : NavKey

@Composable
private fun TrackStatusSelectorScreen(
    track: DbMangaTrack,
    serviceId: Long,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackStatusSelectorViewModel, TrackStatusSelectorViewModel.Factory> {
        create(track = track, trackerId = serviceId)
    }
    val state by viewModel.state.collectAsState()
    TrackStatusSelector(
        selection = state.selection,
        onSelectionChange = viewModel::setSelection,
        selections = remember { viewModel.getSelections() },
        onConfirm = {
            viewModel.setStatus()
            navigator.pop()
        },
        onDismissRequest = navigator::pop,
    )
}

@AssistedInject
class TrackStatusSelectorViewModel(
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State(track.status))

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: DbMangaTrack, trackerId: Long): TrackStatusSelectorViewModel
    }

    val tracker = trackerManager.get(trackerId)!!

    fun getSelections(): Map<Long, StringResource?> {
        return tracker.mangaService.getStatusListManga().associateWith {
            (tracker as? MangaTracker)?.getStatusForManga(it)
        }
    }

    fun setSelection(selection: Long) {
        state.update { it.copy(selection = selection) }
    }

    fun setStatus() {
        viewModelScope.launchNonCancellable {
            tracker.mangaService.setRemoteMangaStatus(track.toDbTrack(), state.value.selection)
        }
    }

    @Immutable
    data class State(
        val selection: Long,
    )
}

@Serializable
private data class TrackChapterSelectorRoute(
    val track: DbMangaTrack,
    val serviceId: Long,
) : NavKey

@Composable
private fun TrackChapterSelectorScreen(
    track: DbMangaTrack,
    serviceId: Long,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackChapterSelectorViewModel, TrackChapterSelectorViewModel.Factory> {
        create(track = track, trackerId = serviceId)
    }
    val state by viewModel.state.collectAsState()

    TrackItemSelector(
        selection = state.selection,
        onSelectionChange = viewModel::setSelection,
        range = remember { viewModel.getRange() },
        onConfirm = {
            viewModel.setChapter()
            navigator.pop()
        },
        onDismissRequest = navigator::pop,
        isManga = true,
    )
}

@AssistedInject
class TrackChapterSelectorViewModel(
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State(track.lastChapterRead.toInt()))

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: DbMangaTrack, trackerId: Long): TrackChapterSelectorViewModel
    }

    val tracker = trackerManager.get(trackerId)!!

    fun getRange(): Iterable<Int> {
        val endRange = if (track.totalChapters > 0) {
            track.totalChapters
        } else {
            10000
        }
        return 0..endRange.toInt()
    }

    fun setSelection(selection: Int) {
        state.update { it.copy(selection = selection) }
    }

    fun setChapter() {
        viewModelScope.launchNonCancellable {
            tracker.mangaService.setRemoteLastChapterRead(
                track.toDbTrack(),
                state.value.selection,
            )
        }
    }

    @Immutable
    data class State(
        val selection: Int,
    )
}

@Serializable
private data class TrackScoreSelectorRoute(
    val track: DbMangaTrack,
    val serviceId: Long,
) : NavKey

@Composable
private fun TrackScoreSelectorScreen(
    track: DbMangaTrack,
    serviceId: Long,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackScoreSelectorViewModel, TrackScoreSelectorViewModel.Factory> {
        create(track = track, trackerId = serviceId)
    }
    val state by viewModel.state.collectAsState()

    TrackScoreSelector(
        selection = state.selection,
        onSelectionChange = viewModel::setSelection,
        selections = remember { viewModel.getSelections() },
        onConfirm = {
            viewModel.setScore()
            navigator.pop()
        },
        onDismissRequest = navigator::pop,
    )
}

@AssistedInject
class TrackScoreSelectorViewModel(
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State(""))

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: DbMangaTrack, trackerId: Long): TrackScoreSelectorViewModel
    }

    val tracker = trackerManager.get(trackerId)!!

    init {
        tracker.mangaService.displayScore(track).let(::setSelection)
    }

    fun getSelections(): List<String> {
        return tracker.mangaService.getScoreList()
    }

    fun setSelection(selection: String) {
        state.update { it.copy(selection = selection) }
    }

    fun setScore() {
        viewModelScope.launchNonCancellable {
            tracker.mangaService.setRemoteScore(track.toDbTrack(), state.value.selection)
        }
    }

    @Immutable
    data class State(
        val selection: String,
    )
}

@Serializable
private data class TrackDateSelectorRoute(
    val track: DbMangaTrack,
    val serviceId: Long,
    val start: Boolean,
) : NavKey

@Composable
private fun TrackDateSelectorScreen(
    track: DbMangaTrack,
    serviceId: Long,
    start: Boolean,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackDateSelectorViewModel, TrackDateSelectorViewModel.Factory> {
        create(track = track, trackerId = serviceId, start = start)
    }

    val selectableDates = remember(track, start) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val targetDate = Instant.fromEpochMilliseconds(utcTimeMillis).toLocalDateTime(TimeZone.UTC)

                // Disallow future dates
                if (targetDate > Clock.System.now().toLocalDateTime(TimeZone.UTC)) return false

                return when {
                    // Disallow setting start date after finish date
                    start && track.finishDate > 0 -> {
                        val finishDate = Instant.fromEpochMilliseconds(track.finishDate).toLocalDateTime(TimeZone.UTC)
                        targetDate <= finishDate
                    }

                    // Disallow setting finish date before start date
                    !start && track.startDate > 0 -> {
                        val startDate = Instant.fromEpochMilliseconds(track.startDate).toLocalDateTime(TimeZone.UTC)
                        startDate <= targetDate
                    }

                    else -> {
                        true
                    }
                }
            }

            override fun isSelectableYear(year: Int): Boolean {
                // Disallow future years
                if (year > Clock.System.now().toLocalDateTime(TimeZone.UTC).year) return false

                return when {
                    // Disallow setting start year after finish year
                    start && track.finishDate > 0 -> {
                        val finishDate = Instant.fromEpochMilliseconds(track.finishDate).toLocalDateTime(TimeZone.UTC)
                        year <= finishDate.year
                    }

                    // Disallow setting finish year before start year
                    !start && track.startDate > 0 -> {
                        val startDate = Instant.fromEpochMilliseconds(track.startDate).toLocalDateTime(TimeZone.UTC)
                        startDate.year <= year
                    }

                    else -> {
                        true
                    }
                }
            }
        }
    }

    val canRemove = if (start) {
        track.startDate > 0
    } else {
        track.finishDate > 0
    }
    TrackDateSelector(
        title = if (start) {
            stringResource(MR.strings.track_started_reading_date)
        } else {
            stringResource(MR.strings.track_finished_reading_date)
        },
        initialSelectedDateMillis = viewModel.initialSelection,
        selectableDates = selectableDates,
        onConfirm = {
            viewModel.setDate(it)
            navigator.pop()
        },
        onRemove = { viewModel.confirmRemoveDate(navigator) }.takeIf { canRemove },
        onDismissRequest = navigator::pop,
    )
}

@AssistedInject
class TrackDateSelectorViewModel(
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    @Assisted private val start: Boolean,
    trackerManager: TrackerManager,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: DbMangaTrack, trackerId: Long, start: Boolean): TrackDateSelectorViewModel
    }

    private val tracker = trackerManager.get(trackerId)!!

    // In UTC
    val initialSelection: Long
        get() {
            val millis = (if (start) track.startDate else track.finishDate)
                .takeIf { it != 0L }
                ?: Clock.System.now().toEpochMilliseconds()
            return millis.convertEpochMillisZone(TimeZone.currentSystemDefault(), TimeZone.UTC)
        }

    // In UTC
    fun setDate(millis: Long) {
        // Convert to local time
        val localMillis = millis.convertEpochMillisZone(TimeZone.UTC, TimeZone.currentSystemDefault())
        viewModelScope.launchNonCancellable {
            if (start) {
                tracker.mangaService.setRemoteStartDate(track.toDbTrack(), localMillis)
            } else {
                tracker.mangaService.setRemoteFinishDate(track.toDbTrack(), localMillis)
            }
        }
    }

    fun confirmRemoveDate(navigator: Navigator) {
        navigator.push(TrackDateRemoverRoute(track, tracker.id, start))
    }
}

@Serializable
private data class TrackDateRemoverRoute(
    val track: DbMangaTrack,
    val serviceId: Long,
    val start: Boolean,
) : NavKey

@Composable
private fun TrackDateRemoverScreen(
    track: DbMangaTrack,
    serviceId: Long,
    start: Boolean,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackDateRemoverViewModel, TrackDateRemoverViewModel.Factory> {
        create(track = track, trackerId = serviceId, start = start)
    }
    AlertDialogContent(
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
        icon = {
            Icon(
                imageVector = MaterialSymbols.Rounded.Delete,
                contentDescription = null,
            )
        },
        title = {
            Text(
                text = stringResource(MR.strings.track_remove_date_conf_title),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            val serviceName = viewModel.getName()
            Text(
                text = if (start) {
                    stringResource(MR.strings.track_remove_start_date_conf_text, serviceName)
                } else {
                    stringResource(MR.strings.track_remove_finish_date_conf_text, serviceName)
                },
            )
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    MaterialTheme.padding.small,
                    Alignment.End,
                ),
            ) {
                TextButton(onClick = navigator::pop) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
                FilledTonalButton(
                    onClick = {
                        viewModel.removeDate()
                        navigator.popTo { it is MangaTrackInfoDialogHomeRoute }
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(text = stringResource(MR.strings.action_remove))
                }
            }
        },
    )
}

@AssistedInject
class TrackDateRemoverViewModel(
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    @Assisted private val start: Boolean,
    trackerManager: TrackerManager,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(track: DbMangaTrack, trackerId: Long, start: Boolean): TrackDateRemoverViewModel
    }

    private val tracker = trackerManager.get(trackerId)!!

    fun getName() = tracker.name

    fun removeDate() {
        viewModelScope.launchNonCancellable {
            if (start) {
                tracker.mangaService.setRemoteStartDate(track.toDbTrack(), 0)
            } else {
                tracker.mangaService.setRemoteFinishDate(track.toDbTrack(), 0)
            }
        }
    }
}

@Serializable
private data class TrackerSearchRoute(
    val mangaId: Long,
    val initialQuery: String,
    val currentUrl: String?,
    val serviceId: Long,
) : NavKey

@Composable
private fun TrackerSearchScreen(
    mangaId: Long,
    initialQuery: String,
    currentUrl: String?,
    serviceId: Long,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackerSearchViewModel, TrackerSearchViewModel.Factory> {
        create(
            mangaId = mangaId,
            currentUrl = currentUrl,
            initialQuery = initialQuery,
            trackerId = serviceId,
        )
    }

    val state by viewModel.state.collectAsState()

    val textFieldState = rememberTextFieldState(initialQuery)
    MangaTrackerSearch(
        state = textFieldState,
        onDispatchQuery = { viewModel.trackingSearch(textFieldState.text.toString()) },
        queryResult = state.queryResult,
        selected = state.selected,
        onSelectedChange = viewModel::updateSelection,
        onConfirmSelection = f@{ private: Boolean ->
            val selected = state.selected ?: return@f
            selected.private = private
            viewModel.registerTracking(selected)
            navigator.pop()
        },
        onDismissRequest = navigator::pop,
        supportsPrivateTracking = viewModel.supportsPrivateTracking,
    )
}

@AssistedInject
class TrackerSearchViewModel(
    @Assisted private val mangaId: Long,
    @Assisted private val currentUrl: String?,
    @Assisted initialQuery: String,
    @Assisted private val trackerId: Long,
    trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(
            mangaId: Long,
            currentUrl: String?,
            initialQuery: String,
            trackerId: Long,
        ): TrackerSearchViewModel
    }

    private val tracker = trackerManager.get(trackerId)!!

    val supportsPrivateTracking = tracker.supportsPrivateTracking

    init {
        // Run search on first launch
        if (initialQuery.isNotBlank()) {
            trackingSearch(initialQuery)
        }
    }

    fun trackingSearch(query: String) {
        viewModelScope.launch {
            // To show loading state
            state.update { it.copy(queryResult = null, selected = null) }

            val result = withIOContext {
                try {
                    val results = tracker.mangaService.searchManga(query)
                    Result.success(results)
                } catch (e: Throwable) {
                    Result.failure(e)
                }
            }
            state.update { oldState ->
                oldState.copy(
                    queryResult = result,
                    selected = result.getOrNull()?.find { it.tracking_url == currentUrl },
                )
            }
        }
    }

    fun registerTracking(item: MangaTrackSearch) {
        viewModelScope.launchNonCancellable { tracker.mangaService.register(item, mangaId) }
    }

    fun updateSelection(selected: MangaTrackSearch) {
        state.update { it.copy(selected = selected) }
    }

    @Immutable
    data class State(
        val queryResult: Result<List<MangaTrackSearch>>? = null,
        val selected: MangaTrackSearch? = null,
    )
}

@Serializable
private data class TrackerRemoveRoute(
    val mangaId: Long,
    val track: DbMangaTrack,
    val serviceId: Long,
) : NavKey

@Composable
private fun TrackerRemoveScreen(
    mangaId: Long,
    track: DbMangaTrack,
    serviceId: Long,
) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<TrackerRemoveViewModel, TrackerRemoveViewModel.Factory> {
        create(mangaId = mangaId, track = track, trackerId = serviceId)
    }
    val serviceName = viewModel.getName()
    var removeRemoteTrack by remember { mutableStateOf(false) }
    AlertDialogContent(
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
        icon = {
            Icon(
                imageVector = MaterialSymbols.Rounded.Delete,
                contentDescription = null,
            )
        },
        title = {
            Text(
                text = stringResource(MR.strings.track_delete_title, serviceName),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                Text(
                    text = stringResource(MR.strings.track_delete_text, serviceName),
                )
                if (viewModel.isDeletable()) {
                    LabeledCheckbox(
                        label = stringResource(MR.strings.track_delete_remote_text, serviceName),
                        checked = removeRemoteTrack,
                        onCheckedChange = { removeRemoteTrack = it },
                    )
                }
            }
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    MaterialTheme.padding.small,
                    Alignment.End,
                ),
            ) {
                TextButton(onClick = navigator::pop) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
                FilledTonalButton(
                    onClick = {
                        viewModel.unregisterTracking(serviceId)
                        if (removeRemoteTrack) viewModel.deleteMangaFromService()
                        navigator.pop()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            }
        },
    )
}

@AssistedInject
class TrackerRemoveViewModel(
    @Assisted private val mangaId: Long,
    @Assisted private val track: DbMangaTrack,
    @Assisted private val trackerId: Long,
    private val deleteTrack: DeleteMangaTrack,
    trackerManager: TrackerManager,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(
            mangaId: Long,
            track: DbMangaTrack,
            trackerId: Long,
        ): TrackerRemoveViewModel
    }

    private val tracker = trackerManager.get(trackerId)!!

    fun getName() = tracker.name

    fun isDeletable() = tracker is DeletableMangaTracker

    fun deleteMangaFromService() {
        viewModelScope.launchNonCancellable {
            try {
                (tracker as DeletableMangaTracker).delete(track)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to delete manga entry from service" }
            }
        }
    }

    fun unregisterTracking(serviceId: Long) {
        viewModelScope.launchNonCancellable { deleteTrack.await(mangaId, serviceId) }
    }
}

@Composable
fun MangaTrackInfoDialog(
    mangaId: Long,
    mangaTitle: String,
    sourceId: Long,
    onDismissRequest: () -> Unit,
) {
    val sheetNavigator = rememberNavigator(MangaTrackInfoDialogHomeRoute(mangaId, mangaTitle, sourceId))

    CompositionLocalProvider(LocalNavigator provides sheetNavigator) {
        AdaptiveSheet(
            onDismissRequest = onDismissRequest,
            enableImplicitDismiss = !sheetNavigator.canPop,
        ) {
            NavigatorDisplay(
                navigator = sheetNavigator,
                sizeTransform = SizeTransform(),
                transitionSpec = { fade },
                popTransitionSpec = { fade },
                predictivePopTransitionSpec = { fade },
                // Otherwise every picker reuses the first one's ViewModel, keyed only by class
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<TrackerRemoveRoute> { route ->
                        TrackerRemoveScreen(route.mangaId, route.track, route.serviceId)
                    }
                    entry<TrackerSearchRoute> { route ->
                        TrackerSearchScreen(route.mangaId, route.initialQuery, route.currentUrl, route.serviceId)
                    }
                    entry<TrackChapterSelectorRoute> { route ->
                        TrackChapterSelectorScreen(route.track, route.serviceId)
                    }
                    entry<TrackDateRemoverRoute> { route ->
                        TrackDateRemoverScreen(route.track, route.serviceId, route.start)
                    }
                    entry<TrackDateSelectorRoute> { route ->
                        TrackDateSelectorScreen(route.track, route.serviceId, route.start)
                    }
                    entry<MangaTrackInfoDialogHomeRoute> { route ->
                        TrackInfoDialogHomeScreen(route.mangaId, route.mangaTitle, route.sourceId)
                    }
                    entry<TrackScoreSelectorRoute> { route ->
                        TrackScoreSelectorScreen(route.track, route.serviceId)
                    }
                    entry<TrackStatusSelectorRoute> { route ->
                        TrackStatusSelectorScreen(route.track, route.serviceId)
                    }
                },
            )
        }
    }
}

private val fade = fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90))
