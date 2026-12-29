package eu.kanade.tachiyomi.ui.storage.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.more.storage.StorageItem
import eu.kanade.presentation.more.storage.StorageScreenState
import eu.kanade.tachiyomi.ui.storage.CommonStorageViewModel
import tachiyomi.domain.category.model.Category

class AnimeStorageViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val itemsProvider: (Category) -> List<StorageItem> = { emptyList() },
    private val onDeleteEntry: (Long) -> Unit = {},
) : CommonStorageViewModel() {
    private var selectedCategory = Category(id = -1L, name = "", order = 0L, flags = 0L, hidden = false)

    init {
        refresh()
    }

    fun refresh() {
        val categories = listOf(selectedCategory.copy(id = -1L, name = "")) +
            sqlDelight.getCategories(MediaType.ANIME).map { cat ->
                Category(id = cat.id, name = cat.name, order = cat.order, flags = cat.flags, hidden = cat.hidden)
            }
        _state.value = StorageScreenState.Success(
            selectedCategory = selectedCategory,
            items = itemsProvider(selectedCategory),
            categories = categories,
        )
    }

    override fun setSelectedCategory(category: Category) {
        selectedCategory = category
        refresh()
    }

    override fun delete(id: Long) {
        onDeleteEntry(id)
        refresh()
    }
}
