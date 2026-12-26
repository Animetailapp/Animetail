package tachiyomi.core.metadata.comicinfo

import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.serialization.Serializable
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

const val COMIC_INFO_FILE = "ComicInfo.xml"

fun SManga.getComicInfo() = ComicInfo(
    series = ComicInfo.Series(title),
    summary = description?.let { ComicInfo.Summary(it) },
    writer = author?.let { ComicInfo.Writer(it) },
    penciller = artist?.let { ComicInfo.Penciller(it) },
    genre = genre?.let { ComicInfo.Genre(it) },
    publishingStatus = ComicInfo.PublishingStatusTachiyomi(
        ComicInfoPublishingStatus.toComicInfoValue(status.toLong()),
    ),
    title = null,
    number = null,
    web = null,
    translator = null,
    inker = null,
    colorist = null,
    letterer = null,
    coverArtist = null,
    tags = null,
    year = null,
    month = null,
    day = null,
    categories = null,
    source = null,
)

fun SManga.copyFromComicInfo(comicInfo: ComicInfo) {
    comicInfo.series?.let { title = it.value }
    comicInfo.writer?.let { author = it.value }
    comicInfo.summary?.let { description = it.value }

    listOfNotNull(
        comicInfo.genre?.value,
        comicInfo.tags?.value,
        comicInfo.categories?.value,
    )
        .distinct()
        .joinToString(", ") { it.trim() }
        .takeIf { it.isNotEmpty() }
        ?.let { genre = it }

    listOfNotNull(
        comicInfo.penciller?.value,
        comicInfo.inker?.value,
        comicInfo.colorist?.value,
        comicInfo.letterer?.value,
        comicInfo.coverArtist?.value,
    )
        .flatMap { it.split(", ") }
        .distinct()
        .joinToString(", ") { it.trim() }
        .takeIf { it.isNotEmpty() }
        ?.let { artist = it }

    status = ComicInfoPublishingStatus.toSMangaValue(comicInfo.publishingStatus?.value)
}

