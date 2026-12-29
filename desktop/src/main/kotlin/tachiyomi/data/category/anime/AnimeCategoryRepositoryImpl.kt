package tachiyomi.data.category.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.category.anime.repository.AnimeCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.NewCategory

class AnimeCategoryRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : AnimeCategoryRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveAnimeId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.ANIME) ?: id

    override suspend fun getAnimeCategory(id: Long): Category? =
        getAllAnimeCategories().firstOrNull { it.id == id }

    override suspend fun getAllAnimeCategories(): List<Category> =
        sqlDelight.getCategoriesWithSecret(MediaType.ANIME).map { (cat, secret) -> cat.toDomain(secret) }

    override suspend fun getAllVisibleAnimeCategories(): List<Category> =
        getAllAnimeCategories().filterNot { it.hidden || it.secret }

    override fun getAllAnimeCategoriesAsFlow(): Flow<List<Category>> =
        sqlDelight.changes.map { getAllAnimeCategories() }

    override fun getAllVisibleAnimeCategoriesAsFlow(): Flow<List<Category>> =
        sqlDelight.changes.map { getAllVisibleAnimeCategories() }

    override suspend fun getCategoriesByAnimeId(animeId: Long): List<Category> {
        val ids = sqlDelight.getCategoryIdsForEntry(MediaType.ANIME, resolveAnimeId(animeId)).toSet()
        return getAllAnimeCategories().filter { it.id in ids }
    }

    override suspend fun getCategoriesByAnimeIds(animeIds: List<Long>): Map<Long, List<Category>> {
        val all = getAllAnimeCategories().associateBy { it.id }
        val resolvedByOrig = animeIds.associateWith { resolveAnimeId(it) }
        val catIdsByAnime = sqlDelight.getCategoryIdsByEntryIds(MediaType.ANIME, resolvedByOrig.values.distinct())
        return animeIds.associateWith { id ->
            catIdsByAnime[resolvedByOrig[id]].orEmpty().mapNotNull { all[it] }
        }
    }

    override suspend fun getVisibleCategoriesByAnimeId(animeId: Long): List<Category> =
        getCategoriesByAnimeId(animeId).filterNot { it.hidden || it.secret }

    override fun getCategoriesByAnimeIdAsFlow(animeId: Long): Flow<List<Category>> =
        sqlDelight.changes.map { getCategoriesByAnimeId(animeId) }

    override fun getVisibleCategoriesByAnimeIdAsFlow(animeId: Long): Flow<List<Category>> =
        sqlDelight.changes.map { getVisibleCategoriesByAnimeId(animeId) }

    override suspend fun insertAnimeCategory(category: NewCategory) {
        sqlDelight.insertCategory(MediaType.ANIME, category.name, category.flags)
    }

    override suspend fun insertAllAnimeCategories(categories: List<NewCategory>) {
        categories.forEach { insertAnimeCategory(it) }
    }

    override suspend fun updateAnimeCategoryName(categoryId: Long, name: String) {
        sqlDelight.renameCategoryById(MediaType.ANIME, categoryId, name)
    }

    override suspend fun updateAnimeCategoryFlags(categoryId: Long, flags: Long) {
        sqlDelight.updateCategoryFlagsById(MediaType.ANIME, categoryId, flags)
    }

    override suspend fun updateAnimeCategoryHidden(categoryId: Long, hidden: Boolean) {
        sqlDelight.setCategoryHiddenById(MediaType.ANIME, categoryId, hidden)
    }

    override suspend fun updateAnimeCategorySecret(categoryId: Long, secret: Boolean) {
        sqlDelight.setCategorySecretById(MediaType.ANIME, categoryId, secret)
    }

    override suspend fun updateAllAnimeCategoryFlags(flags: Long?) {
        sqlDelight.updateAllCategoryFlags(MediaType.ANIME, flags)
    }

    override suspend fun updateAnimeCategoryAllOrders(orderedIds: List<Long>) {
        sqlDelight.updateCategoryOrders(MediaType.ANIME, orderedIds)
    }

    override suspend fun deleteAnimeCategory(categoryId: Long) {
        sqlDelight.deleteCategoryById(MediaType.ANIME, categoryId)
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
