package eu.kanade.tachiyomi.ui.libraryupdateerror

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class LibraryUpdateErrorsViewModel(
    private val errorLog: LibraryUpdateErrorLog,
) : ViewModel() {

    val groups: StateFlow<List<LibraryUpdateErrorGroup>> = errorLog.errors
        .map(::groupUpdateErrors)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), groupUpdateErrors(errorLog.errors.value))

    fun clear() = errorLog.clear()
}
