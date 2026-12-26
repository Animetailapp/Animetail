package tachiyomi.data.category.manga

import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.category.manga.repository.MangaCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.NewCategory

class MangaCategoryRepositoryImpl(
    private val db: DesktopDatabase,
) : MangaCategoryRepository {

    override suspend fun getMangaCategory(id: Long): Category? =
        getAllMangaCategories().firstOrNull { it.id == id }

    override suspend fun getAllMangaCategories(): List<Category> {
        val secrets = db.getSecretCategoryIds(MediaType.MANGA)
        return db.getCategories(MediaType.MANGA).map { it.toDomain(it.id in secrets) }
    }

    override suspend fun getAllVisibleMangaCategories(): List<Category> =
        getAllMangaCategories().filterNot { it.hidden || it.secret }

    override fun getAllMangaCategoriesAsFlow(): Flow<List<Category>> =
        db.changes.map { getAllMangaCategories() }

    override fun getAllVisibleMangaCategoriesAsFlow(): Flow<List<Category>> =
        db.changes.map { getAllVisibleMangaCategories() }

    override suspend fun getCategoriesByMangaId(mangaId: Long): List<Category> {
        val ids = db.getEntryById(mangaId)?.categoryIds?.toSet().orEmpty()
        return getAllMangaCategories().filter { it.id in ids }
    }

    override suspend fun getCategoriesByMangaIds(mangaIds: List<Long>): Map<Long, List<Category>> {
        val all = getAllMangaCategories().associateBy { it.id }
        return mangaIds.associateWith { id ->
            db.getEntryById(id)?.categoryIds?.mapNotNull { all[it] }.orEmpty()
        }
    }

    override suspend fun getVisibleCategoriesByMangaId(mangaId: Long): List<Category> =
        getCategoriesByMangaId(mangaId).filterNot { it.hidden || it.secret }

    override fun getCategoriesByMangaIdAsFlow(mangaId: Long): Flow<List<Category>> =
        db.changes.map { getCategoriesByMangaId(mangaId) }

    override fun getVisibleCategoriesByMangaIdAsFlow(mangaId: Long): Flow<List<Category>> =
        db.changes.map { getVisibleCategoriesByMangaId(mangaId) }

    override suspend fun insertMangaCategory(category: NewCategory) {
        val nextOrder = db.getCategories(MediaType.MANGA).size.toLong()
        db.upsertCategory(mediaType = MediaType.MANGA, name = category.name, order = nextOrder, flags = category.flags)
    }

    override suspend fun insertAllMangaCategories(categories: List<NewCategory>) {
        categories.forEach { insertMangaCategory(it) }
    }

    override suspend fun updateMangaCategoryName(categoryId: Long, name: String) {
        db.renameCategory(categoryId, name)
    }

    override suspend fun updateMangaCategoryFlags(categoryId: Long, flags: Long) {
        val current = db.getCategories(MediaType.MANGA).firstOrNull { it.id == categoryId } ?: return
        db.upsertCategory(mediaType = MediaType.MANGA, name = current.name, order = current.order, flags = flags)
    }

    override suspend fun updateMangaCategoryHidden(categoryId: Long, hidden: Boolean) {
        db.setCategoryHidden(categoryId, hidden)
    }

    override suspend fun updateMangaCategorySecret(categoryId: Long, secret: Boolean) {
        db.setCategorySecret(categoryId, secret)
    }

    override suspend fun updateAllMangaCategoryFlags(flags: Long) {
        db.getCategories(MediaType.MANGA).forEach {
            db.upsertCategory(mediaType = MediaType.MANGA, name = it.name, order = it.order, flags = flags)
        }
    }

    override suspend fun updateMangaCategoryAllOrders(orderedIds: List<Long>) {
        val byId = db.getCategories(MediaType.MANGA).associateBy { it.id }
        orderedIds.forEachIndexed { idx, id ->
            byId[id]?.let {
                db.upsertCategory(mediaType = MediaType.MANGA, name = it.name, order = idx.toLong(), flags = it.flags)
            }
        }
    }

    override suspend fun deleteMangaCategory(categoryId: Long) {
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
