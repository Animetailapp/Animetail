package eu.kanade.presentation.library.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.library.anime.EffectiveCategoryDisplay
import eu.kanade.presentation.library.anime.LibraryFilterState
import eu.kanade.presentation.library.anime.LibrarySettingsDialog

@Composable
fun MangaLibrarySettingsDialog(
    selectedCategoryId: Long?,
    selectedCategoryName: String?,
    effectiveDisplay: EffectiveCategoryDisplay,
    filters: LibraryFilterState,
    availableTrackers: List<Pair<Long, String>>,
    onFiltersChange: (LibraryFilterState) -> Unit,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    LibrarySettingsDialog(
        mediaType = MediaType.MANGA,
        selectedCategoryId = selectedCategoryId,
        selectedCategoryName = selectedCategoryName,
        effectiveDisplay = effectiveDisplay,
        filters = filters,
        availableTrackers = availableTrackers,
        onFiltersChange = onFiltersChange,
        settings = settings,
        onUpdateSettings = onUpdateSettings,
        onDismiss = onDismiss,
    )
}
