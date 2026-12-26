package tachiyomi.data.source.anime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.domain.source.anime.repository.AnimeStubSourceRepository
import java.util.concurrent.ConcurrentHashMap

class AnimeStubSourceRepositoryImpl : AnimeStubSourceRepository {
    private val store = ConcurrentHashMap<Long, StubAnimeSource>()
    private val changes = MutableStateFlow(0L)

    override fun subscribeAllAnime(): Flow<List<StubAnimeSource>> =
        changes.map { store.values.toList() }

    override suspend fun getStubAnimeSource(id: Long): StubAnimeSource? = store[id]

    override suspend fun upsertStubAnimeSource(id: Long, lang: String, name: String) {
        store[id] = StubAnimeSource(id = id, lang = lang, name = name)
        changes.value = changes.value + 1L
    }
}
