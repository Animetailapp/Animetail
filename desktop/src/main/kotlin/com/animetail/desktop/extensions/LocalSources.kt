package com.animetail.desktop.extensions

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.hippo.unifile.UniFile
import org.json.JSONArray
import org.json.JSONObject
import tachiyomi.core.metadata.comicinfo.COMIC_INFO_FILE
import tachiyomi.core.metadata.comicinfo.ComicInfo
import tachiyomi.core.metadata.comicinfo.ComicInfoPublishingStatus
import tachiyomi.source.local.image.anime.LocalAnimeBackgroundManager
import tachiyomi.source.local.image.anime.LocalAnimeCoverManager
import tachiyomi.source.local.image.anime.LocalEpisodeThumbnailManager
import tachiyomi.source.local.image.manga.LocalMangaCoverManager
import tachiyomi.source.local.io.ArchiveManga
import tachiyomi.source.local.io.Format
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem
import tachiyomi.source.local.io.manga.LocalMangaSourceFileSystem
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

object LocalSources {
    const val LOCAL_ANIME_SOURCE_ID = 0L
    const val LOCAL_MANGA_SOURCE_ID = 0L

    // libmpv natively plays m3u/m3u8 playlists in addition to local video containers.
    // `.torrent` files are resolved via LocalTorrentHandler (TorrServer) inside PlayerActivity.
    private val VIDEO_EXTENSIONS =
        setOf("mp4", "mkv", "avi", "webm", "mov", "m4v", "wmv", "ts", "flv", "m3u", "m3u8", "torrent")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    // All Android manga archive formats supported via LocalMangaArchiveReader (ZIP/CBZ/EPUB, 7Z/CB7, TAR/CBT, RAR/CBR).
    private val ARCHIVE_EXTENSIONS = setOf("cbz", "zip", "epub", "cbr", "rar", "7z", "cb7", "tar", "cbt")

    private val naturalComparator = Comparator<String> { a, b ->
        val tokenRegex = Regex("""(\d+|\D+)""")
        val ta = tokenRegex.findAll(a).map { it.value }.toList()
        val tb = tokenRegex.findAll(b).map { it.value }.toList()
        val len = minOf(ta.size, tb.size)
        for (i in 0 until len) {
            val pa = ta[i]
            val pb = tb[i]
            val cmp = if (pa[0].isDigit() && pb[0].isDigit()) {
                val na = pa.toBigIntegerOrNull()
                val nb = pb.toBigIntegerOrNull()
                if (na != null && nb != null) na.compareTo(nb) else pa.compareTo(pb, ignoreCase = true)
            } else {
                pa.compareTo(pb, ignoreCase = true)
            }
            if (cmp != 0) return@Comparator cmp
        }
        ta.size.compareTo(tb.size)
    }

    data class LocalDetails(
        val title: String? = null,
        val author: String? = null,
        val artist: String? = null,
        val description: String? = null,
        val genres: List<String> = emptyList(),
        val status: Int = 0,
    )

    private data class ItemOverride(
        val name: String? = null,
        val number: Double? = null,
        val scanlator: String? = null,
        val summary: String? = null,
        val dateUpload: Long? = null,
        val fillermark: Boolean? = null,
    )

    fun parseDetailsJson(dir: File): LocalDetails? {
        val file = File(dir, "details.json")
        val jsonDetails = if (file.exists() && file.isFile) {
            runCatching {
                val obj = JSONObject(file.readText(Charsets.UTF_8))
                val title = obj.optString("title", "").trim().takeIf { it.isNotEmpty() }
                val author = obj.optString("author", "").trim().takeIf { it.isNotEmpty() }
                val artist = obj.optString("artist", "").trim().takeIf { it.isNotEmpty() }
                val description = obj.optString("description", "").trim().takeIf { it.isNotEmpty() }
                val genres = parseGenres(obj)
                val status = parseStatus(obj)
                LocalDetails(
                    title = title,
                    author = author,
                    artist = artist,
                    description = description,
                    genres = genres,
                    status = status,
                )
            }.getOrNull()
        } else {
            null
        }
        val comicInfo = readComicInfo(dir) ?: return jsonDetails
        if (jsonDetails == null) return comicInfo.toLocalDetails()
        val ci = comicInfo.toLocalDetails()
        return LocalDetails(
            title = jsonDetails.title ?: ci.title,
            author = jsonDetails.author ?: ci.author,
            artist = jsonDetails.artist ?: ci.artist,
            description = jsonDetails.description ?: ci.description,
            genres = jsonDetails.genres.ifEmpty { ci.genres },
            status = if (jsonDetails.status != 0) jsonDetails.status else ci.status,
        )
    }

