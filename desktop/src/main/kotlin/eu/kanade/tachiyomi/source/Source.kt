package eu.kanade.tachiyomi.source

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

interface Source {
    val id: Long
    val name: String
    val lang: String get() = ""

    @Deprecated("Use suspend getMangaDetails")
    fun fetchMangaDetails(manga: SManga): Observable<SManga> = throw IllegalStateException("Not used")

    suspend fun getMangaDetails(manga: SManga): SManga = fetchMangaDetails(manga).awaitSingle()

    @Deprecated("Use suspend getChapterList")
    fun fetchChapterList(manga: SManga): Observable<List<SChapter>> = throw IllegalStateException("Not used")

    suspend fun getChapterList(manga: SManga): List<SChapter> = fetchChapterList(manga).awaitSingle()

    @Deprecated("Use suspend getPageList")
    fun fetchPageList(chapter: SChapter): Observable<List<Page>> = throw IllegalStateException("Not used")

    suspend fun getPageList(chapter: SChapter): List<Page> = fetchPageList(chapter).awaitSingle()

    @Suppress("DEPRECATION")
    suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val updatedManga = if (fetchDetails) {
            try {
                getMangaDetails(manga)
            } catch (_: LinkageError) {
                manga
            } catch (_: AbstractMethodError) {
                manga
            }
        } else {
            manga
        }
        val updatedChapters = if (fetchChapters) {
            try {
                getChapterList(manga)
            } catch (_: LinkageError) {
                chapters
            } catch (_: AbstractMethodError) {
                chapters
            }
        } else {
            chapters
        }
        return SMangaUpdate(updatedManga, updatedChapters)
    }
}

interface MangaSource : Source {
    override val id: Long
    override val name: String
    override val lang: String get() = ""

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate = super.getMangaUpdate(manga, chapters, fetchDetails, fetchChapters)
}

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

interface SourceFactory {
    fun createSources(): List<Source>
}

interface ConfigurableSource : Source {
    fun setupPreferenceScreen(screen: PreferenceScreen)
}
