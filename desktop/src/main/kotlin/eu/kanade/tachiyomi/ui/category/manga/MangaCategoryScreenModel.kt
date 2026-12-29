package eu.kanade.tachiyomi.ui.category.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface MangaCategoryScreenState {
    data object Loading : MangaCategoryScreenState
    data class Success(val categories: List<CategoryItem>) : MangaCategoryScreenState
}

class MangaCategoryScreenModel(
    private val sqlDelight: AndroidSqlDelightStore,
) {
    private val _state = MutableStateFlow<MangaCategoryScreenState>(MangaCategoryScreenState.Loading)
    val state: StateFlow<MangaCategoryScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = MangaCategoryScreenState.Success(
            categories = sqlDelight.getCategories(MediaType.MANGA),
        )
    }

    fun createCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val nextOrder = (sqlDelight.getCategories(MediaType.MANGA).maxOfOrNull { it.order } ?: -1L) + 1L
        sqlDelight.upsertCategory(
            mediaType = MediaType.MANGA,
            name = trimmed,
            order = nextOrder,
        )
        refresh()
    }

    fun renameCategory(category: CategoryItem, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        sqlDelight.renameCategoryById(MediaType.MANGA, category.id, trimmed)
        refresh()
    }

    fun deleteCategory(categoryId: Long) {
        sqlDelight.deleteCategoryById(MediaType.MANGA, categoryId)
        refresh()
    }
}
