package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

interface CatalogueSource : MangaSource {
    override val lang: String
    val supportsLatest: Boolean

    val supportsRelatedMangas: Boolean get() = false

    suspend fun fetchRelatedMangaList(manga: SManga): List<SManga> =
        throw UnsupportedOperationException("Unsupported!")

    @Deprecated("Use suspend getPopularManga")
    fun fetchPopularManga(page: Int): Observable<MangasPage> = Observable.just(MangasPage(emptyList(), false))

    suspend fun getPopularManga(page: Int): MangasPage = fetchPopularManga(page).awaitSingle()

    @Deprecated("Use suspend getSearchManga")
    fun fetchSearchManga(page: Int, query: String, filters: FilterList): Observable<MangasPage> =
        Observable.just(MangasPage(emptyList(), false))

    suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        fetchSearchManga(page, query, filters).awaitSingle()

    @Deprecated("Use suspend getLatestUpdates")
    fun fetchLatestUpdates(page: Int): Observable<MangasPage> = Observable.just(MangasPage(emptyList(), false))

    suspend fun getLatestUpdates(page: Int): MangasPage = fetchLatestUpdates(page).awaitSingle()

    fun getFilterList(): FilterList = FilterList()
}