// https://anansi-project.github.io/docs/comicinfo/schemas/v2.0
@Suppress("UNUSED")
@Serializable
data class ComicInfo(
    val title: Title? = null,
    val series: Series? = null,
    val number: Number? = null,
    val summary: Summary? = null,
    val writer: Writer? = null,
    val penciller: Penciller? = null,
    val inker: Inker? = null,
    val colorist: Colorist? = null,
    val letterer: Letterer? = null,
    val coverArtist: CoverArtist? = null,
    val translator: Translator? = null,
    val genre: Genre? = null,
    val tags: Tags? = null,
    val web: Web? = null,
    val year: Year? = null,
    val month: Month? = null,
    val day: Day? = null,
    val publishingStatus: PublishingStatusTachiyomi? = null,
    val categories: CategoriesTachiyomi? = null,
    val source: SourceAniyomi? = null,
) {
    val xmlSchema: String = "http://www.w3.org/2001/XMLSchema"
    val xmlSchemaInstance: String = "http://www.w3.org/2001/XMLSchema-instance"

    @Serializable
    data class Title(val value: String = "")

    @Serializable
    data class Series(val value: String = "")

    @Serializable
    data class Number(val value: String = "")

    @Serializable
    data class Summary(val value: String = "")

    @Serializable
    data class Writer(val value: String = "")

    @Serializable
    data class Penciller(val value: String = "")

    @Serializable
    data class Inker(val value: String = "")

    @Serializable
    data class Colorist(val value: String = "")

    @Serializable
    data class Letterer(val value: String = "")

    @Serializable
    data class CoverArtist(val value: String = "")

    @Serializable
    data class Translator(val value: String = "")

    @Serializable
    data class Genre(val value: String = "")

    @Serializable
    data class Tags(val value: String = "")

    @Serializable
    data class Web(val value: String = "")

    @Serializable
    data class Year(val value: Int = -1)

    @Serializable
    data class Month(val value: Int = -1)

    @Serializable
    data class Day(val value: Int = -1)

    @Serializable
    data class PublishingStatusTachiyomi(val value: String = "")

    @Serializable
    data class CategoriesTachiyomi(val value: String = "")

    @Serializable
    data class SourceAniyomi(val value: String = "")

    fun toXml(): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine(
            """<ComicInfo xmlns:xsd="$xmlSchema" xmlns:xsi="$xmlSchemaInstance" xmlns:ty="$xmlSchema" xmlns:ay="$xmlSchema">""",
        )
        fun tag(name: String, value: String?) {
            if (!value.isNullOrEmpty()) appendLine("  <$name>${escapeXml(value)}</$name>")
        }
        tag("Title", title?.value)
        tag("Series", series?.value)
        tag("Number", number?.value)
        tag("Summary", summary?.value)
        tag("Writer", writer?.value)
        tag("Penciller", penciller?.value)
        tag("Inker", inker?.value)
        tag("Colorist", colorist?.value)
        tag("Letterer", letterer?.value)
        tag("CoverArtist", coverArtist?.value)
        tag("Translator", translator?.value)
        tag("Genre", genre?.value)
        tag("Tags", tags?.value)
        tag("Web", web?.value)
        year?.let { if (it.value >= 0) tag("Year", it.value.toString()) }
        month?.let { if (it.value >= 0) tag("Month", it.value.toString()) }
        day?.let { if (it.value >= 0) tag("Day", it.value.toString()) }
        tag("ty:PublishingStatusTachiyomi", publishingStatus?.value)
        tag("ty:Categories", categories?.value)
        tag("ay:SourceAniyomi", source?.value)
        appendLine("</ComicInfo>")
    }

    companion object {
        fun parseXml(xmlBytes: ByteArray): ComicInfo? {
            fun parseWith(namespaceAware: Boolean): ComicInfo {
                val factory = DocumentBuilderFactory.newInstance().apply {
                    isNamespaceAware = namespaceAware
                    runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
                    runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                }
                val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
                val root = doc.documentElement ?: error("Missing ComicInfo root element")
                fun text(localName: String): String? {
                    val children = root.childNodes
                    for (i in 0 until children.length) {
                        val el = children.item(i) as? Element ?: continue
                        val nodeName = (el.localName ?: el.tagName).substringAfter(':')
                        if (nodeName.equals(localName, ignoreCase = true)) {
                            return el.textContent?.trim()?.takeIf { it.isNotEmpty() }
                        }
                    }
                    return null
                }
                return ComicInfo(
                    title = text("Title")?.let(::Title),
                    series = text("Series")?.let(::Series),
                    number = text("Number")?.let(::Number),
                    summary = text("Summary")?.let(::Summary),
                    writer = text("Writer")?.let(::Writer),
                    penciller = text("Penciller")?.let(::Penciller),
                    inker = text("Inker")?.let(::Inker),
                    colorist = text("Colorist")?.let(::Colorist),
                    letterer = text("Letterer")?.let(::Letterer),
                    coverArtist = text("CoverArtist")?.let(::CoverArtist),
                    translator = text("Translator")?.let(::Translator),
                    genre = text("Genre")?.let(::Genre),
                    tags = text("Tags")?.let(::Tags),
                    web = text("Web")?.let(::Web),
                    year = text("Year")?.toIntOrNull()?.let(::Year),
                    month = text("Month")?.toIntOrNull()?.let(::Month),
                    day = text("Day")?.toIntOrNull()?.let(::Day),
                    publishingStatus = text("PublishingStatusTachiyomi")?.let(::PublishingStatusTachiyomi),
                    categories = text("Categories")?.let(::CategoriesTachiyomi),
                    source = text("SourceAniyomi")?.let(::SourceAniyomi),
                )
            }
            return runCatching { parseWith(namespaceAware = true) }
                .recoverCatching { parseWith(namespaceAware = false) }
                .getOrNull()
        }

        fun parseXml(xmlText: String): ComicInfo? = parseXml(xmlText.toByteArray(Charsets.UTF_8))

        private fun escapeXml(input: String): String = input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}

enum class ComicInfoPublishingStatus(
    val comicInfoValue: String,
    val sMangaModelValue: Int,
) {
    ONGOING("Ongoing", SManga.ONGOING),
    COMPLETED("Completed", SManga.COMPLETED),
    LICENSED("Licensed", SManga.LICENSED),
    PUBLISHING_FINISHED("Publishing finished", SManga.PUBLISHING_FINISHED),
    CANCELLED("Cancelled", SManga.CANCELLED),
    ON_HIATUS("On hiatus", SManga.ON_HIATUS),
    UNKNOWN("Unknown", SManga.UNKNOWN),
    ;

    companion object {
        fun toComicInfoValue(value: Long): String =
            entries.firstOrNull { it.sMangaModelValue == value.toInt() }?.comicInfoValue
                ?: UNKNOWN.comicInfoValue

        fun toSMangaValue(value: String?): Int =
            entries.firstOrNull { it.comicInfoValue.equals(value, ignoreCase = true) }?.sMangaModelValue
                ?: UNKNOWN.sMangaModelValue
    }
}
