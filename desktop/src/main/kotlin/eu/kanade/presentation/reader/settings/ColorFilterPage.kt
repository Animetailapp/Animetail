package eu.kanade.presentation.reader.settings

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


enum class ReaderColorPreset(val id: String, val stringKey: String, val fallback: String) {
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


@Composable
fun TintSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Text("$label: $value", fontSize = 11.sp)
        Slider(
            value = value.toFloat().coerceIn(0f, 255f),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..255f,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorFilterPage(
    settings: AppSettings,
    strings: DesktopStrings,
    effectiveColorPreset: ReaderColorPreset,
    onSelectPreset: (ReaderColorPreset) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringRes("desktop_per_manga_preset", "Color preset"), fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReaderColorPreset.entries.forEach { preset ->
                FilterChip(
                    selected = effectiveColorPreset == preset,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.localizedLabel(strings), fontSize = 11.sp) },
                )
            }
        }

        HorizontalDivider()
        Text(stringRes("custom_filter", "Custom filter"), fontWeight = FontWeight.SemiBold)
        Text(
            "${stringRes("pref_custom_brightness", "Custom brightness")}: ${settings.readerCustomBrightness}%",
            fontSize = 12.sp,
        )
        Slider(
            value = settings.readerCustomBrightness.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(readerCustomBrightness = v.toInt()) } },
            valueRange = -75f..100f,
        )

        ReaderSwitchRow(
            label = stringRes("pref_grayscale", "Grayscale"),
            checked = settings.readerGrayscale,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerGrayscale = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("pref_inverted_colors", "Inverted"),
            checked = settings.readerInvertedColors,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerInvertedColors = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("pref_custom_color_filter", "Custom color filter"),
            checked = settings.readerColorFilterEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerColorFilterEnabled = v) } },
        )

        if (settings.readerColorFilterEnabled) {
            TintSlider("R", settings.readerColorFilterR) { v ->
                onUpdateSettings { it.copy(readerColorFilterR = v) }
            }
            TintSlider("G", settings.readerColorFilterG) { v ->
                onUpdateSettings { it.copy(readerColorFilterG = v) }
            }
            TintSlider("B", settings.readerColorFilterB) { v ->
                onUpdateSettings { it.copy(readerColorFilterB = v) }
            }
            TintSlider("A", settings.readerColorFilterA) { v ->
                onUpdateSettings { it.copy(readerColorFilterA = v) }
            }
            Text(stringRes("pref_color_filter_mode", "Blend mode"), fontSize = 12.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReaderBlendMode.entries.forEach { bm ->
                    FilterChip(
                        selected = settings.readerColorFilterBlend == bm,
                        onClick = { onUpdateSettings { it.copy(readerColorFilterBlend = bm) } },
                        label = { Text(bm.localizedLabel(), fontSize = 10.sp) },
                    )
                }
            }
        }
    }
}

