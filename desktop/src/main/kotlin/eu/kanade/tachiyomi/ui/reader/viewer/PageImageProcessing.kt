package eu.kanade.tachiyomi.ui.reader.viewer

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
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderBlendMode
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.TappingInvertMode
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
import eu.kanade.presentation.reader.*
import eu.kanade.presentation.reader.settings.*
import eu.kanade.tachiyomi.ui.reader.*
import eu.kanade.tachiyomi.ui.reader.viewer.*


@Composable
fun ReaderPageImage(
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
fun ReaderBitmapStack(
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


data class DecodedReaderPage(
    val bitmaps: List<ImageBitmap>,
    val isWide: Boolean,
)

const val TALL_IMAGE_SPLIT_THRESHOLD = 3072
const val TALL_IMAGE_CHUNK_HEIGHT = 2048


fun decodeReaderPage(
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


fun cropUniformBorders(bitmap: Bitmap): Bitmap {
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


fun readPageBytes(page: ReaderPageData, networkHelper: NetworkHelper?): ByteArray? = runCatching {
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


fun guessPageExtension(page: ReaderPageData): String {
    val raw = when (page) {
        is ReaderPageData.Remote -> page.imageUrl.substringBefore('?').substringAfterLast('.', "")
        is ReaderPageData.LocalFile -> page.file.extension
        is ReaderPageData.LocalZip -> page.entryName.substringAfterLast('.', "")
    }.lowercase()
    return if (raw in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")) raw else "png"
}


fun computeDoublePagePair(currentPage: Int, totalPages: Int, shift: Boolean): Pair<Int, Int?> {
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


fun buildReaderColorFilter(grayscale: Boolean, inverted: Boolean): ColorFilter? {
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


fun ReaderBlendMode.toComposeBlendMode(): BlendMode = when (this) {
    ReaderBlendMode.DEFAULT -> BlendMode.SrcOver
    ReaderBlendMode.MULTIPLY -> BlendMode.Multiply
    ReaderBlendMode.SCREEN -> BlendMode.Screen
    ReaderBlendMode.OVERLAY -> BlendMode.Overlay
    ReaderBlendMode.LIGHTEN -> BlendMode.Lighten
    ReaderBlendMode.DARKEN -> BlendMode.Darken
}


internal fun resolveSmartFitContentScale(
    imageWidth: Int,
    imageHeight: Int,
    viewportWidth: Int,
    viewportHeight: Int,
): ContentScale {
    if (imageWidth <= 0 || imageHeight <= 0 || viewportWidth <= 0 || viewportHeight <= 0) {
        return ContentScale.Fit
    }
    val imgRatio = imageWidth.toFloat() / imageHeight.toFloat()
    val viewRatio = viewportWidth.toFloat() / viewportHeight.toFloat()
    return when {
        imgRatio > viewRatio * 1.15f -> ContentScale.FillHeight
        imgRatio < viewRatio * 0.72f -> ContentScale.FillWidth
        else -> ContentScale.Fit
    }
}


internal fun computeEdgeLuminanceColor(image: java.awt.image.BufferedImage): Color {
    val w = image.width
    val h = image.height
    if (w <= 0 || h <= 0) return Color.Black
    val stepX = (w / 24).coerceAtLeast(1)
    val stepY = (h / 24).coerceAtLeast(1)
    var sum = 0.0
    var count = 0
    fun sample(x: Int, y: Int) {
        val rgb = image.getRGB(x, y)
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
        count++
    }
    var x = 0
    while (x < w) {
        sample(x, 0)
        sample(x, h - 1)
        x += stepX
    }
    var y = 0
    while (y < h) {
        sample(0, y)
        sample(w - 1, y)
        y += stepY
    }
    val avg = if (count > 0) sum / count else 0.0
    return if (avg >= 140.0) Color(0xFFF5F5F5) else Color.Black
}


internal fun loadReaderScrollOffset(file: File, chapterId: Long): Pair<Int, Int>? = runCatching {
    if (!file.exists() || !file.isFile) return@runCatching null
    val obj = org.json.JSONObject(file.readText(Charsets.UTF_8))
    val raw = obj.optJSONObject(chapterId.toString()) ?: return@runCatching null
    raw.optInt("item", 0) to raw.optInt("offset", 0)
}.getOrNull()


internal fun saveReaderScrollOffset(file: File, chapterId: Long, itemIndex: Int, pixelOffset: Int) {
    runCatching {
        file.parentFile?.mkdirs()
        val obj = if (file.exists() && file.isFile) {
            runCatching { org.json.JSONObject(file.readText(Charsets.UTF_8)) }.getOrDefault(org.json.JSONObject())
        } else {
            org.json.JSONObject()
        }
        obj.put(
            chapterId.toString(),
            org.json.JSONObject().put("item", itemIndex).put("offset", pixelOffset),
        )
        file.writeText(obj.toString(), Charsets.UTF_8)
    }
}
