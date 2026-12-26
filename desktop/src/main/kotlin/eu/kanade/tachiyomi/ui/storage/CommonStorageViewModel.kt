package eu.kanade.tachiyomi.ui.storage

import eu.kanade.presentation.more.storage.StorageScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tachiyomi.domain.category.model.Category

abstract class CommonStorageViewModel {
    protected val _state = MutableStateFlow<StorageScreenState>(StorageScreenState.Loading)
    val state: StateFlow<StorageScreenState> = _state.asStateFlow()

    abstract fun setSelectedCategory(category: Category)
    abstract fun delete(id: Long)
}
