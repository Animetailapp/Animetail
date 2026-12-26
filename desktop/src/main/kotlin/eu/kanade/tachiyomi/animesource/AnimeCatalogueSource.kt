package eu.kanade.tachiyomi.animesource

import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

interface AnimeCatalogueSource : AnimeSource {
    override val lang: String
    val supportsLatest: Boolean

    @Deprecated("Use suspend getPopularAnime")
    fun fetchPopularAnime(page: Int): Observable<AnimesPage> = Observable.just(AnimesPage(emptyList(), false))

    suspend fun getPopularAnime(page: Int): AnimesPage = fetchPopularAnime(page).awaitSingle()

    @Deprecated("Use suspend getSearchAnime")
    fun fetchSearchAnime(page: Int, query: String, filters: AnimeFilterList): Observable<AnimesPage> =
        Observable.just(AnimesPage(emptyList(), false))

    suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList): AnimesPage =
        fetchSearchAnime(page, query, filters).awaitSingle()

    @Deprecated("Use suspend getLatestUpdates")
    fun fetchLatestUpdates(page: Int): Observable<AnimesPage> = Observable.just(AnimesPage(emptyList(), false))

    suspend fun getLatestUpdates(page: Int): AnimesPage = fetchLatestUpdates(page).awaitSingle()

    fun getFilterList(): AnimeFilterList = AnimeFilterList()
}
