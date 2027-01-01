package eu.kanade.tachiyomi.ui.storage

import eu.kanade.presentation.more.storage.StorageScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tachiyomi.domain.category.model.Category

abstract class CommonStorageViewModel {
    private val _state = MutableStateFlow<StorageScreenState>(StorageScreenState.Loading)
    val state: StateFlow<StorageScreenState> = _state.asStateFlow()

    protected var screenState: StorageScreenState
        get() = _state.value
        set(value) {
            _state.value = value
        }

    abstract fun setSelectedCategory(category: Category)
    abstract fun delete(id: Long)
}
