package tachiyomi.source.local.entries.manga

import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.i18n.LocaleManager
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import mihon.core.archive.ArchiveReader
import mihon.core.archive.EpubReader
import tachiyomi.source.local.filter.manga.MangaOrderBy
import tachiyomi.source.local.io.Format
import tachiyomi.source.local.io.manga.LocalMangaSourceFileSystem
import tachiyomi.source.local.metadata.fillMetadata
import java.io.File

class LocalMangaSource(
    private val fileSystem: LocalMangaSourceFileSystem,
) : CatalogueSource, UnmeteredSource {

    override val name: String = LocaleManager.trOrDefault("local_source", "Local source")
    override val id: Long = ID
    override val lang: String = "other"
    override val supportsLatest: Boolean = true

    override suspend fun getPopularManga(page: Int): MangasPage = getSearchManga(page, "", getFilterList())

    override suspend fun getLatestUpdates(page: Int): MangasPage = getSearchManga(page, "", getFilterList())

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        val baseDir = fileSystem.getBaseDirectory()?.backingFile ?: return MangasPage(emptyList(), false)
        val entries = LocalSources.scanLocalManga(baseDir, query).map { entry ->
            SManga.create().apply {
                url = entry.url
                title = entry.title
                author = entry.author
                artist = entry.artist
                description = entry.description
                genre = entry.genres.joinToString(", ").takeIf { it.isNotBlank() }
                status = entry.status
                thumbnail_url = entry.thumbnailUrl
                initialized = true
            }
        }
        return MangasPage(entries, hasNextPage = false)
    }

    override suspend fun getMangaDetails(manga: SManga): SManga {
        val details = LocalSources.parseDetailsJson(File(manga.url)) ?: return manga
        return manga.copy().apply {
            title = details.title ?: title
            author = details.author ?: author
            artist = details.artist ?: artist
            description = details.description ?: description
            if (details.genres.isNotEmpty()) genre = details.genres.joinToString(", ")
            if (details.status != 0) status = details.status
            initialized = true
        }
    }

    override suspend fun getChapterList(manga: SManga): List<SChapter> =
        LocalSources.scanLocalChapters(manga.url).map { ch ->
            SChapter.create().apply {
                url = ch.url
                name = ch.name
                chapter_number = ch.chapterNumber.toFloat()
                scanlator = ch.scanlator
                date_upload = ch.dateUpload

                val file = File(ch.url)
                if (file.isFile && runCatching { Format.valueOf(UniFile(file)) }.getOrNull() is Format.Epub) {
                    val hadCustomName = ch.name != file.nameWithoutExtension
                    val existingScanlator = ch.scanlator
                    val existingDate = ch.dateUpload
                    runCatching {
                        EpubReader(ArchiveReader(file)).use { epub ->
                            epub.fillMetadata(manga, this)
                        }
                    }
                    if (hadCustomName) name = ch.name
                    if (!existingScanlator.isNullOrBlank()) scanlator = existingScanlator
                    if (existingDate != file.lastModified()) date_upload = existingDate
                }
            }
        }

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        LocalSources.readLocalChapterPages(chapter.url).map { page ->
            when (page) {
                is LocalMangaPage.FilePage -> Page(index = page.index, imageUrl = page.file.toURI().toString())

                is LocalMangaPage.ZipPage -> Page(
                    index = page.index,
                    imageUrl = "${page.zipFile.toURI()}!/${page.entryName}",
                )
            }
        }

    override fun getFilterList(): FilterList = FilterList(MangaOrderBy.Popular())

    companion object {
        const val ID = LocalSources.LOCAL_MANGA_SOURCE_ID
    }
}
