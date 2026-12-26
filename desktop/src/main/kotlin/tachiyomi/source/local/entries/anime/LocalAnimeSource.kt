package tachiyomi.source.local.entries.anime

import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.UnmeteredSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import tachiyomi.source.local.filter.anime.AnimeOrderBy
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem
import java.io.File

class LocalAnimeSource(
    private val fileSystem: LocalAnimeSourceFileSystem,
    private val fetchTypeManager: LocalAnimeFetchTypeManager = LocalAnimeFetchTypeManager(),
) : AnimeCatalogueSource, UnmeteredSource {

    override val name: String = LocaleManager.trOrDefault("local_source", "Local source")
    override val id: Long = ID
    override val lang: String = "other"
    override val supportsLatest: Boolean = true

    override suspend fun getPopularAnime(page: Int): AnimesPage = getSearchAnime(page, "", getFilterList())

    override suspend fun getLatestUpdates(page: Int): AnimesPage = getSearchAnime(page, "", getFilterList())

    override suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList): AnimesPage {
        val baseDir = fileSystem.getBaseDirectory()?.backingFile ?: return AnimesPage(emptyList(), false)
        val entries = LocalSources.scanLocalAnime(baseDir, query).map { entry ->
            SAnime.create().apply {
                url = entry.url
                title = entry.title
                author = entry.author
                artist = entry.artist
                description = entry.description
                genre = entry.genres.joinToString(", ").takeIf { it.isNotBlank() }
                status = entry.status
                thumbnail_url = entry.thumbnailUrl
                fetch_type = fetchTypeManager.find(File(entry.url))
                initialized = true
            }
        }
        return AnimesPage(entries, hasNextPage = false)
    }

    override suspend fun getAnimeDetails(anime: SAnime): SAnime {
        val dir = File(anime.url)
        val details = LocalSources.parseDetailsJson(dir) ?: return anime
        return anime.copy().apply {
            title = details.title ?: title
            author = details.author ?: author
            artist = details.artist ?: artist
            description = details.description ?: description
            if (details.genres.isNotEmpty()) genre = details.genres.joinToString(", ")
            if (details.status != 0) status = details.status
            fetch_type = fetchTypeManager.find(dir)
            initialized = true
        }
    }

    override suspend fun getEpisodeList(anime: SAnime): List<SEpisode> =
        LocalSources.scanLocalEpisodes(anime.url).map { ep ->
            SEpisode.create().apply {
                url = ep.url
                name = ep.name
                episode_number = ep.episodeNumber.toFloat()
                scanlator = ep.scanlator
                summary = ep.summary
                fillermark = ep.fillermark
                date_upload = ep.dateUpload
            }
        }

    override suspend fun getVideoList(episode: SEpisode): List<Video> =
        listOf(
            Video(
                videoUrl = episode.url,
                videoTitle = LocaleManager.trOrDefault(
                    "desktop_local_file",
                    "Local file (%s)",
                    File(episode.url).extension.uppercase(),
                ),
                preferred = true,
            ),
        )

    override fun getFilterList(): AnimeFilterList = AnimeFilterList(AnimeOrderBy.Popular())

    companion object {
        const val ID = LocalSources.LOCAL_ANIME_SOURCE_ID
    }
}
