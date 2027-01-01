package mihon.core.archive

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.Closeable
import java.io.File
import java.io.InputStream

/**
 * Pure JVM port of Android's `mihon.core.archive.EpubReader`.
 */
class EpubReader(private val reader: ArchiveReader) : Closeable by reader {

    private val pathSeparator = getPathSeparator()

    fun getInputStream(entryName: String): InputStream? = reader.getInputStream(entryName)

    fun getImagesFromPages(): List<String> {
        val ref = getPackageHref()
        val doc = getPackageDocument(ref)
        val pages = getPagesFromDocument(doc)
        return getImagesFromPages(pages, ref)
    }

    fun getPackageHref(): String {
        val meta = getInputStream(resolveZipPath("META-INF", "container.xml"))
        if (meta != null) {
            val metaDoc = meta.use { Jsoup.parse(it, null, "") }
            val path = metaDoc.getElementsByTag("rootfile").first()?.attr("full-path")
            if (path != null) {
                return path
            }
        }
        return resolveZipPath("OEBPS", "content.opf")
    }

    fun getPackageDocument(ref: String): Document =
        getInputStream(ref)!!.use { Jsoup.parse(it, null, "") }

    private fun getPagesFromDocument(document: Document): List<String> {
        val pages = document.select("manifest > item")
            .filter { node -> "application/xhtml+xml" == node.attr("media-type") }
            .associateBy { it.attr("id") }

        val spine = document.select("spine > itemref").map { it.attr("idref") }
        return spine.mapNotNull { pages[it] }.map { it.attr("href") }
    }

    private fun getImagesFromPages(pages: List<String>, packageHref: String): List<String> {
        val result = mutableListOf<String>()
        val basePath = getParentDirectory(packageHref)
        pages.forEach { page ->
            val entryPath = resolveZipPath(basePath, page)
            val stream = getInputStream(entryPath) ?: return@forEach
            val document = stream.use { Jsoup.parse(it, null, "") }
            val imageBasePath = getParentDirectory(entryPath)

            document.allElements.forEach {
                when (it.tagName()) {
                    "img" -> {
                        val src = it.attr("src")
                        if (src.isNotBlank()) result.add(resolveZipPath(imageBasePath, src))
                    }

                    "image" -> {
                        val href = it.attr("xlink:href").ifBlank { it.attr("href") }
                        if (href.isNotBlank()) result.add(resolveZipPath(imageBasePath, href))
                    }
                }
            }
        }
        return result
    }

    private fun getPathSeparator(): String {
        val meta = getInputStream("META-INF\\container.xml")
        return if (meta != null) {
            meta.close()
            "\\"
        } else {
            "/"
        }
    }

    private fun resolveZipPath(basePath: String, relativePath: String): String {
        if (relativePath.startsWith(pathSeparator)) return relativePath
        var fixedBasePath = basePath.replace(pathSeparator, File.separator)
        if (!fixedBasePath.startsWith(File.separator)) {
            fixedBasePath = "${File.separator}$fixedBasePath"
        }
        val fixedRelativePath = relativePath.replace(pathSeparator, File.separator)
        val resolvedPath = File(fixedBasePath, fixedRelativePath).canonicalPath
        val driveStripped = if (resolvedPath.length >= 2 && resolvedPath[1] == ':') {
            resolvedPath.substring(2)
        } else {
            resolvedPath
        }
        return driveStripped.replace(File.separator, pathSeparator).trimStart(pathSeparator[0])
    }

    private fun getParentDirectory(path: String): String {
        val separatorIndex = path.lastIndexOf(pathSeparator)
        return if (separatorIndex >= 0) path.substring(0, separatorIndex) else ""
    }
}
