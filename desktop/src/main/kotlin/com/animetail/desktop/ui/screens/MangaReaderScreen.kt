package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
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
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderBlendMode
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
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
import com.animetail.desktop.ui.components.pickFileSuspend
import eu.kanade.tachiyomi.network.NetworkHelper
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
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import org.jetbrains.skia.Image as SkiaImage

private enum class TapZoneMode(val id: String, val stringKey: String, val fallback: String) {
    L_SHAPED("L_SHAPED", "desktop_tap_zone_l_shaped", "L-shaped"),
    EDGE("EDGE", "desktop_tap_zone_edge", "Edge"),
    KINDLISH("KINDLISH", "desktop_tap_zone_kindlish", "Kindlish"),
    RIGHT_AND_LEFT("RIGHT_AND_LEFT", "desktop_tap_zone_right_left", "Right & Left"),
    DISABLED("DISABLED", "desktop_tap_zone_disabled", "Disabled"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallback)

    companion object {
        fun fromId(raw: String): TapZoneMode = entries.firstOrNull { it.id == raw } ?: L_SHAPED
    }
}

private enum class TapAction {
    PREV,
    NEXT,
    LEFT,
    RIGHT,
    MENU,
}

private enum class ReaderColorPreset(val id: String, val stringKey: String, val fallback: String) {
    DEFAULT("DEFAULT", "label_default", "Default"),
    SEPIA("SEPIA", "desktop_preset_sepia", "Sepia"),
    NIGHT("NIGHT", "desktop_preset_night", "Night dim"),
    GRAYSCALE("GRAYSCALE", "pref_grayscale", "Grayscale"),
    INVERTED("INVERTED", "pref_inverted_colors", "Inverted"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallback)

