package mihon.feature.migration.list.search

import com.animetail.desktop.data.MediaEntry

class SmartAnimeSourceSearchEngine(
    extraSearchParams: String? = null,
    eligibleThreshold: Double = MIN_ELIGIBLE_THRESHOLD,
) : BaseSmartSearchEngine<MediaEntry>(
    extraSearchParams = extraSearchParams,
    eligibleThreshold = eligibleThreshold,
) {
    override fun getTitle(result: MediaEntry): String = result.title

    suspend fun searchRegular(
        searchAction: SearchAction<MediaEntry>,
        title: String,
    ): MediaEntry? = regularSearch(searchAction, title)

    suspend fun searchDeep(
        searchAction: SearchAction<MediaEntry>,
        title: String,
    ): MediaEntry? = deepSearch(searchAction, title)
}
