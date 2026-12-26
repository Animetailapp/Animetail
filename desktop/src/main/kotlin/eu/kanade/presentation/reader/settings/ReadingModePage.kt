package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.i18n.stringRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingModePage(
    settings: AppSettings,
    hasPerMangaOverrides: Boolean,
    effectiveReaderMode: ReaderMode,
    effectiveScaleType: ReaderScaleType,
    verticalPagerActive: Boolean,
    smartFitActive: Boolean,
    shiftDoublePage: Boolean,
    onResetOverrides: () -> Unit,
    onSelectReaderMode: (ReaderMode) -> Unit,
    onToggleVerticalPager: () -> Unit,
    onSelectScaleType: (ReaderScaleType) -> Unit,
    onToggleSmartFit: () -> Unit,
    onShiftDoublePageChange: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
                TextButton(onClick = onResetOverrides) {
                    Text(stringRes("action_reset", "Reset"))
                }
            }
        }

        Text(stringRes("viewer", "Reading mode"), fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReaderMode.entries.forEach { mode ->
                FilterChip(
                    selected = !verticalPagerActive && effectiveReaderMode == mode,
                    onClick = { onSelectReaderMode(mode) },
                    label = { Text(mode.localizedLabel(), fontSize = 11.sp) },
                )
            }
            FilterChip(
                selected = verticalPagerActive,
                onClick = onToggleVerticalPager,
                label = { Text(stringRes("vertical_viewer", "Vertical"), fontSize = 11.sp) },
            )
        }

        Text(stringRes("pref_image_scale_type", "Scale type"), fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReaderScaleType.entries.forEach { st ->
                FilterChip(
                    selected = !smartFitActive && effectiveScaleType == st,
                    onClick = { onSelectScaleType(st) },
                    label = { Text(st.localizedLabel(), fontSize = 11.sp) },
                )
            }
            FilterChip(
                selected = smartFitActive,
                onClick = onToggleSmartFit,
                label = { Text(stringRes("scale_type_smart_fit", "Smart fit"), fontSize = 11.sp) },
            )
        }

        HorizontalDivider()

        ReaderSwitchRow(
            label = stringRes("pref_crop_borders", "Crop borders"),
            checked = settings.readerCropBorders,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerCropBorders = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("split_tall_images", "Split tall images"),
            checked = settings.readerSplitTallImages,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerSplitTallImages = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("pref_dual_page_split", "Split wide pages"),
            checked = settings.readerDualPageSplit,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerDualPageSplit = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("pref_landscape_zoom", "Zoom wide images"),
            checked = settings.readerLandscapeZoom,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerLandscapeZoom = v) } },
        )

        if (effectiveReaderMode == ReaderMode.DOUBLE_PAGE) {
            ReaderSwitchRow(
                label = stringRes("pref_dual_page_invert", "Invert double page (RTL)"),
                checked = settings.readerInvertDoublePage,
                onCheckedChange = { v -> onUpdateSettings { it.copy(readerInvertDoublePage = v) } },
            )
            ReaderSwitchRow(
                label = stringRes("desktop_shift_double_page", "Shift double page (+1)"),
                checked = shiftDoublePage,
                onCheckedChange = onShiftDoublePageChange,
            )
        }

        Text(
            "${stringRes("pref_webtoon_side_padding", "Side padding")}: ${settings.readerWebtoonSidePadding}%",
            fontSize = 12.sp,
        )
        Slider(
            value = settings.readerWebtoonSidePadding.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(readerWebtoonSidePadding = v.toInt()) } },
            valueRange = 0f..25f,
        )
    }
}

@Composable
internal fun ReaderSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