    companion object {
        fun fromId(raw: String?): ReaderColorPreset = entries.firstOrNull { it.id == raw } ?: DEFAULT
    }
}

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
    var currentChapter by remember(initialChapter.id) { mutableStateOf(initialChapter) }
    var pages by remember(currentChapter.id) { mutableStateOf<List<ReaderPageData>>(emptyList()) }
    var loading by remember(currentChapter.id) { mutableStateOf(true) }
    var errorMsg by remember(currentChapter.id) { mutableStateOf<String?>(null) }

    // Per-manga overrides with fallback to global settings (incl. readerPageLayout)
    var autoDetectedWebtoon by remember(entry.id) { mutableStateOf(false) }
    val globalFallbackMode = remember(settings.readerMode, settings.readerPageLayout) {
        when (settings.readerPageLayout.uppercase(Locale.ROOT)) {
            "DOUBLE_PAGE" -> ReaderMode.DOUBLE_PAGE
            "SINGLE_PAGE" -> if (settings.readerMode == ReaderMode.DOUBLE_PAGE) ReaderMode.SINGLE_LTR else settings.readerMode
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
        mutableIntStateOf(
            if (settings.readerPreserveReadingPosition) currentChapter.lastPageRead.toInt() else currentChapter.lastPageRead.toInt(),
        )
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

    val chIndex = sortedChapters.indexOfFirst { it.id == currentChapter.id }
    fun findAdjacentChapter(direction: Int): ChapterItem? {
        if (chIndex < 0) return null
        val curNum = currentChapter.chapterNumber
        var idx = chIndex + direction
        while (idx in sortedChapters.indices) {
            val cand = sortedChapters[idx]
            val isDupe = settings.readerSkipDupeChapters &&
                curNum >= 0.0 && cand.chapterNumber == curNum && cand.id != currentChapter.id
            val isRead = settings.readerSkipReadChapters && (chapterStateMap[cand.id]?.read ?: cand.read)
            val isFiltered = settings.readerSkipFilteredChapters &&
                cand.scanlator != null &&
                !currentChapter.scanlator.isNullOrBlank() &&
                !cand.scanlator.equals(currentChapter.scanlator, ignoreCase = true) &&
                cand.chapterNumber == curNum
            if (!isDupe && !isRead && !isFiltered) return cand
            idx += direction
        }
        return sortedChapters.getOrNull(chIndex + direction)
    }
    val prevChapter = remember(chIndex, sortedChapters, chapterStateMap.size, settings.readerSkipReadChapters, settings.readerSkipDupeChapters, settings.readerSkipFilteredChapters) {
        findAdjacentChapter(-1)
    }
    val nextChapter = remember(chIndex, sortedChapters, chapterStateMap.size, settings.readerSkipReadChapters, settings.readerSkipDupeChapters, settings.readerSkipFilteredChapters) {
        findAdjacentChapter(1)
    }
    val activeChapterState = chapterStateMap[currentChapter.id] ?: currentChapter

    val bgColor = when (settings.readerBackground) {
        ReaderBackground.BLACK -> Color.Black
        ReaderBackground.GRAY -> Color(0xFF202124)
        ReaderBackground.WHITE -> Color(0xFFF5F5F5)
    }

    val effectiveGrayscale = settings.readerGrayscale || effectiveColorPreset == ReaderColorPreset.GRAYSCALE
    val effectiveInverted = settings.readerInvertedColors || effectiveColorPreset == ReaderColorPreset.INVERTED
    val colorFilter = remember(effectiveGrayscale, effectiveInverted) {
        buildReaderColorFilter(
            grayscale = effectiveGrayscale,
            inverted = effectiveInverted,
        )
    }

    val contentScale = when (effectiveScaleType) {
        ReaderScaleType.FIT_WIDTH -> ContentScale.FillWidth
        ReaderScaleType.FIT_HEIGHT -> ContentScale.FillHeight
        ReaderScaleType.FIT_SCREEN -> ContentScale.Fit
        ReaderScaleType.ORIGINAL -> ContentScale.None
        ReaderScaleType.STRETCH -> ContentScale.FillBounds
    }

    val isVerticalMode = effectiveReaderMode == ReaderMode.WEBTOON ||
        effectiveReaderMode == ReaderMode.CONTINUOUS_VERTICAL

    val doublePagePair = remember(currentPage, pages.size, shiftDoublePage) {
        computeDoublePagePair(currentPage, pages.size, shiftDoublePage)
    }

    val pageIndicatorLabel = remember(currentPage, pages.size, effectiveReaderMode, doublePagePair) {
        if (pages.isEmpty()) {
            "0 / 0"
        } else if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && doublePagePair.second != null) {
            "${doublePagePair.first + 1}-${doublePagePair.second!! + 1} / ${pages.size}"
        } else {
            "${(currentPage + 1).coerceIn(1, pages.size)} / ${pages.size}"
        }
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

    // Load chapter pages (offline resolver first, then extension source)
    LaunchedEffect(currentChapter.id) {
        loading = true
        errorMsg = null
        autoScrollActive = false
        val offlineFile = withContext(Dispatchers.IO) {
            offlineChapterResolver?.invoke(entry, currentChapter)?.takeIf { it.exists() }
        }
        if (offlineFile != null) {
            val localPages = withContext(Dispatchers.IO) {
                LocalSources.readLocalChapterPages(offlineFile.absolutePath).map { page ->
                    when (page) {
                        is LocalMangaPage.FilePage -> ReaderPageData.LocalFile(page.index, page.file)
                        is LocalMangaPage.ZipPage -> ReaderPageData.LocalZip(page.index, page.zipFile, page.entryName)
                    }
                }
            }
            if (localPages.isNotEmpty()) {
                pages = localPages
                if (currentPage >= localPages.size) currentPage = 0
                loading = false
                return@LaunchedEffect
            }
        }
        runCatching {
            appState.extensionManager.fetchReaderPages(entry, currentChapter)
        }.onSuccess { list ->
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
            var tallCount = 0
            val sample = pages.take(3)
            sample.forEach { pg ->
                runCatching {
                    val bytes = readPageBytes(pg, networkHelper) ?: return@runCatching
                    val img = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching
                    if (img.width > 0 && img.height.toFloat() / img.width.toFloat() >= 1.85f) {
                        tallCount++
                    }
                }
            }
            tallCount >= minOf(2, sample.size) && sample.isNotEmpty()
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

    // Save progress, sync tracker, and update Discord presence
    LaunchedEffect(currentPage, pages.size, currentChapter.id) {
        if (pages.isNotEmpty()) {
            val isLast = if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && doublePagePair.second != null) {
                doublePagePair.second!! >= pages.lastIndex
            } else {
                currentPage >= pages.lastIndex
            }
            appState.db.updateChapterProgress(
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
        val nx = (offset.x / w).coerceIn(0f, 1f)
        val ny = (offset.y / h).coerceIn(0f, 1f)
        val isRtl = effectiveReaderMode == ReaderMode.SINGLE_RTL ||
            (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage)
        val rawAction = resolveTapAction(tapZoneMode, nx, ny)
        val action = if (settings.readerInvertTapZones) {
            when (rawAction) {
                TapAction.LEFT -> TapAction.RIGHT
                TapAction.RIGHT -> TapAction.LEFT
                TapAction.PREV -> TapAction.NEXT
                TapAction.NEXT -> TapAction.PREV
                TapAction.MENU -> TapAction.MENU
            }
        } else {
            rawAction
        }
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
                appState.db.updateCustomCover(entry.id, dest.toURI().toString())
                appState.showMessage(s.getOrDefault("cover_updated", "Cover updated"))
            } else {
                val safeSeries = entry.effectiveTitle.replace(Regex("""[\\/:*?"<>|]"""), "_")
                val baseSaveName = if (settings.readerCreateFolderPerManga) {
                    val folder = File(appState.paths.rootDir, "saved_pages/$safeSeries").apply { mkdirs() }
                    File(folder, "${currentChapter.name}_p${page.index + 1}.$ext".replace(Regex("""[\\/:*?"<>|]"""), "_")).name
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
                    appState.showMessage("${s.getOrDefault("action_save", "Save")}: ${safeSeries}/${targetInSub.name}")
                } else {
                    withContext(Dispatchers.IO) {
                        dest.writeBytes(bytes)
                    }
                    appState.showMessage("${s.getOrDefault("action_save", "Save")}: ${dest.name}")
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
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
            loading -> LoadingState(stringRes("transition_pages_loading", "Loading pages…"))

            errorMsg != null -> EmptyState(
                title = stringRes("transition_pages_error", "Failed to load pages", ""),
                subtitle = errorMsg.orEmpty(),
            )

            pages.isEmpty() -> EmptyState(
                title = stringRes("page_list_empty_error", "No pages found"),
                subtitle = "",
            )

            isVerticalMode -> {
                val sidePadFraction = (settings.readerWebtoonSidePadding.coerceIn(0, 25) / 100f)
                val maxWidthFraction = ((1f - sidePadFraction * 2f) * zoom).coerceIn(0.35f, 1f)
                val itemGap = if (effectiveReaderMode == ReaderMode.CONTINUOUS_VERTICAL) 14.dp else 0.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tapZoneMode, effectiveReaderMode, viewportSize, settings.readerDoubleTapZoom) {
                            detectTapGestures(
                                onTap = { offset -> handleTapAt(offset) },
                                onDoubleTap = {
                                    if (settings.readerDoubleTapZoom) {
                                        targetZoom = if (targetZoom > 1.15f) 1f else 1.85f
                                    }
                                },
                            )
                        },
                ) {
                    LazyColumn(
                        state = webtoonState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(vertical = 52.dp),
                        verticalArrangement = Arrangement.spacedBy(itemGap),
                    ) {
                        itemsIndexed(pages, key = { idx, _ -> idx }) { idx, page ->
                            LaunchedEffect(idx) {
                                currentPage = idx
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(maxWidthFraction)
                                    .pointerInput(page.index, tapZoneMode, viewportSize) {
                                        detectTapGestures(
                                            onTap = { localOffset ->
                                                val centeredX =
                                                    (viewportSize.width - size.width) / 2f + localOffset.x
                                                val clampedY = localOffset.y.coerceAtMost(
                                                    viewportSize.height.toFloat(),
                                                )
                                                handleTapAt(Offset(centeredX, clampedY))
                                            },
                                            onLongPress = { actionTargetPage = page },
                                        )
                                    },
                            ) {
                                ReaderPageImage(
                                    page = page,
                                    contentScale = if (effectiveScaleType == ReaderScaleType.STRETCH) {
                                        ContentScale.FillBounds
                                    } else {
                                        ContentScale.FillWidth
                                    },
                                    cropBorders = settings.readerCropBorders,
                                    splitTallImages = settings.readerSplitTallImages,
                                    colorFilter = colorFilter,
                                    networkHelper = networkHelper,
                                )
                            }
                        }

                        if (settings.readerShowTransitions) {
                            item(key = "transition_card") {
                                ChapterTransitionCard(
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
                                    Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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
                        ChapterTransitionCard(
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
                val safeIdx = currentPage.coerceIn(0, pages.lastIndex)
                val activePage = pages[safeIdx]
                val atEnd = safeIdx >= pages.lastIndex
                val isRtlSingle = effectiveReaderMode == ReaderMode.SINGLE_RTL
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(
                            tapZoneMode,
                            effectiveReaderMode,
                            settings.readerInvertTapZones,
                            settings.readerDualPageSplit,
                            currentPageIsWide,
                            splitHalfIndex,
                            viewportSize,
                            pages.size,
                            safeIdx,
                        ) {
                            detectTapGestures(
                                onTap = { offset -> handleTapAt(offset) },
                                onDoubleTap = {
                                    if (settings.readerDoubleTapZoom) {
                                        targetZoom = if (targetZoom > 1.15f) 1f else 2.0f
                                    }
                                },
                                onLongPress = { actionTargetPage = activePage },
                            )
                        },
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
                                ReaderPageImage(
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
                            ReaderPageImage(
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
                        ChapterTransitionCard(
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
        val effectiveBrightness = when (effectiveColorPreset) {
            ReaderColorPreset.NIGHT -> (settings.readerCustomBrightness - 35).coerceIn(-75, 100)
            else -> settings.readerCustomBrightness
        }
        if (effectiveBrightness < 0) {
            val dimAlpha = (-effectiveBrightness / 100f).coerceIn(0f, 0.75f)
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
        } else if (effectiveBrightness > 0) {
            val brightAlpha = (effectiveBrightness / 100f * 0.55f).coerceIn(0f, 0.55f)
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = brightAlpha)))
        }
        if (effectiveColorPreset == ReaderColorPreset.SEPIA) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = Color(0x45D4A36A), blendMode = BlendMode.Multiply)
            }
        }
        if (settings.readerColorFilterEnabled) {
            val tint = Color(
                red = settings.readerColorFilterR.coerceIn(0, 255) / 255f,
                green = settings.readerColorFilterG.coerceIn(0, 255) / 255f,
                blue = settings.readerColorFilterB.coerceIn(0, 255) / 255f,
                alpha = settings.readerColorFilterA.coerceIn(0, 255) / 255f,
            )
            val blend = settings.readerColorFilterBlend.toComposeBlendMode()
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = tint, blendMode = blend)
            }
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
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            ) {
                Text(
                    text = pageIndicatorLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        // Top HUD
        AnimatedVisibility(visible = showHud, modifier = Modifier.align(Alignment.TopCenter)) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = { appState.pop() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringRes("action_close", "Back"),
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.effectiveTitle,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            activeChapterState.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Bookmark chapter toggle
                    IconButton(
                        onClick = {
                            val nextBookmark = !activeChapterState.bookmark
                            appState.db.setChapterBookmark(activeChapterState.id, nextBookmark)
                            chapterStateMap[activeChapterState.id] = activeChapterState.copy(bookmark = nextBookmark)
                        },
                    ) {
                        Icon(
                            if (activeChapterState.bookmark) {
                                Icons.Default.Bookmark
                            } else {
                                Icons.Default.BookmarkBorder
                            },
                            contentDescription = stringRes("action_bookmark", "Bookmark"),
                            tint = if (activeChapterState.bookmark) MaterialTheme.colorScheme.primary else Color.White,
                        )
                    }

                    // Per-manga Reading Mode dropdown
                    Box {
                        Button(onClick = { showModeMenu = true }) {
                            Text(effectiveReaderMode.localizedLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                            ReaderMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            mode.localizedLabel(),
                                            fontWeight = if (mode == effectiveReaderMode) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                        )
                                    },
                                    onClick = {
                                        appState.settingsStore.update {
                                            it.copy(perMangaReaderMode = it.perMangaReaderMode + (entry.id to mode))
                                        }
                                        showModeMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Auto-scroll toggle + inline speed slider (vertical modes)
                    if (isVerticalMode) {
                        IconButton(onClick = { autoScrollActive = !autoScrollActive }) {
                            Icon(
                                if (autoScrollActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringRes("desktop_auto_scroll_speed", "Auto-scroll"),
                                tint = if (autoScrollActive) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                        if (autoScrollActive && settings.readerShowAutoScrollBar) {
                            Slider(
                                value = autoScrollSpeed,
                                onValueChange = { spd ->
                                    appState.settingsStore.update { it.copy(readerAutoScrollSpeed = spd) }
                                },
                                valueRange = 0.5f..10f,
                                modifier = Modifier.width(96.dp),
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", autoScrollSpeed),
                                color = Color.White,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    // Chapters list panel toggle
                    IconButton(onClick = { showChaptersPanel = !showChaptersPanel }) {
                        Icon(
                            Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = stringRes("chapters", "Chapters"),
                            tint = if (showChaptersPanel) MaterialTheme.colorScheme.primary else Color.White,
                        )
                    }

                    // Display & Color filter dialog button
                    IconButton(onClick = { showDisplayDialog = true }) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = stringRes("pref_reader_summary", "Display"),
                            tint = Color.White,
                        )
                    }

                    IconButton(onClick = { targetZoom = (targetZoom - 0.15f).coerceAtLeast(minZoomAllowed) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "-", tint = Color.White)
                    }
                    Text(
                        "${(zoom * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { targetZoom = 1f },
                    )
                    IconButton(onClick = { targetZoom = (targetZoom + 0.15f).coerceAtMost(3.0f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "+", tint = Color.White)
                    }
                }
            }
        }

        // Bottom HUD
        AnimatedVisibility(visible = showHud && pages.isNotEmpty(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(
                        onClick = { prevChapter?.let { currentChapter = it } },
                        enabled = prevChapter != null,
                    ) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            contentDescription = stringRes("action_previous_chapter", "Previous"),
                            tint = Color.White,
                        )
                    }
                    Text(pageIndicatorLabel, color = Color.White, fontSize = 12.sp)
                    val isRtlSlider = effectiveReaderMode == ReaderMode.SINGLE_RTL ||
                        (effectiveReaderMode == ReaderMode.DOUBLE_PAGE && settings.readerInvertDoublePage)
                    val sliderLayoutDir = if (isRtlSlider) {
                        androidx.compose.ui.unit.LayoutDirection.Rtl
                    } else {
                        androidx.compose.ui.unit.LayoutDirection.Ltr
                    }
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides sliderLayoutDir,
                    ) {
                        Slider(
                            value = currentPage.toFloat().coerceIn(0f, pages.lastIndex.coerceAtLeast(1).toFloat()),
                            onValueChange = { currentPage = it.toInt() },
                            valueRange = 0f..(pages.lastIndex.coerceAtLeast(1)).toFloat(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    IconButton(
                        onClick = { nextChapter?.let { currentChapter = it } },
                        enabled = nextChapter != null,
                    ) {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = stringRes("action_next_chapter", "Next"),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { actionTargetPage = pages.getOrNull(currentPage.coerceIn(0, pages.lastIndex)) },
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = stringRes("pref_reader_actions", "Page actions"),
                            tint = Color.White,
                        )
                    }
                    Text(
                        "A/D · Ctrl+Scroll · +/- · F · M · Esc",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }
            }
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
                                                appState.db.setChapterBookmark(ch.id, nextBm)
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
        val dialogScroll = rememberScrollState()
        val hasPerMangaOverrides = settings.perMangaReaderMode.containsKey(entry.id) ||
            settings.perMangaScaleType.containsKey(entry.id) ||
            settings.perMangaColorPreset.containsKey(entry.id)
        AlertDialog(
            onDismissRequest = { showDisplayDialog = false },
            title = { Text(stringRes("pref_reader_summary", "Display & Filters")) },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(dialogScroll).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Per-manga overrides header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringRes("pref_category_for_this_series", "For this series"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (hasPerMangaOverrides) {
                                TextButton(
                                    onClick = {
                                        appState.settingsStore.update {
                                            it.copy(
                                                perMangaReaderMode = it.perMangaReaderMode - entry.id,
                                                perMangaScaleType = it.perMangaScaleType - entry.id,
                                                perMangaColorPreset = it.perMangaColorPreset - entry.id,
                                            )
                                        }
                                    },
                                ) { Text(stringRes("action_reset", "Reset")) }
                            }
                        }

                        Text(stringRes("viewer", "Reading mode"), fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = effectiveReaderMode == mode,
                                    onClick = {
                                        appState.settingsStore.update {
                                            it.copy(perMangaReaderMode = it.perMangaReaderMode + (entry.id to mode))
                                        }
                                    },
                                    label = { Text(mode.localizedLabel(), fontSize = 11.sp) },
                                )
                            }
                        }

                        Text(stringRes("pref_image_scale_type", "Scale type"), fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderScaleType.entries.forEach { st ->
                                FilterChip(
                                    selected = effectiveScaleType == st,
                                    onClick = {
                                        appState.settingsStore.update {
                                            it.copy(perMangaScaleType = it.perMangaScaleType + (entry.id to st))
                                        }
                                    },
                                    label = { Text(st.localizedLabel(), fontSize = 11.sp) },
                                )
                            }
                        }

                        Text(stringRes("desktop_per_manga_preset", "Color preset"), fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderColorPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = effectiveColorPreset == preset,
                                    onClick = {
                                        appState.settingsStore.update {
                                            val updated = if (preset == ReaderColorPreset.DEFAULT) {
                                                it.perMangaColorPreset - entry.id
                                            } else {
                                                it.perMangaColorPreset + (entry.id to preset.id)
                                            }
                                            it.copy(perMangaColorPreset = updated)
                                        }
                                    },
                                    label = { Text(preset.localizedLabel(strings), fontSize = 11.sp) },
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            stringRes("desktop_tap_zone_mode", "Tap / click navigation zone"),
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TapZoneMode.entries.forEach { tz ->
                                FilterChip(
                                    selected = tapZoneMode == tz,
                                    onClick = {
                                        appState.settingsStore.update { it.copy(readerTapZoneMode = tz.id) }
                                    },
                                    label = { Text(tz.localizedLabel(strings), fontSize = 11.sp) },
                                )
                            }
                        }

                        Text(
                            "${stringRes("desktop_auto_scroll_speed", "Auto-scroll speed")}: " +
                                String.format(Locale.US, "%.1fx", autoScrollSpeed),
                            fontSize = 12.sp,
                        )
                        Slider(
                            value = autoScrollSpeed,
                            onValueChange = { spd ->
                                appState.settingsStore.update { it.copy(readerAutoScrollSpeed = spd) }
                            },
                            valueRange = 0.5f..10f,
                        )

                        Text(stringRes("pref_reader_theme", "Background color"), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderBackground.entries.forEach { bg ->
                                FilterChip(
                                    selected = settings.readerBackground == bg,
                                    onClick = { appState.settingsStore.update { it.copy(readerBackground = bg) } },
                                    label = { Text(bg.localizedLabel(), fontSize = 11.sp) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_crop_borders", "Crop borders"))
                            Switch(
                                checked = settings.readerCropBorders,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerCropBorders = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("split_tall_images", "Split tall images"))
                            Switch(
                                checked = settings.readerSplitTallImages,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerSplitTallImages = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_dual_page_split", "Split wide pages"))
                            Switch(
                                checked = settings.readerDualPageSplit,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerDualPageSplit = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_page_transitions", "Animate page transitions"))
                            Switch(
                                checked = settings.readerAnimateTransitions,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerAnimateTransitions = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_read_with_tapping_inverted", "Invert tap zones"))
                            Switch(
                                checked = settings.readerInvertTapZones,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerInvertTapZones = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_landscape_zoom", "Zoom wide images"))
                            Switch(
                                checked = settings.readerLandscapeZoom,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerLandscapeZoom = v) }
                                },
                            )
                        }

                        if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringRes("pref_dual_page_invert", "Invert double page (RTL)"))
                                Switch(
                                    checked = settings.readerInvertDoublePage,
                                    onCheckedChange = { v ->
                                        appState.settingsStore.update { it.copy(readerInvertDoublePage = v) }
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringRes("desktop_shift_double_page", "Shift double page (+1)"))
                                Switch(
                                    checked = shiftDoublePage,
                                    onCheckedChange = { shiftDoublePage = it },
                                )
                            }
                        }

                        Text(
                            "${stringRes("pref_webtoon_side_padding", "Side padding")}: " +
                                "${settings.readerWebtoonSidePadding}%",
                            fontSize = 12.sp,
                        )
                        Slider(
                            value = settings.readerWebtoonSidePadding.toFloat(),
                            onValueChange = { v ->
                                appState.settingsStore.update { it.copy(readerWebtoonSidePadding = v.toInt()) }
                            },
                            valueRange = 0f..25f,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_show_page_number", "Show page number"))
                            Switch(
                                checked = settings.readerShowPageNumber,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerShowPageNumber = v) }
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_always_show_chapter_transition", "Always show chapter transition"))
                            Switch(
                                checked = settings.readerShowTransitions,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerShowTransitions = v) }
                                },
                            )
                        }

                        HorizontalDivider()
                        Text(stringRes("custom_filter", "Custom filter"), fontWeight = FontWeight.SemiBold)
                        Text(
                            "${stringRes("pref_custom_brightness", "Custom brightness")}: " +
                                "${settings.readerCustomBrightness}%",
                            fontSize = 12.sp,
                        )
                        Slider(
                            value = settings.readerCustomBrightness.toFloat(),
                            onValueChange = { v ->
                                appState.settingsStore.update { it.copy(readerCustomBrightness = v.toInt()) }
                            },
                            valueRange = -75f..100f,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_grayscale", "Grayscale"))
                            Switch(
                                checked = settings.readerGrayscale,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerGrayscale = v) }
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_inverted_colors", "Inverted"))
                            Switch(
                                checked = settings.readerInvertedColors,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerInvertedColors = v) }
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringRes("pref_custom_color_filter", "Custom color filter"))
                            Switch(
                                checked = settings.readerColorFilterEnabled,
                                onCheckedChange = { v ->
                                    appState.settingsStore.update { it.copy(readerColorFilterEnabled = v) }
                                },
                            )
                        }

                        if (settings.readerColorFilterEnabled) {
                            TintSlider("R", settings.readerColorFilterR) { v ->
                                appState.settingsStore.update { it.copy(readerColorFilterR = v) }
                            }
                            TintSlider("G", settings.readerColorFilterG) { v ->
                                appState.settingsStore.update { it.copy(readerColorFilterG = v) }
                            }
                            TintSlider("B", settings.readerColorFilterB) { v ->
                                appState.settingsStore.update { it.copy(readerColorFilterB = v) }
                            }
                            TintSlider("A", settings.readerColorFilterA) { v ->
                                appState.settingsStore.update { it.copy(readerColorFilterA = v) }
                            }
                            Text(stringRes("pref_color_filter_mode", "Blend mode"), fontSize = 12.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReaderBlendMode.entries.forEach { bm ->
                                    FilterChip(
                                        selected = settings.readerColorFilterBlend == bm,
                                        onClick = {
                                            appState.settingsStore.update { it.copy(readerColorFilterBlend = bm) }
                                        },
                                        label = { Text(bm.localizedLabel(), fontSize = 10.sp) },
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(dialogScroll)
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisplayDialog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    // Page Actions Dialog (Save, Copy Image Bitmap, Copy URL/Path, Set as Cover)
    actionTargetPage?.let { targetPage ->
        AlertDialog(
            onDismissRequest = { actionTargetPage = null },
            title = {
                Text(strings.getOrDefault("chapter_progress", "Page: %1\$d", targetPage.index + 1))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            actionTargetPage = null
                            savePageImage(targetPage, setAsCover = false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringRes("desktop_save_image", "Save image"))
                    }
                    OutlinedButton(
                        onClick = {
                            actionTargetPage = null
                            copyPageBitmapToClipboard(targetPage)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringRes("desktop_copy_image", "Copy image"))
                    }
                    OutlinedButton(
                        onClick = {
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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringRes("action_copy_link", "Copy link"))
                    }
                    OutlinedButton(
                        onClick = {
                            actionTargetPage = null
                            savePageImage(targetPage, setAsCover = true)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringRes("desktop_set_as_cover", "Set as cover"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetPage = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }
}

@Composable
private fun TintSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Text("$label: $value", fontSize = 11.sp)
        Slider(
            value = value.toFloat().coerceIn(0f, 255f),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..255f,
        )
    }
}

@Composable
private fun ChapterTransitionCard(
    currentChapter: ChapterItem,
    prevChapter: ChapterItem?,
    nextChapter: ChapterItem?,
    onSelectChapter: (ChapterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextGap = if (nextChapter != null) {
        calculateChapterGap(nextChapter.chapterNumber, currentChapter.chapterNumber)
    } else {
        0
    }
    val prevGap = if (prevChapter != null) {
        calculateChapterGap(currentChapter.chapterNumber, prevChapter.chapterNumber)
    } else {
        0
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E26)),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${stringRes("transition_finished", "Finished:")} ${currentChapter.name}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            if (prevGap > 0 && prevChapter != null) {
                MissingChapterGapBadge(
                    text = "${pluralRes("missing_chapters", prevGap, prevGap)} (${prevChapter.name})",
                )
            }
            if (nextGap > 0 && nextChapter != null) {
                MissingChapterGapBadge(
                    text = "${pluralRes("missing_chapters", nextGap, nextGap)} → ${nextChapter.name}",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (prevChapter != null) {
                    OutlinedButton(onClick = { onSelectChapter(prevChapter) }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringRes("transition_previous", "Previous").trimEnd(':'))
                    }
                }
                if (nextChapter != null) {
                    Button(onClick = { onSelectChapter(nextChapter) }) {
                        Text(
                            "${stringRes("transition_next", "Next:")} ${nextChapter.name}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Text(
                        stringRes("transition_no_next", "There's no next chapter"),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingChapterGapBadge(text: String) {
    Surface(
        color = Color(0xFFFFA726).copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFFA726),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                color = Color(0xFFFFCC80),
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * 1:1 port of Android's MissingChapters.kt `calculateChapterGap`.
 */
private fun calculateChapterGap(higherChapterNumber: Double, lowerChapterNumber: Double): Int {
    if (higherChapterNumber < 0.0 || lowerChapterNumber < 0.0) return 0
    return (floor(higherChapterNumber).toInt() - floor(lowerChapterNumber).toInt() - 1).coerceAtLeast(0)
}

/**
 * 1:1 port of Android's ViewerNavigation tap zones (LNavigation, EdgeNavigation,
 * KindlishNavigation, RightAndLeftNavigation, DisabledNavigation).
 */
private fun resolveTapAction(mode: TapZoneMode, nx: Float, ny: Float): TapAction = when (mode) {
    TapZoneMode.DISABLED -> TapAction.MENU

    TapZoneMode.L_SHAPED -> when {
        ny < 0.33f -> TapAction.PREV
        ny >= 0.66f -> TapAction.NEXT
        nx < 0.33f -> TapAction.PREV
        nx >= 0.66f -> TapAction.NEXT
        else -> TapAction.MENU
    }

    TapZoneMode.EDGE -> when {
        nx < 0.33f || nx >= 0.66f -> TapAction.NEXT
        ny >= 0.66f -> TapAction.PREV
        else -> TapAction.MENU
    }

    TapZoneMode.KINDLISH -> when {
        ny < 0.33f -> TapAction.MENU
        nx < 0.33f -> TapAction.PREV
        else -> TapAction.NEXT
    }

    TapZoneMode.RIGHT_AND_LEFT -> when {
        nx < 0.33f -> TapAction.LEFT
        nx >= 0.66f -> TapAction.RIGHT
        else -> TapAction.MENU
    }
}

@Composable
private fun ReaderPageImage(
    page: ReaderPageData,
    contentScale: ContentScale,
    cropBorders: Boolean,
    colorFilter: ColorFilter?,
    networkHelper: NetworkHelper?,
    fillMaxWidth: Boolean = true,
    splitTallImages: Boolean = false,
    dualPageSplitSide: Int? = null,
    onWideDetected: ((Boolean) -> Unit)? = null,
) {
    val imgModifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier
    val needsCustomDecode = cropBorders || splitTallImages || dualPageSplitSide != null || onWideDetected != null

    when (page) {
        is ReaderPageData.Remote -> {
            if (needsCustomDecode) {
                var decoded by remember(page.imageUrl, cropBorders, splitTallImages, dualPageSplitSide) {
                    mutableStateOf<DecodedReaderPage?>(null)
                }
                LaunchedEffect(page.imageUrl, cropBorders, splitTallImages, dualPageSplitSide) {
                    val result = withContext(Dispatchers.IO) {
                        val bytes = readPageBytes(page, networkHelper) ?: return@withContext null
                        decodeReaderPage(bytes, cropBorders, splitTallImages, dualPageSplitSide)
                    }
                    decoded = result
                    if (result != null) onWideDetected?.invoke(result.isWide)
                }
                val bitmaps = decoded?.bitmaps
                if (!bitmaps.isNullOrEmpty()) {
                    ReaderBitmapStack(bitmaps, page.index, contentScale, colorFilter, imgModifier)
                } else {
                    Spacer(Modifier.height(220.dp))
                }
            } else {
                val ctx = LocalPlatformContext.current
                val request = remember(page.imageUrl, page.headers) {
                    val headersBuilder = NetworkHeaders.Builder()
                    page.headers.forEach { (k, v) -> headersBuilder[k] = v }
                    ImageRequest.Builder(ctx)
                        .data(page.imageUrl)
                        .httpHeaders(headersBuilder.build())
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Page ${page.index + 1}",
                    contentScale = contentScale,
                    colorFilter = colorFilter,
                    modifier = imgModifier,
                )
            }
        }

        is ReaderPageData.LocalFile -> {
            var decoded by remember(page.file.absolutePath, cropBorders, splitTallImages, dualPageSplitSide) {
                mutableStateOf<DecodedReaderPage?>(null)
            }
            LaunchedEffect(page.file.absolutePath, cropBorders, splitTallImages, dualPageSplitSide) {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        decodeReaderPage(page.file.readBytes(), cropBorders, splitTallImages, dualPageSplitSide)
                    }.getOrNull()
                }
                decoded = result
                if (result != null) onWideDetected?.invoke(result.isWide)
            }
            val bitmaps = decoded?.bitmaps
            if (!bitmaps.isNullOrEmpty()) {
                ReaderBitmapStack(bitmaps, page.index, contentScale, colorFilter, imgModifier)
            } else {
                Spacer(Modifier.height(220.dp))
            }
        }

        is ReaderPageData.LocalZip -> {
            var decoded by remember(
                page.zipFile.absolutePath,
                page.entryName,
                cropBorders,
                splitTallImages,
                dualPageSplitSide,
            ) {
                mutableStateOf<DecodedReaderPage?>(null)
            }
            LaunchedEffect(
                page.zipFile.absolutePath,
                page.entryName,
                cropBorders,
                splitTallImages,
                dualPageSplitSide,
            ) {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        ZipFile(page.zipFile).use { zip ->
                            val entry = zip.getEntry(page.entryName) ?: return@use null
                            zip.getInputStream(entry).use { input ->
                                decodeReaderPage(input.readBytes(), cropBorders, splitTallImages, dualPageSplitSide)
                            }
                        }
                    }.getOrNull()
                }
                decoded = result
                if (result != null) onWideDetected?.invoke(result.isWide)
            }
            val bitmaps = decoded?.bitmaps
            if (!bitmaps.isNullOrEmpty()) {
                ReaderBitmapStack(bitmaps, page.index, contentScale, colorFilter, imgModifier)
            } else {
                Spacer(Modifier.height(220.dp))
            }
        }
    }
}

@Composable
private fun ReaderBitmapStack(
    bitmaps: List<ImageBitmap>,
    pageIndex: Int,
    contentScale: ContentScale,
    colorFilter: ColorFilter?,
    modifier: Modifier,
) {
    if (bitmaps.size == 1) {
        Image(
            bitmap = bitmaps.first(),
            contentDescription = "Page ${pageIndex + 1}",
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = modifier,
        )
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
            bitmaps.forEachIndexed { idx, chunk ->
                Image(
                    bitmap = chunk,
                    contentDescription = "Page ${pageIndex + 1} ($idx)",
                    contentScale = contentScale,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class DecodedReaderPage(
    val bitmaps: List<ImageBitmap>,
    val isWide: Boolean,
)

private const val TALL_IMAGE_SPLIT_THRESHOLD = 3072
private const val TALL_IMAGE_CHUNK_HEIGHT = 2048

private fun decodeReaderPage(
    bytes: ByteArray,
    cropBorders: Boolean,
    splitTallImages: Boolean,
    dualPageSplitSide: Int?,
): DecodedReaderPage? = runCatching {
    val skiaImg = SkiaImage.makeFromEncoded(bytes)
    var bitmap = Bitmap.makeFromImage(skiaImg)
    val origW = bitmap.width
    val origH = bitmap.height
    val isWide = origW > (origH * 1.15f).roundToInt()

    if (cropBorders && origW >= 32 && origH >= 32) {
        bitmap = cropUniformBorders(bitmap)
    }

    if (dualPageSplitSide != null && bitmap.width > (bitmap.height * 1.15f).roundToInt()) {
        val halfW = bitmap.width / 2
        val x = if (dualPageSplitSide == 1) halfW else 0
        val w = if (dualPageSplitSide == 1) bitmap.width - halfW else halfW
        val subset = Bitmap()
        if (w > 0 && bitmap.extractSubset(subset, IRect.makeXYWH(x, 0, w, bitmap.height))) {
            bitmap = subset
        }
    }

    if (splitTallImages && bitmap.height > TALL_IMAGE_SPLIT_THRESHOLD) {
        val chunks = mutableListOf<ImageBitmap>()
        var y = 0
        while (y < bitmap.height) {
            val chunkH = minOf(TALL_IMAGE_CHUNK_HEIGHT, bitmap.height - y)
            val subset = Bitmap()
            if (bitmap.extractSubset(subset, IRect.makeXYWH(0, y, bitmap.width, chunkH))) {
                chunks.add(SkiaImage.makeFromBitmap(subset).toComposeImageBitmap())
            }
            y += chunkH
        }
        if (chunks.isNotEmpty()) {
            return@runCatching DecodedReaderPage(chunks, isWide)
        }
    }

    DecodedReaderPage(listOf(SkiaImage.makeFromBitmap(bitmap).toComposeImageBitmap()), isWide)
}.getOrNull()

private fun cropUniformBorders(bitmap: Bitmap): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    val bg = bitmap.getColor(0, 0)
    val bgR = (bg shr 16) and 0xFF
    val bgG = (bg shr 8) and 0xFF
    val bgB = bg and 0xFF

    fun isBgPixel(argb: Int): Boolean {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return abs(r - bgR) + abs(g - bgG) + abs(b - bgB) <= 36
    }

    val stepX = (w / 48).coerceAtLeast(1)
    val stepY = (h / 48).coerceAtLeast(1)

    fun isRowUniform(y: Int): Boolean {
        var total = 0
        var bgCount = 0
        var x = 0
        while (x < w) {
            total++
            if (isBgPixel(bitmap.getColor(x, y))) bgCount++
            x += stepX
        }
        return total > 0 && bgCount.toFloat() / total >= 0.96f
    }

    fun isColUniform(x: Int): Boolean {
        var total = 0
        var bgCount = 0
        var y = 0
        while (y < h) {
            total++
            if (isBgPixel(bitmap.getColor(x, y))) bgCount++
            y += stepY
        }
        return total > 0 && bgCount.toFloat() / total >= 0.96f
    }

    val maxTrimY = (h * 0.2f).roundToInt()
    val maxTrimX = (w * 0.2f).roundToInt()

    var top = 0
    while (top < maxTrimY && isRowUniform(top)) top++
    var bottom = h - 1
    while (bottom > h - 1 - maxTrimY && isRowUniform(bottom)) bottom--
    var left = 0
    while (left < maxTrimX && isColUniform(left)) left++
    var right = w - 1
    while (right > w - 1 - maxTrimX && isColUniform(right)) right--

    val newW = right - left + 1
    val newH = bottom - top + 1
    if (newW < (w * 0.6f).roundToInt() || newH < (h * 0.6f).roundToInt() || (newW == w && newH == h)) {
        return bitmap
    }

    val subset = Bitmap()
    return if (bitmap.extractSubset(subset, IRect.makeXYWH(left, top, newW, newH))) {
        subset
    } else {
        bitmap
    }
}

private fun readPageBytes(page: ReaderPageData, networkHelper: NetworkHelper?): ByteArray? = runCatching {
    when (page) {
        is ReaderPageData.LocalFile -> page.file.readBytes()

        is ReaderPageData.LocalZip -> ZipFile(page.zipFile).use { zip ->
            val entry = zip.getEntry(page.entryName) ?: return null
            zip.getInputStream(entry).use { it.readBytes() }
        }

        is ReaderPageData.Remote -> {
            val client = networkHelper?.client ?: return null
            val req = Request.Builder().url(page.imageUrl).apply {
                page.headers.forEach { (k, v) -> header(k, v) }
            }.build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body.bytes() else null
            }
        }
    }
}.getOrNull()

private fun guessPageExtension(page: ReaderPageData): String {
    val raw = when (page) {
        is ReaderPageData.Remote -> page.imageUrl.substringBefore('?').substringAfterLast('.', "")
        is ReaderPageData.LocalFile -> page.file.extension
        is ReaderPageData.LocalZip -> page.entryName.substringAfterLast('.', "")
    }.lowercase()
    return if (raw in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")) raw else "png"
}

private fun computeDoublePagePair(currentPage: Int, totalPages: Int, shift: Boolean): Pair<Int, Int?> {
    if (totalPages <= 0) return 0 to null
    val safe = currentPage.coerceIn(0, totalPages - 1)
    if (shift && safe == 0) return 0 to null
    val start = if (shift) {
        if (safe % 2 == 1) safe else (safe - 1).coerceAtLeast(1)
    } else {
        if (safe % 2 == 0) safe else (safe - 1).coerceAtLeast(0)
    }
    val second = if (start + 1 < totalPages) start + 1 else null
    return start to second
}

private fun buildReaderColorFilter(grayscale: Boolean, inverted: Boolean): ColorFilter? {
    if (!grayscale && !inverted) return null
    val matrix = ColorMatrix()
    if (grayscale) {
        val gray = ColorMatrix().apply { setToSaturation(0f) }
        matrix.timesAssign(gray)
    }
    if (inverted) {
        val inv = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        matrix.timesAssign(inv)
    }
    return ColorFilter.colorMatrix(matrix)
}

private fun ReaderBlendMode.toComposeBlendMode(): BlendMode = when (this) {
    ReaderBlendMode.DEFAULT -> BlendMode.SrcOver
    ReaderBlendMode.MULTIPLY -> BlendMode.Multiply
    ReaderBlendMode.SCREEN -> BlendMode.Screen
    ReaderBlendMode.OVERLAY -> BlendMode.Overlay
    ReaderBlendMode.LIGHTEN -> BlendMode.Lighten
    ReaderBlendMode.DARKEN -> BlendMode.Darken
}
