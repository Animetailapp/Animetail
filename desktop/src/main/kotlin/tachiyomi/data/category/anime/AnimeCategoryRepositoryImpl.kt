package tachiyomi.data.category.anime

import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.category.anime.repository.AnimeCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.NewCategory

class AnimeCategoryRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeCategoryRepository {

    override suspend fun getAnimeCategory(id: Long): Category? =
        getAllAnimeCategories().firstOrNull { it.id == id }

    override suspend fun getAllAnimeCategories(): List<Category> {
        val secrets = db.getSecretCategoryIds(MediaType.ANIME)
        return db.getCategories(MediaType.ANIME).map { it.toDomain(it.id in secrets) }
    }

    override suspend fun getAllVisibleAnimeCategories(): List<Category> =
        getAllAnimeCategories().filterNot { it.hidden || it.secret }

    override fun getAllAnimeCategoriesAsFlow(): Flow<List<Category>> =
        db.changes.map { getAllAnimeCategories() }

    override fun getAllVisibleAnimeCategoriesAsFlow(): Flow<List<Category>> =
        db.changes.map { getAllVisibleAnimeCategories() }

    override suspend fun getCategoriesByAnimeId(animeId: Long): List<Category> {
        val ids = db.getEntryById(animeId)?.categoryIds?.toSet().orEmpty()
        return getAllAnimeCategories().filter { it.id in ids }
    }

    override suspend fun getCategoriesByAnimeIds(animeIds: List<Long>): Map<Long, List<Category>> {
        val all = getAllAnimeCategories().associateBy { it.id }
        return animeIds.associateWith { id ->
            db.getEntryById(id)?.categoryIds?.mapNotNull { all[it] }.orEmpty()
        }
    }

    override suspend fun getVisibleCategoriesByAnimeId(animeId: Long): List<Category> =
        getCategoriesByAnimeId(animeId).filterNot { it.hidden || it.secret }

    override fun getCategoriesByAnimeIdAsFlow(animeId: Long): Flow<List<Category>> =
        db.changes.map { getCategoriesByAnimeId(animeId) }

    override fun getVisibleCategoriesByAnimeIdAsFlow(animeId: Long): Flow<List<Category>> =
        db.changes.map { getVisibleCategoriesByAnimeId(animeId) }

    override suspend fun insertAnimeCategory(category: NewCategory) {
        val nextOrder = db.getCategories(MediaType.ANIME).size.toLong()
        db.upsertCategory(mediaType = MediaType.ANIME, name = category.name, order = nextOrder, flags = category.flags)
    }

    override suspend fun insertAllAnimeCategories(categories: List<NewCategory>) {
        categories.forEach { insertAnimeCategory(it) }
    }

    override suspend fun updateAnimeCategoryName(categoryId: Long, name: String) {
        db.renameCategory(categoryId, name)
    }

    override suspend fun updateAnimeCategoryFlags(categoryId: Long, flags: Long) {
        val current = db.getCategories(MediaType.ANIME).firstOrNull { it.id == categoryId } ?: return
        db.upsertCategory(mediaType = MediaType.ANIME, name = current.name, order = current.order, flags = flags)
    }

    override suspend fun updateAnimeCategoryHidden(categoryId: Long, hidden: Boolean) {
        db.setCategoryHidden(categoryId, hidden)
    }

    override suspend fun updateAnimeCategorySecret(categoryId: Long, secret: Boolean) {
        db.setCategorySecret(categoryId, secret)
    }

    override suspend fun updateAllAnimeCategoryFlags(flags: Long?) {
        val resolved = flags ?: 0L
        db.getCategories(MediaType.ANIME).forEach {
            db.upsertCategory(mediaType = MediaType.ANIME, name = it.name, order = it.order, flags = resolved)
        }
    }

    override suspend fun updateAnimeCategoryAllOrders(orderedIds: List<Long>) {
        val byId = db.getCategories(MediaType.ANIME).associateBy { it.id }
        orderedIds.forEachIndexed { idx, id ->
            byId[id]?.let {
                db.upsertCategory(mediaType = MediaType.ANIME, name = it.name, order = idx.toLong(), flags = it.flags)
            }
        }
    }

    override suspend fun deleteAnimeCategory(categoryId: Long) {
        db.deleteCategory(categoryId)
    }

    private fun CategoryItem.toDomain(secret: Boolean) = Category(
        id = id,
        name = name,
        order = order,
        flags = flags,
        hidden = hidden,
        secret = secret,
    )
}
