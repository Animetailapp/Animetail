package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.associateSourceDirectories
import eu.kanade.tachiyomi.data.download.restoreSharedDirectories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure JVM downloaded chapter index cache matching Android's `MangaDownloadCache`.
 */
class MangaDownloadCache(private val provider: MangaDownloadProvider) {
    private val index = ConcurrentHashMap<String, MutableSet<String>>()
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    fun isChapterDownloaded(sourceName: String, mangaTitle: String, chapterName: String): Boolean {
        val key = cacheKey(sourceName, mangaTitle)
        return index[key]?.contains(MangaDownloadProvider.sanitizeSegment(chapterName)) == true
    }

    fun getDownloadCount(sourceName: String, mangaTitle: String): Int =
        index[cacheKey(sourceName, mangaTitle)]?.size ?: 0

    fun addChapter(sourceName: String, mangaTitle: String, chapterName: String) {
        val key = cacheKey(sourceName, mangaTitle)
        index.computeIfAbsent(key) { ConcurrentHashMap.newKeySet() }
            .add(MangaDownloadProvider.sanitizeSegment(chapterName))
        notifyChange()
    }

    fun removeChapter(sourceName: String, mangaTitle: String, chapterName: String) {
        val key = cacheKey(sourceName, mangaTitle)
        if (index[key]?.remove(MangaDownloadProvider.sanitizeSegment(chapterName)) == true) {
            notifyChange()
        }
    }

    fun removeManga(sourceName: String, mangaTitle: String) {
        if (index.remove(cacheKey(sourceName, mangaTitle)) != null) {
            notifyChange()
        }
    }

    fun invalidate() {
        index.clear()
        val root = provider.getDownloadsDir()
        if (root.isDirectory) {
            root.listFiles(File::isDirectory).orEmpty().forEach { sourceDir ->
                sourceDir.listFiles(File::isDirectory).orEmpty().forEach { mangaDir ->
                    val chapters = ConcurrentHashMap.newKeySet<String>()
                    mangaDir.listFiles().orEmpty().forEach { item ->
                        if (item.isDirectory || item.extension.equals("cbz", ignoreCase = true)) {
                            chapters.add(item.nameWithoutExtension)
                        }
                    }
                    if (chapters.isNotEmpty()) {
                        index[cacheKey(sourceDir.name, mangaDir.name)] = chapters
                    }
                }
            }
        }
        notifyChange()
    }

    fun resolveSourceDirectories(sourceIdsByDirName: Map<String, List<Long>>): Map<Long, File> {
        val root = provider.getDownloadsDir()
        val dirs = if (root.isDirectory) root.listFiles(File::isDirectory).orEmpty().toList() else emptyList()
        val mapped = associateSourceDirectories(
            directories = dirs,
            sourceIdsByDirName = sourceIdsByDirName,
            directoryName = { it.name },
            createEntry = { it },
        )
        return restoreSharedDirectories(mapped) { it.canonicalPath }
    }

    private fun cacheKey(sourceName: String, mangaTitle: String): String =
        "${MangaDownloadProvider.sanitizeSegment(sourceName)}|${MangaDownloadProvider.sanitizeSegment(mangaTitle)}"

    private fun notifyChange() {
        _changes.value = _changes.value + 1L
    }
}
