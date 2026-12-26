package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import eu.kanade.tachiyomi.ui.reader.viewer.TapZoneMode

@Composable
fun ReaderSettingsDialog(
    settings: AppSettings,
    strings: DesktopStrings,
    hasPerMangaOverrides: Boolean,
    effectiveReaderMode: ReaderMode,
    effectiveScaleType: ReaderScaleType,
    effectiveColorPreset: ReaderColorPreset,
    tapZoneMode: TapZoneMode,
    autoScrollSpeed: Float,
    verticalPagerActive: Boolean,
    smartFitActive: Boolean,
    useAutoBg: Boolean,
    shiftDoublePage: Boolean,
    onResetOverrides: () -> Unit,
    onSelectReaderMode: (ReaderMode) -> Unit,
    onToggleVerticalPager: () -> Unit,
    onSelectScaleType: (ReaderScaleType) -> Unit,
    onToggleSmartFit: () -> Unit,
    onSelectColorPreset: (ReaderColorPreset) -> Unit,
    onSelectBackground: (ReaderBackground) -> Unit,
    onToggleAutoBg: () -> Unit,
    onShiftDoublePageChange: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val dialogScroll = rememberScrollState()
    val tabs = listOf(
        stringRes("pref_category_reading_mode", "Reading mode"),
        stringRes("pref_category_general", "General"),
        stringRes("custom_filter", "Custom filter"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("pref_reader_summary", "Display & Filters")) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, label ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(dialogScroll)
                            .padding(end = 10.dp),
                    ) {
                        when (selectedTab) {
                            0 -> ReadingModePage(
                                settings = settings,
                                hasPerMangaOverrides = hasPerMangaOverrides,
                                effectiveReaderMode = effectiveReaderMode,
                                effectiveScaleType = effectiveScaleType,
                                verticalPagerActive = verticalPagerActive,
                                smartFitActive = smartFitActive,
                                shiftDoublePage = shiftDoublePage,
                                onResetOverrides = onResetOverrides,
                                onSelectReaderMode = onSelectReaderMode,
                                onToggleVerticalPager = onToggleVerticalPager,
                                onSelectScaleType = onSelectScaleType,
                                onToggleSmartFit = onToggleSmartFit,
                                onShiftDoublePageChange = onShiftDoublePageChange,
                                onUpdateSettings = onUpdateSettings,
                            )

                            1 -> GeneralSettingsPage(
                                settings = settings,
                                strings = strings,
                                tapZoneMode = tapZoneMode,
                                autoScrollSpeed = autoScrollSpeed,
                                useAutoBg = useAutoBg,
                                onSelectBackground = onSelectBackground,
                                onToggleAutoBg = onToggleAutoBg,
                                onUpdateSettings = onUpdateSettings,
                            )

                            else -> ColorFilterPage(
                                settings = settings,
                                strings = strings,
                                effectiveColorPreset = effectiveColorPreset,
                                onSelectPreset = onSelectColorPreset,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }
                    DesktopVerticalScrollbar(dialogScroll)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_close", "Close"))
            }
        },
    )
}
