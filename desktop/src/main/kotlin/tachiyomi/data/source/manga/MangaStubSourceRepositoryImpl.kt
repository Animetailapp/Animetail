package tachiyomi.data.source.manga

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.manga.model.StubMangaSource
import tachiyomi.domain.source.manga.repository.MangaStubSourceRepository
import java.util.concurrent.ConcurrentHashMap

class MangaStubSourceRepositoryImpl : MangaStubSourceRepository {
    private val store = ConcurrentHashMap<Long, StubMangaSource>()
    private val changes = MutableStateFlow(0L)

    override fun subscribeAllManga(): Flow<List<StubMangaSource>> =
        changes.map { store.values.toList() }

    override suspend fun getStubMangaSource(id: Long): StubMangaSource? = store[id]

    override suspend fun upsertStubMangaSource(id: Long, lang: String, name: String) {
        store[id] = StubMangaSource(id = id, lang = lang, name = name)
        changes.value = changes.value + 1L
    }
}
