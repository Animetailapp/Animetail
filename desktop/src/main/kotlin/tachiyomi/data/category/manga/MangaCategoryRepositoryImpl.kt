package tachiyomi.data.category.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.category.manga.repository.MangaCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.NewCategory

class MangaCategoryRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : MangaCategoryRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveMangaId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.MANGA) ?: id

    override suspend fun getMangaCategory(id: Long): Category? =
        getAllMangaCategories().firstOrNull { it.id == id }

    override suspend fun getAllMangaCategories(): List<Category> =
        sqlDelight.getCategoriesWithSecret(MediaType.MANGA).map { (cat, secret) -> cat.toDomain(secret) }

    override suspend fun getAllVisibleMangaCategories(): List<Category> =
        getAllMangaCategories().filterNot { it.hidden || it.secret }

    override fun getAllMangaCategoriesAsFlow(): Flow<List<Category>> =
        sqlDelight.changes.map { getAllMangaCategories() }

    override fun getAllVisibleMangaCategoriesAsFlow(): Flow<List<Category>> =
        sqlDelight.changes.map { getAllVisibleMangaCategories() }

    override suspend fun getCategoriesByMangaId(mangaId: Long): List<Category> {
        val ids = sqlDelight.getCategoryIdsForEntry(MediaType.MANGA, resolveMangaId(mangaId)).toSet()
        return getAllMangaCategories().filter { it.id in ids }
    }

    override suspend fun getCategoriesByMangaIds(mangaIds: List<Long>): Map<Long, List<Category>> {
        val all = getAllMangaCategories().associateBy { it.id }
        val resolvedByOrig = mangaIds.associateWith { resolveMangaId(it) }
        val catIdsByManga = sqlDelight.getCategoryIdsByEntryIds(MediaType.MANGA, resolvedByOrig.values.distinct())
        return mangaIds.associateWith { id ->
            catIdsByManga[resolvedByOrig[id]].orEmpty().mapNotNull { all[it] }
        }
    }

    override suspend fun getVisibleCategoriesByMangaId(mangaId: Long): List<Category> =
        getCategoriesByMangaId(mangaId).filterNot { it.hidden || it.secret }

    override fun getCategoriesByMangaIdAsFlow(mangaId: Long): Flow<List<Category>> =
        sqlDelight.changes.map { getCategoriesByMangaId(mangaId) }

    override fun getVisibleCategoriesByMangaIdAsFlow(mangaId: Long): Flow<List<Category>> =
        sqlDelight.changes.map { getVisibleCategoriesByMangaId(mangaId) }

    override suspend fun insertMangaCategory(category: NewCategory) {
        sqlDelight.insertCategory(MediaType.MANGA, category.name, category.flags)
    }

    override suspend fun insertAllMangaCategories(categories: List<NewCategory>) {
        categories.forEach { insertMangaCategory(it) }
    }

    override suspend fun updateMangaCategoryName(categoryId: Long, name: String) {
        sqlDelight.renameCategoryById(MediaType.MANGA, categoryId, name)
    }

    override suspend fun updateMangaCategoryFlags(categoryId: Long, flags: Long) {
        sqlDelight.updateCategoryFlagsById(MediaType.MANGA, categoryId, flags)
    }

    override suspend fun updateMangaCategoryHidden(categoryId: Long, hidden: Boolean) {
        sqlDelight.setCategoryHiddenById(MediaType.MANGA, categoryId, hidden)
    }

    override suspend fun updateMangaCategorySecret(categoryId: Long, secret: Boolean) {
        sqlDelight.setCategorySecretById(MediaType.MANGA, categoryId, secret)
    }

    override suspend fun updateAllMangaCategoryFlags(flags: Long) {
        sqlDelight.updateAllCategoryFlags(MediaType.MANGA, flags)
    }

    override suspend fun updateMangaCategoryAllOrders(orderedIds: List<Long>) {
        sqlDelight.updateCategoryOrders(MediaType.MANGA, orderedIds)
    }

    override suspend fun deleteMangaCategory(categoryId: Long) {
        sqlDelight.deleteCategoryById(MediaType.MANGA, categoryId)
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
