package eu.kanade.tachiyomi.ui.reader.setting

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.SettingsStore
import kotlinx.coroutines.flow.StateFlow

class ReaderSettingsViewModel(private val settingsStore: SettingsStore) {

    val settings: StateFlow<AppSettings> = settingsStore.settings

    fun setPerMangaReaderMode(entryId: Long, mode: ReaderMode) {
        settingsStore.update { it.copy(perMangaReaderMode = it.perMangaReaderMode + (entryId to mode)) }
    }

    fun setPerMangaScaleType(entryId: Long, scaleType: ReaderScaleType) {
        settingsStore.update { it.copy(perMangaScaleType = it.perMangaScaleType + (entryId to scaleType)) }
    }

    fun resetPerMangaOverrides(entryId: Long) {
        settingsStore.update {
            it.copy(
                perMangaReaderMode = it.perMangaReaderMode - entryId,
                perMangaScaleType = it.perMangaScaleType - entryId,
                perMangaColorPreset = it.perMangaColorPreset - entryId,
            )
        }
    }

    fun setBackground(background: ReaderBackground) {
        settingsStore.update { it.copy(readerBackground = background) }
    }

    fun setCropBorders(enabled: Boolean) {
        settingsStore.update { it.copy(readerCropBorders = enabled) }
    }

    fun setSplitTallImages(enabled: Boolean) {
        settingsStore.update { it.copy(readerSplitTallImages = enabled) }
    }
}
