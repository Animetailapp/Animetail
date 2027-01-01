package eu.kanade.tachiyomi.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.recyclerview.widget.WebtoonLayoutManager
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderBlendMode
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.TappingInvertMode
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.updateCustomCover
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.extensions.ReaderPageData
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.ClipboardImageHelper
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickFileSuspend
import eu.kanade.presentation.reader.DisplayRefreshHost
import eu.kanade.presentation.reader.PageIndicatorText
import eu.kanade.presentation.reader.ReaderContentOverlay
import eu.kanade.presentation.reader.ReaderError
import eu.kanade.presentation.reader.ReaderNavigationOverlay
import eu.kanade.presentation.reader.ReaderPageActionsDialog
import eu.kanade.presentation.reader.appbars.BottomReaderBar
import eu.kanade.presentation.reader.appbars.TopReaderBar
import eu.kanade.presentation.reader.settings.ReaderColorPreset
import eu.kanade.presentation.reader.settings.ReaderSettingsDialog
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageError
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageImage
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageImageView
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderProgressIndicator
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderThemedContent
import eu.kanade.tachiyomi.ui.reader.viewer.TapAction
import eu.kanade.tachiyomi.ui.reader.viewer.TapZoneMode
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer
import eu.kanade.tachiyomi.ui.reader.viewer.applyTappingInvert
import eu.kanade.tachiyomi.ui.reader.viewer.buildReaderColorFilter
import eu.kanade.tachiyomi.ui.reader.viewer.calculateChapterGap
import eu.kanade.tachiyomi.ui.reader.viewer.computeDoublePagePair
import eu.kanade.tachiyomi.ui.reader.viewer.computeEdgeLuminanceColor
import eu.kanade.tachiyomi.ui.reader.viewer.guessPageExtension
import eu.kanade.tachiyomi.ui.reader.viewer.loadReaderScrollOffset
import eu.kanade.tachiyomi.ui.reader.viewer.pager.Pager
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerItem
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerPageHolder
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerTransitionHolder
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewer
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewerAdapter
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewers
import eu.kanade.tachiyomi.ui.reader.viewer.readPageBytes
import eu.kanade.tachiyomi.ui.reader.viewer.readerTapGestures
import eu.kanade.tachiyomi.ui.reader.viewer.resolveSmartFitContentScale
import eu.kanade.tachiyomi.ui.reader.viewer.resolveTapAction
import eu.kanade.tachiyomi.ui.reader.viewer.saveReaderScrollOffset
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.SimpleLongStripSettings
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonFrame
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonItem
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonPageHolder
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonRecyclerView
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonTransitionHolder
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonViewer
import eu.kanade.tachiyomi.util.chapter.removeDuplicates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.IRect
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage as DomainReaderPage
import org.jetbrains.skia.Image as SkiaImage

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MangaReaderScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
    initialChapter: ChapterItem,
    allChapters: List<ChapterItem>,
    offlineChapterResolver: ((MediaEntry, ChapterItem) -> File?)? = null,
    onReadPresence: ((title: String, chapter: String, pageInfo: String, cover: String?) -> Unit)? = null,
) {
    val strings = LocalStrings.current
    val settings by appState.settingsStore.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val networkHelper = remember { runCatching { Injekt.get<NetworkHelper>() }.getOrNull() }

    val chapterStateMap = remember(allChapters) {
        mutableStateMapOf<Long, ChapterItem>().apply {
            allChapters.forEach { put(it.id, it) }
        }
    }
    val sortedChapters = remember(allChapters) { allChapters.sortedBy { it.chapterNumber } }
    val readerViewModel = remember(entry.id, sortedChapters) {
        appState.createReaderViewModel(entry, sortedChapters)
    }
    val readerSettingsViewModel = remember { appState.createReaderSettingsViewModel() }
    var currentChapter by remember(initialChapter.id) { mutableStateOf(initialChapter) }
    var pages by remember(currentChapter.id) { mutableStateOf<List<ReaderPageData>>(emptyList()) }
    var loading by remember(currentChapter.id) { mutableStateOf(true) }
    var errorMsg by remember(currentChapter.id) { mutableStateOf<String?>(null) }

    // Per-manga overrides with fallback to global settings (incl. readerPageLayout)
    var autoDetectedWebtoon by remember(entry.id) { mutableStateOf(false) }
    val globalFallbackMode = remember(settings.readerMode, settings.readerPageLayout) {
        when (settings.readerPageLayout.uppercase(Locale.ROOT)) {
            "DOUBLE_PAGE" -> ReaderMode.DOUBLE_PAGE

            "SINGLE_PAGE" -> if (settings.readerMode ==
                ReaderMode.DOUBLE_PAGE
            ) {
                ReaderMode.SINGLE_LTR
            } else {
                settings.readerMode
            }

            else -> settings.readerMode
        }
    }
    val hasPerMangaMode = settings.perMangaReaderMode.containsKey(entry.id)
    val effectiveReaderMode = when {
        hasPerMangaMode -> settings.perMangaReaderMode[entry.id]!!
        settings.readerDetectWebtoons && autoDetectedWebtoon -> ReaderMode.WEBTOON
        else -> globalFallbackMode
    }
    val effectiveScaleType = settings.perMangaScaleType[entry.id] ?: settings.readerScaleType
    val effectiveColorPreset = ReaderColorPreset.fromId(settings.perMangaColorPreset[entry.id])
    val tapZoneMode = TapZoneMode.fromId(settings.readerTapZoneMode)
    val autoScrollSpeed = settings.readerAutoScrollSpeed.coerceIn(0.5f, 10f)
    val zoomStartAlignment = remember(settings.readerZoomStart) {
        when (settings.readerZoomStart.uppercase(Locale.ROOT)) {
            "LEFT" -> Alignment.CenterStart
            "RIGHT" -> Alignment.CenterEnd
            else -> Alignment.Center
        }
    }
    val doublePageCenterGap = remember(settings.readerCenterMargin) {
        when (settings.readerCenterMargin.uppercase(Locale.ROOT)) {
            "SMALL" -> 4.dp
            "MEDIUM" -> 10.dp
            "LARGE" -> 18.dp
            else -> 0.dp
        }
    }
    val minZoomAllowed = if (settings.readerWebtoonDisableZoomOut &&
        (effectiveReaderMode == ReaderMode.WEBTOON || effectiveReaderMode == ReaderMode.CONTINUOUS_VERTICAL)
    ) {
        1.0f
    } else {
        0.5f
    }

    var targetZoom by remember { mutableFloatStateOf(1f) }
    val doubleTapAnimDuration = when (settings.readerDoubleTapAnimSpeed) {
        0 -> 0
        2 -> 120
        else -> 240
    }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom.coerceIn(minZoomAllowed, 3.0f),
        animationSpec = tween(durationMillis = doubleTapAnimDuration),
        label = "readerZoom",
    )
    var zoom by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(animatedZoom) { zoom = animatedZoom }
    LaunchedEffect(minZoomAllowed) {
        if (targetZoom < minZoomAllowed) targetZoom = minZoomAllowed
    }
    var currentPage by remember(currentChapter.id) {
        val page = currentChapter.lastPageRead.toInt()
        mutableIntStateOf(if (settings.readerPreserveReadingPosition) page else page)
    }
    var showHud by remember { mutableStateOf(true) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showDisplayDialog by remember { mutableStateOf(false) }
    var showChaptersPanel by remember { mutableStateOf(false) }
    var actionTargetPage by remember { mutableStateOf<ReaderPageData?>(null) }
    var shiftDoublePage by remember { mutableStateOf(false) }
    var autoScrollActive by remember { mutableStateOf(false) }
    var viewportSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var splitHalfIndex by remember(currentChapter.id, currentPage) { mutableIntStateOf(0) }
    var currentPageIsWide by remember(currentChapter.id, currentPage) { mutableStateOf(false) }
    var showDirectionPill by remember(currentChapter.id, effectiveReaderMode) { mutableStateOf(true) }

    val focusRequester = remember { FocusRequester() }
    val webtoonState = rememberLazyListState()
    val chaptersListState = rememberLazyListState()

    val navigationChapters = remember(sortedChapters, currentChapter.id, settings.readerSkipDupeChapters) {
        if (!settings.readerSkipDupeChapters) {
            sortedChapters
        } else {
            val recognized = sortedChapters.filter { it.chapterNumber >= 0.0 }
            if (recognized.isEmpty()) {
                sortedChapters
            } else {
                val toDomain: (ChapterItem) -> tachiyomi.domain.items.chapter.model.Chapter = { ch ->
                    tachiyomi.domain.items.chapter.model.Chapter.create().copy(
                        id = ch.id,
                        mangaId = ch.mangaId,
                        chapterNumber = ch.chapterNumber,
                        scanlator = ch.scanlator,
                        url = ch.url,
                        name = ch.name,
                    )
                }
                val keptIds = recognized.map(toDomain)
                    .removeDuplicates(toDomain(currentChapter))
                    .mapTo(HashSet()) { it.id }
                sortedChapters.filter { it.chapterNumber < 0.0 || it.id in keptIds }
            }
        }
    }
    val chIndex = navigationChapters.indexOfFirst { it.id == currentChapter.id }
    fun findAdjacentChapter(direction: Int): ChapterItem? {
        if (chIndex < 0) return null
        val curNum = currentChapter.chapterNumber
        var idx = chIndex + direction
        while (idx in navigationChapters.indices) {
            val cand = navigationChapters[idx]
            val isRead = settings.readerSkipReadChapters && (chapterStateMap[cand.id]?.read ?: cand.read)
            val isFiltered = settings.readerSkipFilteredChapters &&
                cand.scanlator != null &&
                !currentChapter.scanlator.isNullOrBlank() &&
                !cand.scanlator.equals(currentChapter.scanlator, ignoreCase = true) &&
                cand.chapterNumber == curNum
            if (!isRead && !isFiltered) return cand
            idx += direction
        }
        return navigationChapters.getOrNull(chIndex + direction)
    }
    val prevChapter =
        remember(
            chIndex,
            navigationChapters,
            chapterStateMap.size,
            settings.readerSkipReadChapters,
            settings.readerSkipDupeChapters,
            settings.readerSkipFilteredChapters,
        ) {
            findAdjacentChapter(-1)
        }
    val nextChapter =
        remember(
            chIndex,
            navigationChapters,
            chapterStateMap.size,
            settings.readerSkipReadChapters,
            settings.readerSkipDupeChapters,
            settings.readerSkipFilteredChapters,
        ) {
            findAdjacentChapter(1)
        }
    val activeChapterState = chapterStateMap[currentChapter.id] ?: currentChapter

    val bgColorBase = when (settings.readerBackground) {
        ReaderBackground.BLACK -> Color.Black
        ReaderBackground.GRAY -> Color(0xFF202124)
        ReaderBackground.WHITE -> Color(0xFFF5F5F5)
    }
    var useAutoBg by remember(entry.id) { mutableStateOf(false) }
    var autoBgColor by remember(currentChapter.id, currentPage) { mutableStateOf(bgColorBase) }
    val bgColor = if (useAutoBg) autoBgColor else bgColorBase

    var verticalPagerActive by remember(entry.id) { mutableStateOf(false) }
    var smartFitActive by remember(entry.id) { mutableStateOf(false) }
    var currentPageDims by remember(currentChapter.id, currentPage) { mutableStateOf(1 to 1) }

    val effectiveGrayscale = settings.readerGrayscale || effectiveColorPreset == ReaderColorPreset.GRAYSCALE
    val effectiveInverted = settings.readerInvertedColors || effectiveColorPreset == ReaderColorPreset.INVERTED
    val colorFilter = remember(effectiveGrayscale, effectiveInverted) {
        buildReaderColorFilter(
            grayscale = effectiveGrayscale,
            inverted = effectiveInverted,
        )
    }

    val contentScale = if (smartFitActive) {
        resolveSmartFitContentScale(
            imageWidth = currentPageDims.first,
            imageHeight = currentPageDims.second,
            viewportWidth = viewportSize.width,
            viewportHeight = viewportSize.height,
        )
    } else {
        when (effectiveScaleType) {
            ReaderScaleType.FIT_WIDTH -> ContentScale.FillWidth
            ReaderScaleType.FIT_HEIGHT -> ContentScale.FillHeight
            ReaderScaleType.FIT_SCREEN -> ContentScale.Fit
            ReaderScaleType.ORIGINAL -> ContentScale.None
            ReaderScaleType.STRETCH -> ContentScale.FillBounds
        }
    }

    val isVerticalMode = !verticalPagerActive && (
        effectiveReaderMode == ReaderMode.WEBTOON ||
            effectiveReaderMode == ReaderMode.CONTINUOUS_VERTICAL
        )

    // Real Android Viewer drivers: WebtoonViewer (long-strip) and PagerViewer (LTR/RTL/Double/Vertical)
    val webtoonSettings = remember(
        settings.readerWebtoonSidePadding,
        settings.readerCropBorders,
        settings.readerSplitTallImages,
        settings.readerWebtoonDisableZoomOut,
        settings.readerAutoScrollSpeed,
    ) {
        SimpleLongStripSettings.fromAppSettings(settings)
    }
    val webtoonViewer = remember(entry.id, webtoonSettings) {
        WebtoonViewer(settings = webtoonSettings)
    }
    val pagerViewer: PagerViewer = remember(
        entry.id,
        effectiveReaderMode,
        settings.readerInvertDoublePage,
        settings.readerCropBorders,
        settings.readerTapZoneMode,
    ) {
        when (effectiveReaderMode) {
            ReaderMode.SINGLE_RTL -> PagerViewers.createRtl(settings)
            ReaderMode.DOUBLE_PAGE -> PagerViewers.createDoublePage(settings)
            ReaderMode.CONTINUOUS_VERTICAL, ReaderMode.WEBTOON -> PagerViewers.createVertical(settings)
            else -> PagerViewers.createLtr(settings)
        }
    }
    val pagerAdapter = remember(entry.id, effectiveReaderMode) { PagerViewerAdapter() }
    val activeViewer: Viewer = if (isVerticalMode) webtoonViewer else pagerViewer

    val viewerChapters = remember(currentChapter, pages, prevChapter, nextChapter) {
        val curr = ReaderChapter(currentChapter).apply {
            this.state = ReaderChapter.State.Loaded(
                pages.mapIndexed { idx, data -> ReaderPage(index = idx, data = data) },
            )
            this.requestedPage = currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        }
        ViewerChapters(
            currChapter = curr,
            prevChapter = prevChapter?.let { ReaderChapter(it) },
            nextChapter = nextChapter?.let { ReaderChapter(it) },
        )
    }

    LaunchedEffect(activeViewer, viewerChapters) {
        activeViewer.setChapters(viewerChapters)
        if (!isVerticalMode) {
            pagerAdapter.setChapters(viewerChapters)
        }
    }
    LaunchedEffect(activeViewer, currentPage, pages.size, webtoonState.firstVisibleItemScrollOffset) {
        val safeIdx = currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        if (isVerticalMode) {
            webtoonViewer.tracker.update(safeIdx, webtoonState.firstVisibleItemScrollOffset.coerceAtLeast(0))
        } else {
            val pageObj = viewerChapters.currChapter.pages?.getOrNull(safeIdx)
            if (pageObj != null) pagerViewer.moveToPage(pageObj)
        }
    }
    DisposableEffect(activeViewer) {
        onDispose { activeViewer.destroy() }
    }

    val doublePagePair = remember(currentPage, pages.size, shiftDoublePage) {
        computeDoublePagePair(currentPage, pages.size, shiftDoublePage)
    }

    val pageIndicatorLabel = remember(currentPage, pages.size, effectiveReaderMode, doublePagePair) {
        val pairSecond = if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE) doublePagePair.second else null
        eu.kanade.presentation.reader.appbars.formatReaderPageIndicator(
            currentPage = if (pairSecond != null) doublePagePair.first else currentPage,
            totalPages = pages.size,
            pairSecond = pairSecond,
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Brief Reading Direction indicator pill on chapter open or mode switch
    LaunchedEffect(currentChapter.id, effectiveReaderMode) {
        showDirectionPill = true
        delay(1800)
        showDirectionPill = false
    }

    // Load chapter pages through Android ChapterLoader -> DownloadPageLoader (offline) / HttpPageLoader (online)
    LaunchedEffect(currentChapter.id) {
        readerViewModel.openChapter(currentChapter)
        loading = true
        errorMsg = null
        autoScrollActive = false
        val rChapter = eu.kanade.tachiyomi.ui.reader.model.ReaderChapter(currentChapter)
        val offlineFile = withContext(Dispatchers.IO) {
            offlineChapterResolver?.invoke(entry, currentChapter)?.takeIf { it.exists() }
        }
        runCatching {
            withContext(Dispatchers.IO) {
                appState.chapterLoader.loadChapter(
                    chapter = rChapter,
                    localFile = offlineFile,
                    entry = entry,
                    extensionManager = appState.extensionManager,
                )
            }
        }.onSuccess { loadedPages ->
            val list = loadedPages.mapNotNull { it.data }
            pages = list
            if (currentPage >= list.size) currentPage = 0
        }.onFailure { err ->
            errorMsg = err.message
                ?: LocaleManager.currentStrings.value.getOrDefault("transition_pages_error", "Failed to load pages")
        }
        loading = false
    }

    // Auto-detect Webtoon / long-strip pages when readerDetectWebtoons is enabled
    LaunchedEffect(pages, settings.readerDetectWebtoons, hasPerMangaMode) {
        if (!settings.readerDetectWebtoons || hasPerMangaMode || pages.isEmpty() || autoDetectedWebtoon) {
            return@LaunchedEffect
        }
        val detected = withContext(Dispatchers.IO) {
            val sampleDims = pages.take(3).mapNotNull { pg ->
                runCatching {
                    val bytes = readPageBytes(pg, networkHelper) ?: return@runCatching null
                    val img = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching null
                    img.width to img.height
                }.getOrNull()
            }
            eu.kanade.tachiyomi.ui.reader.setting.WebtoonDetection.isWebtoonSample(sampleDims)
        }
        if (detected) {
            autoDetectedWebtoon = true
            appState.showMessage(
                strings.getOrDefault("desktop_webtoon_detected", "Long strip mode detected automatically"),
            )
        }
    }

    // Preload upcoming pages according to readerPagePreloadAmount
    LaunchedEffect(currentPage, pages, settings.readerPagePreloadAmount) {
        val preloadCount = settings.readerPagePreloadAmount.coerceIn(0, 12)
        if (preloadCount <= 0 || pages.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val end = (currentPage + preloadCount).coerceAtMost(pages.lastIndex)
            for (idx in (currentPage + 1)..end) {
                val p = pages.getOrNull(idx) ?: continue
                if (p is ReaderPageData.Remote) {
                    runCatching { readPageBytes(p, networkHelper) }
                }
            }
        }
    }

    // Smooth auto-scroll for vertical reading modes with configurable speed
    LaunchedEffect(autoScrollActive, effectiveReaderMode, autoScrollSpeed) {
        if (!autoScrollActive || !isVerticalMode) return@LaunchedEffect
        while (autoScrollActive) {
            webtoonState.scrollBy(autoScrollSpeed)
            delay(16)
        }
    }

    // Sample edge luminance for AUTO background and image dimensions for SMART_FIT
    LaunchedEffect(currentPage, pages, useAutoBg, smartFitActive) {
        if ((!useAutoBg && !smartFitActive) || pages.isEmpty()) return@LaunchedEffect
        val pg = pages.getOrNull(currentPage.coerceIn(0, pages.lastIndex)) ?: return@LaunchedEffect
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = readPageBytes(pg, networkHelper) ?: return@runCatching null
                val img = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching null
                Triple(img.width, img.height, computeEdgeLuminanceColor(img))
            }.getOrNull()
        }
        if (sampled != null) {
            currentPageDims = sampled.first to sampled.second
            if (useAutoBg) autoBgColor = sampled.third
        }
    }

    // Restore exact pixel scroll offset in Webtoon mode when readerPreserveReadingPosition is enabled
    val scrollStoreFile = remember(appState.paths.rootDir) {
        File(appState.paths.rootDir, "reader_scroll_positions.json")
    }
    LaunchedEffect(currentChapter.id, pages.size, isVerticalMode, settings.readerPreserveReadingPosition) {
        if (!isVerticalMode || !settings.readerPreserveReadingPosition || pages.isEmpty()) return@LaunchedEffect
        val saved = withContext(Dispatchers.IO) { loadReaderScrollOffset(scrollStoreFile, currentChapter.id) }
        if (saved != null && saved.first in pages.indices) {
            runCatching { webtoonState.scrollToItem(saved.first, saved.second) }
        }
    }

    // Save progress, exact Webtoon pixel offset, sync tracker, and update Discord presence
    LaunchedEffect(currentPage, pages.size, currentChapter.id, webtoonState.firstVisibleItemScrollOffset) {
        if (pages.isNotEmpty()) {
            if (isVerticalMode && settings.readerPreserveReadingPosition) {
                val idx = webtoonState.firstVisibleItemIndex.coerceIn(0, pages.lastIndex)
                val off = webtoonState.firstVisibleItemScrollOffset.coerceAtLeast(0)
                withContext(Dispatchers.IO) {
                    saveReaderScrollOffset(scrollStoreFile, currentChapter.id, idx, off)
                }
            }
            val isLast = if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && doublePagePair.second != null) {
                doublePagePair.second!! >= pages.lastIndex
            } else {
                currentPage >= pages.lastIndex
            }
            appState.sqlDelight.updateChapterProgress(
                chapterId = currentChapter.id,
                lastPageRead = currentPage.toLong(),
                read = isLast || currentChapter.read,
            )
            if (isLast) {
                appState.syncTrackersAfterComplete(entry, currentChapter.chapterNumber.toInt())
                appState.onChapterCompleted(entry, activeChapterState, sortedChapters)
            }
            onReadPresence?.invoke(
                entry.effectiveTitle,
                currentChapter.name,
                pageIndicatorLabel,
                entry.effectiveCoverUrl,
            )
        }
    }

    fun stepPage(delta: Int) {
        if (pages.isEmpty()) return
        if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE) {
            val next = when {
                delta > 0 -> {
                    if (shiftDoublePage && currentPage == 0) {
                        1
                    } else {
                        currentPage + 2
                    }
                }

                delta < 0 -> {
                    if (shiftDoublePage && currentPage == 1) {
                        0
                    } else {
                        currentPage - 2
                    }
                }

                else -> currentPage
            }.coerceIn(0, pages.lastIndex)
            currentPage = next
        } else if (!isVerticalMode && settings.readerDualPageSplit && currentPageIsWide) {
            if (delta > 0) {
                if (splitHalfIndex == 0) {
                    splitHalfIndex = 1
                } else {
                    currentPage = (currentPage + 1).coerceIn(0, pages.lastIndex)
                    splitHalfIndex = 0
                }
            } else if (delta < 0) {
                if (splitHalfIndex == 1) {
                    splitHalfIndex = 0
                } else {
                    currentPage = (currentPage - 1).coerceIn(0, pages.lastIndex)
                    splitHalfIndex = 0
                }
            }
        } else {
            currentPage = (currentPage + delta).coerceIn(0, pages.lastIndex)
        }
    }

    fun handleTapAt(offset: Offset) {
        val w = viewportSize.width.coerceAtLeast(1).toFloat()
        val h = viewportSize.height.coerceAtLeast(1).toFloat()
        val rawNx = (offset.x / w).coerceIn(0f, 1f)
        val rawNy = (offset.y / h).coerceIn(0f, 1f)
        val invertMode = when {
            settings.readerTapInvertMode != TappingInvertMode.NONE -> settings.readerTapInvertMode
            settings.readerInvertTapZones -> TappingInvertMode.HORIZONTAL
            else -> TappingInvertMode.NONE
        }
        val (nx, ny) = applyTappingInvert(rawNx, rawNy, invertMode)
        val isRtl = effectiveReaderMode == ReaderMode.SINGLE_RTL ||
            (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage)
        val action = resolveTapAction(tapZoneMode, nx, ny)
        if (isVerticalMode) {
            val scrollStep = (h * 0.72f).coerceAtLeast(240f)
            when (action) {
                TapAction.MENU -> showHud = !showHud

                TapAction.NEXT, TapAction.RIGHT -> scope.launch {
                    if (settings.readerAnimateTransitions) {
                        webtoonState.animateScrollBy(scrollStep)
                    } else {
                        webtoonState.scrollBy(scrollStep)
                    }
                }

                TapAction.PREV, TapAction.LEFT -> scope.launch {
                    if (settings.readerAnimateTransitions) {
                        webtoonState.animateScrollBy(-scrollStep)
                    } else {
                        webtoonState.scrollBy(-scrollStep)
                    }
                }
            }
        } else {
            when (action) {
                TapAction.MENU -> showHud = !showHud
                TapAction.NEXT -> stepPage(1)
                TapAction.PREV -> stepPage(-1)
                TapAction.RIGHT -> stepPage(if (isRtl) -1 else 1)
                TapAction.LEFT -> stepPage(if (isRtl) 1 else -1)
            }
        }
    }

    fun savePageImage(page: ReaderPageData, setAsCover: Boolean) {
        scope.launch {
            val s = LocaleManager.currentStrings.value
            val bytes = withContext(Dispatchers.IO) {
                readPageBytes(page, networkHelper)
            }
            if (bytes == null || bytes.isEmpty()) {
                appState.showMessage(s.getOrDefault("decode_image_error", "Could not read image"))
                return@launch
            }
            val ext = guessPageExtension(page)
            if (setAsCover) {
                val dest = File(appState.paths.rootDir, "covers/cover_${entry.id}_${System.currentTimeMillis()}.$ext")
                withContext(Dispatchers.IO) {
                    dest.parentFile?.mkdirs()
                    dest.writeBytes(bytes)
                }
                appState.sqlDelight.updateCustomCover(entry, dest.toURI().toString(), appState.extrasStore)
                appState.showMessage(s.getOrDefault("cover_updated", "Cover updated"))
            } else {
                val safeSeries = entry.effectiveTitle.replace(Regex("""[\\/:*?"<>|]"""), "_")
                val baseSaveName = if (settings.readerCreateFolderPerManga) {
                    val folder = File(appState.paths.rootDir, "saved_pages/$safeSeries").apply { mkdirs() }
                    File(
                        folder,
                        "${currentChapter.name}_p${page.index + 1}.$ext".replace(Regex("""[\\/:*?"<>|]"""), "_"),
                    ).name
                } else {
                    "${safeSeries}_${currentChapter.name}_p${page.index + 1}.$ext"
                        .replace(Regex("""[\\/:*?"<>|]"""), "_")
                }
                val dest = pickFileSuspend(
                    title = s.getOrDefault("desktop_save_image", "Save image"),
                    extensions = listOf(ext, "png", "jpg", "webp").distinct(),
                    saveMode = true,
                    defaultName = baseSaveName,
                ) ?: return@launch
                if (settings.readerCreateFolderPerManga) {
                    val subDir = File(dest.parentFile, safeSeries).apply { mkdirs() }
                    val targetInSub = File(subDir, dest.name)
                    withContext(Dispatchers.IO) {
                        targetInSub.writeBytes(bytes)
                    }
                    appState.showMessage(appState.saveImageNotifier.formatSavedMessage(targetInSub))
                } else {
                    withContext(Dispatchers.IO) {
                        dest.writeBytes(bytes)
                    }
                    appState.showMessage(appState.saveImageNotifier.formatSavedMessage(dest))
                }
            }
        }
    }

    fun copyPageBitmapToClipboard(page: ReaderPageData) {
        scope.launch {
            val s = LocaleManager.currentStrings.value
            val ok = withContext(Dispatchers.IO) {
                val bytes = readPageBytes(page, networkHelper) ?: return@withContext false
                ClipboardImageHelper.copyImageBytes(bytes)
            }
            if (ok) {
                appState.showMessage(s.getOrDefault("desktop_copy_image", "Image copied"))
            } else {
                appState.showMessage(s.getOrDefault("decode_image_error", "Could not copy image"))
            }
        }
    }

    ReaderThemedContent(
        backgroundColor = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .onPointerEvent(PointerEventType.Scroll) { ev ->
                if (ev.keyboardModifiers.isCtrlPressed) {
                    val dy = ev.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (dy != 0f) {
                        val delta = if (dy < 0f) 0.12f else -0.12f
                        targetZoom = (targetZoom + delta).coerceIn(minZoomAllowed, 3.0f)
                        ev.changes.forEach { it.consume() }
                    }
                }
            }
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Escape -> {
                        when {
                            showDisplayDialog -> showDisplayDialog = false
                            actionTargetPage != null -> actionTargetPage = null
                            showChaptersPanel -> showChaptersPanel = false
                            else -> appState.pop()
                        }
                        true
                    }

                    Key.DirectionRight, Key.D, Key.Spacebar -> {
                        if (isVerticalMode && event.key == Key.Spacebar) {
                            scope.launch {
                                webtoonState.animateScrollBy((viewportSize.height * 0.72f).coerceAtLeast(240f))
                            }
                        } else {
                            val delta = if (effectiveReaderMode == ReaderMode.SINGLE_RTL ||
                                (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage)
                            ) {
                                -1
                            } else {
                                1
                            }
                            stepPage(delta)
                        }
                        true
                    }

                    Key.DirectionLeft, Key.A -> {
                        val delta = if (effectiveReaderMode == ReaderMode.SINGLE_RTL ||
                            (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage)
                        ) {
                            1
                        } else {
                            -1
                        }
                        stepPage(delta)
                        true
                    }

                    Key.Equals, Key.NumPadAdd -> {
                        targetZoom = (targetZoom + 0.15f).coerceAtMost(3.0f)
                        true
                    }

                    Key.Minus, Key.NumPadSubtract -> {
                        targetZoom = (targetZoom - 0.15f).coerceAtLeast(minZoomAllowed)
                        true
                    }

                    Key.Zero, Key.NumPad0 -> {
                        targetZoom = 1f
                        true
                    }

                    Key.F -> {
                        showHud = !showHud
                        true
                    }

                    Key.M -> {
                        val values = ReaderMode.entries
                        val next = values[(values.indexOf(effectiveReaderMode) + 1) % values.size]
                        appState.settingsStore.update {
                            it.copy(perMangaReaderMode = it.perMangaReaderMode + (entry.id to next))
                        }
                        true
                    }

                    else -> false
                }
            },
    ) {
        when {
            loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ReaderProgressIndicator()
            }

            errorMsg != null -> eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageError(message = errorMsg.orEmpty())

            pages.isEmpty() -> EmptyState(
                title = stringRes("page_list_empty_error", "No pages found"),
                subtitle = "",
            )

            isVerticalMode -> {
                val sidePadFraction = (webtoonViewer.settings.sidePaddingPercent / 100f)
                val maxWidthFraction = ((1f - sidePadFraction * 2f) * zoom).coerceIn(0.35f, 1f)
                val itemGap = if (effectiveReaderMode == ReaderMode.CONTINUOUS_VERTICAL) 14.dp else 0.dp
                val webtoonPages = webtoonViewer.adapter.items.filterIsInstance<WebtoonItem.Page>()
                    .mapNotNull { it.page.data }
                    .ifEmpty { pages }
                val webtoonLayoutManager = remember(webtoonState) { WebtoonLayoutManager(webtoonState) }
                WebtoonFrame(
                    modifier = Modifier
                        .fillMaxSize()
                        .readerTapGestures(
                            key = Triple(
                                tapZoneMode,
                                effectiveReaderMode,
                                viewportSize to settings.readerDoubleTapZoom,
                            ),
                            onTap = { offset -> handleTapAt(offset) },
                            onDoubleTap = {
                                if (settings.readerDoubleTapZoom) {
                                    targetZoom = if (targetZoom > 1.15f) 1f else 1.85f
                                }
                            },
                        ),
                ) {
                    WebtoonRecyclerView(
                        state = webtoonState,
                        itemSpacing = itemGap,
                        contentPadding = PaddingValues(vertical = 52.dp),
                    ) {
                        itemsIndexed(webtoonPages, key = { idx, _ -> idx }) { idx, page ->
                            LaunchedEffect(idx) {
                                currentPage = idx
                                webtoonViewer.tracker.update(
                                    idx,
                                    webtoonLayoutManager.firstVisibleItemScrollOffset().coerceAtLeast(0),
                                )
                            }
                            val domainPage = remember(idx, page) { DomainReaderPage(index = idx, data = page) }
                            val webtoonItemModifier = Modifier
                                .fillMaxWidth(maxWidthFraction)
                                .readerTapGestures(
                                    key = Triple(page.index, tapZoneMode, viewportSize),
                                    onTap = { localOffset ->
                                        val centeredX = (viewportSize.width / 2f)
                                        val clampedY = localOffset.y.coerceAtMost(viewportSize.height.toFloat())
                                        handleTapAt(Offset(centeredX, clampedY))
                                    },
                                    onLongTap = { actionTargetPage = page },
                                )
                            if (effectiveScaleType == ReaderScaleType.STRETCH) {
                                Box(modifier = webtoonItemModifier) {
                                    ReaderPageImageView(
                                        page = page,
                                        contentScale = ContentScale.FillBounds,
                                        cropBorders = settings.readerCropBorders,
                                        splitTallImages = settings.readerSplitTallImages,
                                        colorFilter = colorFilter,
                                        networkHelper = networkHelper,
                                    )
                                }
                            } else {
                                WebtoonPageHolder(
                                    page = domainPage,
                                    cropBorders = settings.readerCropBorders,
                                    splitTallImages = settings.readerSplitTallImages,
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                    modifier = webtoonItemModifier,
                                )
                            }
                        }

                        if (settings.readerShowTransitions) {
                            item(key = "transition_card") {
                                WebtoonTransitionHolder(
                                    currentChapter = activeChapterState,
                                    prevChapter = prevChapter,
                                    nextChapter = nextChapter,
                                    onSelectChapter = { currentChapter = it },
                                    modifier = Modifier
                                        .fillMaxWidth(maxWidthFraction.coerceAtMost(0.75f))
                                        .padding(vertical = 24.dp, horizontal = 16.dp),
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(webtoonState)
                    if (settings.readerVerticalNavigator && pages.size > 1) {
                        val navAlign = if (settings.readerVerticalNavigatorOnLeft) {
                            Alignment.CenterStart
                        } else {
                            Alignment.CenterEnd
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(navAlign)
                                .padding(horizontal = 12.dp, vertical = 72.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        val prev = (currentPage - 1).coerceAtLeast(0)
                                        currentPage = prev
                                        scope.launch { webtoonState.animateScrollToItem(prev) }
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "${(currentPage + 1).coerceIn(1, pages.size)}\n${pages.size}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                IconButton(
                                    onClick = {
                                        val next = (currentPage + 1).coerceAtMost(pages.lastIndex)
                                        currentPage = next
                                        scope.launch { webtoonState.animateScrollToItem(next) }
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            effectiveReaderMode == ReaderMode.DOUBLE_PAGE -> {
                val firstPage = pages.getOrNull(doublePagePair.first)
                val secondPage = doublePagePair.second?.let { pages.getOrNull(it) }
                val leftPage = if (settings.readerInvertDoublePage) secondPage else firstPage
                val rightPage = if (settings.readerInvertDoublePage) firstPage else secondPage
                val atEnd = (doublePagePair.second ?: doublePagePair.first) >= pages.lastIndex

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(
                            tapZoneMode,
                            effectiveReaderMode,
                            settings.readerInvertDoublePage,
                            viewportSize,
                            pages.size,
                            currentPage,
                        ) {
                            detectTapGestures(
                                onTap = { offset -> handleTapAt(offset) },
                                onLongPress = { offset ->
                                    val target = if (offset.x < viewportSize.width / 2f) {
                                        leftPage ?: rightPage
                                    } else {
                                        rightPage ?: leftPage
                                    }
                                    actionTargetPage = target
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(zoom.coerceIn(0.5f, 1f)).padding(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (leftPage != null) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = if (rightPage != null) Alignment.CenterEnd else Alignment.Center,
                            ) {
                                ReaderPageImage(
                                    page = leftPage,
                                    contentScale = ContentScale.Fit,
                                    cropBorders = settings.readerCropBorders,
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                    fillMaxWidth = false,
                                )
                            }
                        }
                        if (leftPage != null && rightPage != null && doublePageCenterGap > 0.dp) {
                            Spacer(Modifier.width(doublePageCenterGap))
                        }
                        if (rightPage != null) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = if (leftPage != null) Alignment.CenterStart else Alignment.Center,
                            ) {
                                ReaderPageImage(
                                    page = rightPage,
                                    contentScale = ContentScale.Fit,
                                    cropBorders = settings.readerCropBorders,
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                    fillMaxWidth = false,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { stepPage(if (settings.readerInvertDoublePage) 1 else -1) },
                        modifier = Modifier.align(Alignment.CenterStart).padding(12.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = stringRes("action_previous_chapter", "Previous"),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { stepPage(if (settings.readerInvertDoublePage) -1 else 1) },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringRes("action_next_chapter", "Next"),
                            tint = Color.White,
                        )
                    }

                    if (atEnd && settings.readerShowTransitions && !showHud) {
                        PagerTransitionHolder(
                            currentChapter = activeChapterState,
                            prevChapter = prevChapter,
                            nextChapter = nextChapter,
                            onSelectChapter = { currentChapter = it },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp).width(440.dp),
                        )
                    }
                }
            }

            else -> {
                val pagerPages = pagerAdapter.items.filterIsInstance<PagerItem.Page>()
                    .mapNotNull { it.page.data }
                    .ifEmpty { pages }
                val safeIdx = currentPage.coerceIn(0, pagerPages.lastIndex)
                val activePage = pagerPages[safeIdx]
                val atEnd = safeIdx >= pagerPages.lastIndex
                val isRtlSingle = pagerViewer.config.isRtl
                val dualSplitSide = if (settings.readerDualPageSplit) {
                    val wantRightHalf = if (isRtlSingle) splitHalfIndex == 0 else splitHalfIndex == 1
                    if (wantRightHalf) 1 else 0
                } else {
                    null
                }
                val effectiveSingleScale = if (settings.readerLandscapeZoom &&
                    currentPageIsWide &&
                    !settings.readerDualPageSplit
                ) {
                    ContentScale.FillHeight
                } else {
                    contentScale
                }

                val activeDomainPage = remember(safeIdx, activePage) {
                    DomainReaderPage(index = safeIdx, data = activePage)
                }
                Pager(
                    modifier = Modifier
                        .fillMaxSize()
                        .readerTapGestures(
                            key = listOf(
                                tapZoneMode,
                                effectiveReaderMode,
                                settings.readerInvertTapZones,
                                settings.readerDualPageSplit,
                                currentPageIsWide,
                                splitHalfIndex,
                                viewportSize,
                                pages.size,
                                safeIdx,
                            ),
                            onTap = { offset -> handleTapAt(offset) },
                            onDoubleTap = {
                                if (settings.readerDoubleTapZoom) {
                                    targetZoom = if (targetZoom > 1.15f) 1f else 2.0f
                                }
                            },
                            onLongTap = { actionTargetPage = activePage },
                        ),
                ) {
                    val pageKey = "$safeIdx:${dualSplitSide ?: -1}"
                    if (settings.readerAnimateTransitions) {
                        AnimatedContent(
                            targetState = pageKey,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                            modifier = Modifier
                                .fillMaxSize(zoom.coerceIn(0.5f, 1f))
                                .align(Alignment.Center),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = zoomStartAlignment,
                            ) {
                                ReaderPageImageView(
                                    page = activePage,
                                    contentScale = effectiveSingleScale,
                                    cropBorders = settings.readerCropBorders,
                                    splitTallImages = settings.readerSplitTallImages,
                                    dualPageSplitSide = dualSplitSide,
                                    onWideDetected = { currentPageIsWide = it },
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                    fillMaxWidth = effectiveScaleType == ReaderScaleType.FIT_WIDTH ||
                                        effectiveScaleType == ReaderScaleType.STRETCH,
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(zoom.coerceIn(0.5f, 1f))
                                .align(Alignment.Center),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (dualSplitSide == null &&
                                effectiveScaleType != ReaderScaleType.FIT_WIDTH &&
                                effectiveScaleType != ReaderScaleType.STRETCH
                            ) {
                                PagerPageHolder(
                                    page = activeDomainPage,
                                    contentScale = effectiveSingleScale,
                                    cropBorders = settings.readerCropBorders,
                                    splitTallImages = settings.readerSplitTallImages,
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                )
                            } else {
                                ReaderPageImageView(
                                    page = activePage,
                                    contentScale = effectiveSingleScale,
                                    cropBorders = settings.readerCropBorders,
                                    splitTallImages = settings.readerSplitTallImages,
                                    dualPageSplitSide = dualSplitSide,
                                    onWideDetected = { currentPageIsWide = it },
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                    fillMaxWidth = effectiveScaleType == ReaderScaleType.FIT_WIDTH ||
                                        effectiveScaleType == ReaderScaleType.STRETCH,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { stepPage(if (effectiveReaderMode == ReaderMode.SINGLE_RTL) 1 else -1) },
                        modifier = Modifier.align(Alignment.CenterStart).padding(16.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = stringRes("action_previous_chapter", "Previous"),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { stepPage(if (effectiveReaderMode == ReaderMode.SINGLE_RTL) -1 else 1) },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringRes("action_next_chapter", "Next"),
                            tint = Color.White,
                        )
                    }

                    if (atEnd && settings.readerShowTransitions && !showHud) {
                        PagerTransitionHolder(
                            currentChapter = activeChapterState,
                            prevChapter = prevChapter,
                            nextChapter = nextChapter,
                            onSelectChapter = { currentChapter = it },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp).width(440.dp),
                        )
                    }
                }
            }
        }

        // Non-interactive Custom Brightness, Per-Manga Preset, & Tint Color Filter Overlays
        DisplayRefreshHost(modifier = Modifier.fillMaxSize()) {
            ReaderContentOverlay(
                settings = settings,
                effectiveColorPreset = effectiveColorPreset,
            )
            ReaderNavigationOverlay(
                mode = tapZoneMode,
                visible =
                showDirectionPill && !loading && pages.isNotEmpty() && settings.readerTapZoneMode != "DISABLED",
            )
        }

        // Subtle brief Reading Direction indicator pill on chapter open
        AnimatedVisibility(
            visible = showDirectionPill && !loading && pages.isNotEmpty(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (showHud) 68.dp else 20.dp),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color.White,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = effectiveReaderMode.localizedLabel(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // Page indicator when HUD is hidden
        if (!showHud && settings.readerShowPageNumber && pages.isNotEmpty()) {
            PageIndicatorText(
                label = pageIndicatorLabel,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            )
        }

        // Top HUD
        AnimatedVisibility(visible = showHud, modifier = Modifier.align(Alignment.TopCenter)) {
            TopReaderBar(
                title = entry.effectiveTitle,
                chapterName = activeChapterState.name,
                bookmarked = activeChapterState.bookmark,
                modeMenuExpanded = showModeMenu,
                selectedMode = effectiveReaderMode,
                isVerticalMode = isVerticalMode,
                autoScrollActive = autoScrollActive,
                autoScrollSpeed = autoScrollSpeed,
                showAutoScrollBar = settings.readerShowAutoScrollBar,
                chaptersPanelOpen = showChaptersPanel,
                zoom = zoom,
                onBack = { appState.pop() },
                onToggleBookmark = {
                    val nextBookmark = !activeChapterState.bookmark
                    appState.sqlDelight.updateChapterById(activeChapterState.id, bookmark = nextBookmark)
                    chapterStateMap[activeChapterState.id] = activeChapterState.copy(bookmark = nextBookmark)
                },
                onModeMenuExpandedChange = { showModeMenu = it },
                onSelectMode = { mode ->
                    appState.settingsStore.update {
                        it.copy(perMangaReaderMode = it.perMangaReaderMode + (entry.id to mode))
                    }
                },
                onToggleAutoScroll = { autoScrollActive = !autoScrollActive },
                onAutoScrollSpeedChange = { spd ->
                    appState.settingsStore.update { it.copy(readerAutoScrollSpeed = spd) }
                },
                onToggleChaptersPanel = { showChaptersPanel = !showChaptersPanel },
                onOpenDisplayDialog = { showDisplayDialog = true },
                onZoomOut = { targetZoom = (targetZoom - 0.15f).coerceAtLeast(minZoomAllowed) },
                onZoomReset = { targetZoom = 1f },
                onZoomIn = { targetZoom = (targetZoom + 0.15f).coerceAtMost(3.0f) },
            )
        }

        // Bottom HUD
        AnimatedVisibility(visible = showHud && pages.isNotEmpty(), modifier = Modifier.align(Alignment.BottomCenter)) {
            BottomReaderBar(
                currentPage = currentPage,
                totalPages = pages.size,
                pageIndicatorLabel = pageIndicatorLabel,
                isRtl = effectiveReaderMode == ReaderMode.SINGLE_RTL ||
                    (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage),
                hasPrevChapter = prevChapter != null,
                hasNextChapter = nextChapter != null,
                onPrevChapter = { prevChapter?.let { currentChapter = it } },
                onNextChapter = { nextChapter?.let { currentChapter = it } },
                onPageChange = { currentPage = it },
                onOpenPageActions = { actionTargetPage = pages.getOrNull(currentPage.coerceIn(0, pages.lastIndex)) },
                enabledButtons = settings.readerBottomButtons,
                cropEnabled = settings.readerCropBorders,
                doublePages = effectiveReaderMode == ReaderMode.DOUBLE_PAGE,
                onToggleChapters = { showChaptersPanel = !showChaptersPanel },
                onClickWebView = if (entry.url.startsWith("http")) {
                    { openUrlInBrowser(entry.url) }
                } else {
                    null
                },
                onClickShare = if (entry.url.startsWith("http")) {
                    {
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                StringSelection(entry.url),
                                null,
                            )
                        }
                        appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                    }
                } else {
                    null
                },
                onClickReadingMode = { showModeMenu = true },
                onClickCropBorder = {
                    appState.settingsStore.update { it.copy(readerCropBorders = !it.readerCropBorders) }
                },
                onClickPageLayout = {
                    val next = when (settings.readerPageLayout) {
                        "SINGLE_PAGE" -> "DOUBLE_PAGES"
                        "DOUBLE_PAGES" -> "AUTOMATIC"
                        else -> "SINGLE_PAGE"
                    }
                    appState.settingsStore.update {
                        it.copy(readerExtra = it.readerExtra.copy(readerPageLayout = next))
                    }
                },
                onClickShiftPage = { shiftDoublePage = !shiftDoublePage },
            )
        }

        // Chapters side panel with DesktopVerticalScrollbar + missing chapter gap indicators
        AnimatedVisibility(
            visible = showChaptersPanel,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.width(340.dp).fillMaxHeight(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${stringRes("chapters", "Chapters")} (${sortedChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { showChaptersPanel = false }) {
                            Icon(Icons.Default.Close, contentDescription = stringRes("action_close", "Close"))
                        }
                    }
                    HorizontalDivider()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = chaptersListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(sortedChapters, key = { _, ch -> ch.id }) { idx, chBase ->
                                val ch = chapterStateMap[chBase.id] ?: chBase
                                val isCurrent = ch.id == currentChapter.id
                                val prevInList = sortedChapters.getOrNull(idx - 1)
                                val gapBefore = if (prevInList != null) {
                                    calculateChapterGap(ch.chapterNumber, prevInList.chapterNumber)
                                } else {
                                    0
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (gapBefore > 0) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            HorizontalDivider(modifier = Modifier.weight(1f))
                                            Text(
                                                text = pluralRes("missing_chapters", gapBefore, gapBefore),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                            HorizontalDivider(modifier = Modifier.weight(1f))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isCurrent) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    Color.Transparent
                                                },
                                            )
                                            .clickable {
                                                currentChapter = ch
                                                showChaptersPanel = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = ch.name,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else if (ch.read) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextBm = !ch.bookmark
                                                appState.sqlDelight.updateChapterById(ch.id, bookmark = nextBm)
                                                chapterStateMap[ch.id] = ch.copy(bookmark = nextBm)
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                if (ch.bookmark) {
                                                    Icons.Default.Bookmark
                                                } else {
                                                    Icons.Default.BookmarkBorder
                                                },
                                                contentDescription = stringRes("action_bookmark", "Bookmark"),
                                                tint = if (ch.bookmark) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        DesktopVerticalScrollbar(chaptersListState)
                    }
                }
            }
        }
    }

    // Display, Per-Manga Presets, Tap Zones & Color Filters Dialog
    if (showDisplayDialog) {
        val hasPerMangaOverrides = settings.perMangaReaderMode.containsKey(entry.id) ||
            settings.perMangaScaleType.containsKey(entry.id) ||
            settings.perMangaColorPreset.containsKey(entry.id)
        ReaderSettingsDialog(
            settings = settings,
            strings = strings,
            hasPerMangaOverrides = hasPerMangaOverrides,
            effectiveReaderMode = effectiveReaderMode,
            effectiveScaleType = effectiveScaleType,
            effectiveColorPreset = effectiveColorPreset,
            tapZoneMode = tapZoneMode,
            autoScrollSpeed = autoScrollSpeed,
            verticalPagerActive = verticalPagerActive,
            smartFitActive = smartFitActive,
            useAutoBg = useAutoBg,
            shiftDoublePage = shiftDoublePage,
            onResetOverrides = {
                readerSettingsViewModel.resetPerMangaOverrides(entry.id)
            },
            onSelectReaderMode = { mode ->
                verticalPagerActive = false
                readerSettingsViewModel.setPerMangaReaderMode(entry.id, mode)
            },
            onToggleVerticalPager = { verticalPagerActive = !verticalPagerActive },
            onSelectScaleType = { st ->
                smartFitActive = false
                readerSettingsViewModel.setPerMangaScaleType(entry.id, st)
            },
            onToggleSmartFit = { smartFitActive = !smartFitActive },
            onSelectColorPreset = { preset ->
                appState.settingsStore.update {
                    val updated = if (preset == ReaderColorPreset.DEFAULT) {
                        it.perMangaColorPreset - entry.id
                    } else {
                        it.perMangaColorPreset + (entry.id to preset.id)
                    }
                    it.copy(perMangaColorPreset = updated)
                }
            },
            onSelectBackground = { bg ->
                useAutoBg = false
                appState.settingsStore.update { it.copy(readerBackground = bg) }
            },
            onToggleAutoBg = { useAutoBg = !useAutoBg },
            onShiftDoublePageChange = { shiftDoublePage = it },
            onUpdateSettings = { transform -> appState.settingsStore.update(transform) },
            onDismiss = { showDisplayDialog = false },
        )
    }

    // Page Actions Dialog (Save, Copy Image Bitmap, Copy URL/Path, Set as Cover)
    actionTargetPage?.let { targetPage ->
        ReaderPageActionsDialog(
            pageNumber = targetPage.index + 1,
            onSave = {
                actionTargetPage = null
                savePageImage(targetPage, setAsCover = false)
            },
            onCopyImage = {
                actionTargetPage = null
                copyPageBitmapToClipboard(targetPage)
            },
            onCopyLink = {
                val textToCopy = when (targetPage) {
                    is ReaderPageData.Remote -> targetPage.imageUrl

                    is ReaderPageData.LocalFile -> targetPage.file.absolutePath

                    is ReaderPageData.LocalZip -> {
                        "${targetPage.zipFile.absolutePath}!/${targetPage.entryName}"
                    }
                }
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(
                        StringSelection(textToCopy),
                        null,
                    )
                }
                actionTargetPage = null
                appState.showMessage(strings.getOrDefault("action_copy_link", "Copied"))
            },
            onSetAsCover = {
                actionTargetPage = null
                savePageImage(targetPage, setAsCover = true)
            },
            onDismiss = { actionTargetPage = null },
        )
    }
}