    /**
     * Reads `ComicInfo.xml` either directly inside [dir] or inside the first supported manga archive in [dir].
     */
    fun readComicInfo(dir: File): ComicInfo? {
        val direct = File(dir, COMIC_INFO_FILE)
        if (direct.exists() && direct.isFile) {
            return runCatching { ComicInfo.parseXml(direct.readBytes()) }.getOrNull()
        }
        val firstArchive = dir.listFiles()
            ?.filter { it.isFile && ArchiveManga.isSupported(UniFile(it)) }
            ?.sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }
            ?.firstOrNull() ?: return null
        return runCatching {
            val xmlBytes = LocalMangaArchiveReader.readComicInfoXml(firstArchive) ?: return@runCatching null
            ComicInfo.parseXml(xmlBytes)
        }.getOrNull()
    }

    private fun ComicInfo.toLocalDetails(): LocalDetails {
        val genres = listOfNotNull(genre?.value, tags?.value, categories?.value)
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val artists = listOfNotNull(
            penciller?.value,
            inker?.value,
            colorist?.value,
            letterer?.value,
            coverArtist?.value,
        )
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
            .takeIf { it.isNotEmpty() }
        return LocalDetails(
            title = series?.value?.takeIf { it.isNotBlank() } ?: title?.value?.takeIf { it.isNotBlank() },
            author = writer?.value?.takeIf { it.isNotBlank() },
            artist = artists,
            description = summary?.value?.takeIf { it.isNotBlank() },
            genres = genres,
            status = ComicInfoPublishingStatus.toSMangaValue(publishingStatus?.value),
        )
    }

    fun scanLocalAnime(rootDir: File, query: String = ""): List<MediaEntry> {
        if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()
        val filter = query.trim().lowercase(Locale.ROOT)
        val dirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        val animeFs = LocalAnimeSourceFileSystem { rootDir }
        val coverManager = LocalAnimeCoverManager(animeFs)
        val backgroundManager = LocalAnimeBackgroundManager(animeFs)
        return dirs
            .sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }
            .mapNotNull { dir ->
                val details = parseDetailsJson(dir)
                val title = details?.title ?: dir.name
                if (filter.isNotEmpty() &&
                    !dir.name.lowercase(Locale.ROOT).contains(filter) &&
                    !title.lowercase(Locale.ROOT).contains(filter)
                ) {
                    return@mapNotNull null
                }
                val cover = coverManager.find(dir.absolutePath)?.backingFile
                    ?: findFallbackImage(dir)
                val background = backgroundManager.find(dir.absolutePath)?.uri?.toString()
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = LOCAL_ANIME_SOURCE_ID,
                    url = dir.absolutePath,
                    title = title,
                    author = details?.author,
                    artist = details?.artist,
                    description = details?.description ?: LocaleManager.trOrDefault(
                        "desktop_local_folder",
                        "Local folder: %s",
                        dir.absolutePath,
                    ),
                    genres = details?.genres.orEmpty(),
                    status = details?.status ?: 0,
                    thumbnailUrl = cover?.toURI()?.toString(),
                    backgroundUrl = background,
                    initialized = true,
                )
            }
    }

    fun scanLocalEpisodes(animeDirPath: String, animeId: Long = 0): List<EpisodeItem> {
        val dir = File(animeDirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val overrides = parseItemOverrides(File(dir, "episodes.json"), isEpisode = true)
        val thumbnailManager = LocalEpisodeThumbnailManager(
            LocalAnimeSourceFileSystem { dir.parentFile ?: dir },
        )
        val files = dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase(Locale.ROOT) in VIDEO_EXTENSIONS }
            .orEmpty()
            .sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }

        return files.mapIndexed { idx, file ->
            val defaultNumber = extractNumber(file.nameWithoutExtension) ?: (idx + 1).toDouble()
            val ov = matchOverride(overrides, file.name, file.nameWithoutExtension, defaultNumber)
            val thumbnailUrl = thumbnailManager.find(dir.absolutePath, file.name)?.uri?.toString()
            EpisodeItem(
                animeId = animeId,
                url = file.absolutePath,
                name = ov?.name ?: file.nameWithoutExtension,
                episodeNumber = ov?.number ?: defaultNumber,
                scanlator = ov?.scanlator,
                summary = ov?.summary,
                previewUrl = thumbnailUrl,
                fillermark = ov?.fillermark ?: false,
                dateUpload = ov?.dateUpload ?: file.lastModified(),
                sourceOrder = idx.toLong(),
            )
        }
    }

    fun scanLocalManga(rootDir: File, query: String = ""): List<MediaEntry> {
        if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()
        val filter = query.trim().lowercase(Locale.ROOT)
        val dirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        val coverManager = LocalMangaCoverManager(LocalMangaSourceFileSystem { rootDir })
        return dirs
            .sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }
            .mapNotNull { dir ->
                val details = parseDetailsJson(dir)
                val title = details?.title ?: dir.name
                if (filter.isNotEmpty() &&
                    !dir.name.lowercase(Locale.ROOT).contains(filter) &&
                    !title.lowercase(Locale.ROOT).contains(filter)
                ) {
                    return@mapNotNull null
                }
                val cover = coverManager.find(dir.absolutePath)?.backingFile
                    ?: findFallbackImage(dir)
                    ?: extractArchiveCoverToManager(dir, coverManager)
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = LOCAL_MANGA_SOURCE_ID,
                    url = dir.absolutePath,
                    title = title,
                    author = details?.author,
                    artist = details?.artist,
                    description = details?.description ?: LocaleManager.trOrDefault(
                        "desktop_local_folder",
                        "Local folder: %s",
                        dir.absolutePath,
                    ),
                    genres = details?.genres.orEmpty(),
                    status = details?.status ?: 0,
                    thumbnailUrl = cover?.toURI()?.toString(),
                    initialized = true,
                )
            }
    }

    fun scanLocalChapters(mangaDirPath: String, mangaId: Long = 0): List<ChapterItem> {
        val dir = File(mangaDirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val overrides = parseItemOverrides(File(dir, "chapters.json"), isEpisode = false)
        val items = dir.listFiles()
            ?.filter { file ->
                when (runCatching { Format.valueOf(UniFile(file)) }.getOrNull()) {
                    is Format.Archive, is Format.Epub -> true
                    is Format.Directory -> hasImages(file)
                    null -> false
                }
            }
            .orEmpty()
            .sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }

        return items.mapIndexed { idx, file ->
            val defaultName = if (file.isDirectory) file.name else file.nameWithoutExtension
            val defaultNumber = extractNumber(defaultName) ?: (idx + 1).toDouble()
            val ov = matchOverride(overrides, file.name, defaultName, defaultNumber)
            ChapterItem(
                mangaId = mangaId,
                url = file.absolutePath,
                name = ov?.name ?: defaultName,
                chapterNumber = ov?.number ?: defaultNumber,
                scanlator = ov?.scanlator,
                dateUpload = ov?.dateUpload ?: file.lastModified(),
                sourceOrder = idx.toLong(),
            )
        }
    }

    fun readLocalChapterPages(chapterPath: String): List<LocalMangaPage> {
        val target = File(chapterPath)
        if (!target.exists()) return emptyList()
        return when (runCatching { Format.valueOf(UniFile(target)) }.getOrNull()) {
            is Format.Directory -> {
                target.listFiles()
                    ?.filter { it.isFile && it.extension.lowercase(Locale.ROOT) in IMAGE_EXTENSIONS }
                    .orEmpty()
                    .sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }
                    .mapIndexed { idx, f -> LocalMangaPage.FilePage(idx, f) }
            }

            is Format.Epub -> readEpubPages(target)

            is Format.Archive -> {
                runCatching {
                    LocalMangaArchiveReader.listImageEntries(target, naturalComparator)
                        .mapIndexed { idx, entryName ->
                            LocalMangaPage.ZipPage(idx, target, entryName)
                        }
                }.getOrDefault(emptyList())
            }

            null -> emptyList()
        }
    }

    fun readLocalArchiveEntryBytes(archiveFile: File, entryName: String): ByteArray? =
        runCatching { LocalMangaArchiveReader.readEntryBytes(archiveFile, entryName) }.getOrNull()

    private fun extractArchiveCoverToManager(dir: File, coverManager: LocalMangaCoverManager): File? {
        val firstArchive = dir.listFiles()
            ?.filter { it.isFile && ArchiveManga.isSupported(UniFile(it)) }
            ?.sortedWith { a, b -> naturalComparator.compare(a.name, b.name) }
            ?.firstOrNull() ?: return null
        val (_, bytes) = LocalMangaArchiveReader.extractCoverImage(firstArchive, naturalComparator) ?: return null
        return runCatching {
            coverManager.update(dir.absolutePath, ByteArrayInputStream(bytes))?.backingFile
        }.getOrNull()
    }

    private fun readEpubPages(epubFile: File): List<LocalMangaPage> = runCatching {
        ZipFile(epubFile).use { zip ->
            val allImages = zip.entries().asSequence()
                .filter { entry ->
                    !entry.isDirectory &&
                        !entry.name.startsWith("__MACOSX/") &&
                        !entry.name.startsWith("META-INF/", ignoreCase = true) &&
                        entry.name.substringAfterLast('.').lowercase(Locale.ROOT) in IMAGE_EXTENSIONS
                }
                .map { it.name }
                .sortedWith(naturalComparator)
                .toList()
            if (allImages.isEmpty()) return@use emptyList()

            val imageSet = allImages.toSet()
            val orderedFromSpine = extractEpubSpineImages(zip, imageSet)
            val finalOrder = if (orderedFromSpine.isNotEmpty()) {
                orderedFromSpine
            } else {
                allImages
            }
            finalOrder.mapIndexed { idx, entryName ->
                LocalMangaPage.ZipPage(idx, epubFile, entryName)
            }
        }
    }.getOrDefault(emptyList())

    private fun extractEpubSpineImages(zip: ZipFile, availableImages: Set<String>): List<String> {
        val containerEntry = zip.getEntry("META-INF/container.xml") ?: return emptyList()
        val containerXml = zip.getInputStream(containerEntry).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val opfPath = Regex("""full-path\s*=\s*["']([^"']+)["']""")
            .find(containerXml)
            ?.groupValues
            ?.getOrNull(1)
            ?: return emptyList()
        val opfEntry = zip.getEntry(opfPath) ?: return emptyList()
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opfXml = zip.getInputStream(opfEntry).bufferedReader(Charsets.UTF_8).use { it.readText() }

        val manifest = mutableMapOf<String, String>()
        val itemRegex = Regex("""<item\b[^>]*>""", RegexOption.IGNORE_CASE)
        val idRegex = Regex("""\bid\s*=\s*["']([^"']+)["']""")
        val hrefRegex = Regex("""\bhref\s*=\s*["']([^"']+)["']""")
        for (match in itemRegex.findAll(opfXml)) {
            val tag = match.value
            val id = idRegex.find(tag)?.groupValues?.getOrNull(1) ?: continue
            val href = hrefRegex.find(tag)?.groupValues?.getOrNull(1) ?: continue
            manifest[id] = resolveRelativePath(opfDir, href)
        }

        val spineIds = Regex("""<itemref\b[^>]*\bidref\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(opfXml)
            .mapNotNull { it.groupValues.getOrNull(1) }
            .toList()
        if (spineIds.isEmpty()) return emptyList()

        val imgAttrRegex = Regex("""(?:src|xlink:href|href)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val result = LinkedHashSet<String>()
        for (idref in spineIds) {
            val docPath = manifest[idref] ?: continue
            if (docPath in availableImages) {
                result.add(docPath)
                continue
            }
            val docEntry = zip.getEntry(docPath) ?: continue
            val docDir = docPath.substringBeforeLast('/', "")
            val html = zip.getInputStream(docEntry).bufferedReader(Charsets.UTF_8).use { it.readText() }
            for (m in imgAttrRegex.findAll(html)) {
                val rawHref = m.groupValues.getOrNull(1)?.substringBefore('#')?.substringBefore('?') ?: continue
                val resolved = resolveRelativePath(docDir, rawHref)
                if (resolved in availableImages) {
                    result.add(resolved)
                }
            }
        }
        return result.toList()
    }

    private fun resolveRelativePath(baseDir: String, relative: String): String {
        val combined = if (baseDir.isBlank()) relative else "$baseDir/$relative"
        val parts = mutableListOf<String>()
        for (seg in combined.replace('\\', '/').split('/')) {
            when {
                seg.isEmpty() || seg == "." -> continue
                seg == ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(seg)
            }
        }
        return parts.joinToString("/")
    }

    private fun parseGenres(obj: JSONObject): List<String> {
        val raw = obj.opt("genre") ?: obj.opt("genres") ?: return emptyList()
        return when (raw) {
            is JSONArray -> (0 until raw.length())
                .mapNotNull { raw.optString(it, "").trim().takeIf { g -> g.isNotEmpty() } }

            is String -> raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            else -> emptyList()
        }
    }

    private fun parseStatus(obj: JSONObject): Int {
        val raw = obj.opt("status") ?: return 0
        return when (raw) {
            is Number -> raw.toInt().coerceIn(0, 6)

            is String -> {
                raw.trim().toIntOrNull()?.coerceIn(0, 6) ?: when (raw.trim().lowercase(Locale.ROOT)) {
                    "ongoing", "en emision", "en emisión" -> 1
                    "completed", "complete", "completado", "finished" -> 2
                    "licensed" -> 3
                    "publishing_finished", "publishing finished" -> 4
                    "cancelled", "canceled" -> 5
                    "on_hiatus", "on hiatus", "hiatus" -> 6
                    else -> 0
                }
            }

            else -> 0
        }
    }

    private fun parseItemOverrides(file: File, isEpisode: Boolean): Map<String, ItemOverride> {
        if (!file.exists() || !file.isFile) return emptyMap()
        return runCatching {
            val text = file.readText(Charsets.UTF_8).trim()
            if (text.isEmpty()) return@runCatching emptyMap()
            val map = mutableMapOf<String, ItemOverride>()
            if (text.startsWith("[")) {
                val arr = JSONArray(text)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val ov = parseOverrideObject(obj, isEpisode)
                    val keys = listOfNotNull(
                        obj.optString("file", "").trim().takeIf { it.isNotEmpty() },
                        obj.optString("filename", "").trim().takeIf { it.isNotEmpty() },
                        obj.optString("url", "").trim().takeIf { it.isNotEmpty() },
                        ov.number?.let { "#num:$it" },
                    )
                    keys.forEach { k -> map[k.lowercase(Locale.ROOT)] = ov }
                }
            } else if (text.startsWith("{")) {
                val root = JSONObject(text)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    map[key.trim().lowercase(Locale.ROOT)] = parseOverrideObject(obj, isEpisode)
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun parseOverrideObject(obj: JSONObject, isEpisode: Boolean): ItemOverride {
        val numKey = if (isEpisode) "episode_number" else "chapter_number"
        val number = when {
            obj.has(numKey) && !obj.isNull(numKey) -> obj.optDouble(numKey, Double.NaN).takeIf { !it.isNaN() }
            obj.has("number") && !obj.isNull("number") -> obj.optDouble("number", Double.NaN).takeIf { !it.isNaN() }
            else -> null
        }
        val dateUpload = obj.optLong("date_upload", -1L).takeIf { it > 0L }
            ?: obj.optLong("dateUpload", -1L).takeIf { it > 0L }
        val fillermark = if (obj.has("fillermark")) obj.optBoolean("fillermark", false) else null
        return ItemOverride(
            name = obj.optString("name", "").trim().takeIf { it.isNotEmpty() }
                ?: obj.optString("title", "").trim().takeIf { it.isNotEmpty() },
            number = number,
            scanlator = obj.optString("scanlator", "").trim().takeIf { it.isNotEmpty() },
            summary = obj.optString("summary", "").trim().takeIf { it.isNotEmpty() },
            dateUpload = dateUpload,
            fillermark = fillermark,
        )
    }

    private fun matchOverride(
        overrides: Map<String, ItemOverride>,
        fileName: String,
        baseName: String,
        number: Double,
    ): ItemOverride? {
        if (overrides.isEmpty()) return null
        return overrides[fileName.lowercase(Locale.ROOT)]
            ?: overrides[baseName.lowercase(Locale.ROOT)]
            ?: overrides["#num:$number"]
    }

    private fun findFallbackImage(dir: File): File? =
        dir.listFiles()?.firstOrNull {
            it.isFile && it.extension.lowercase(Locale.ROOT) in IMAGE_EXTENSIONS
        }

    private fun hasImages(dir: File): Boolean =
        dir.listFiles()?.any { it.isFile && it.extension.lowercase(Locale.ROOT) in IMAGE_EXTENSIONS } == true

    private fun extractNumber(name: String): Double? {
        val matches = Regex("""(\d+(?:\.\d+)?)""").findAll(name).toList()
        return matches.lastOrNull()?.value?.toDoubleOrNull()
    }
}

sealed interface LocalMangaPage {
    val index: Int

    data class FilePage(override val index: Int, val file: File) : LocalMangaPage
    data class ZipPage(override val index: Int, val zipFile: File, val entryName: String) : LocalMangaPage
}
