package eu.kanade.tachiyomi.ui.category.anime

import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AnimeCategoryScreenState {
    data object Loading : AnimeCategoryScreenState
    data class Success(val categories: List<CategoryItem>) : AnimeCategoryScreenState
}

class AnimeCategoryScreenModel(
    private val db: DesktopDatabase,
) {
    private val _state = MutableStateFlow<AnimeCategoryScreenState>(AnimeCategoryScreenState.Loading)
    val state: StateFlow<AnimeCategoryScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = AnimeCategoryScreenState.Success(
            categories = db.getCategories(MediaType.ANIME),
        )
    }

    fun createCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val nextOrder = (db.getCategories(MediaType.ANIME).maxOfOrNull { it.order } ?: -1L) + 1L
        db.upsertCategory(
            mediaType = MediaType.ANIME,
            name = trimmed,
            order = nextOrder,
        )
        refresh()
    }

    fun renameCategory(category: CategoryItem, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        db.upsertCategory(
            mediaType = MediaType.ANIME,
            name = trimmed,
            order = category.order,
            flags = category.flags,
        )
        refresh()
    }

    fun deleteCategory(categoryId: Long) {
        db.deleteCategory(categoryId)
        refresh()
    }
}
