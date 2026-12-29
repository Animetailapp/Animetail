package eu.kanade.tachiyomi.data.export

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import java.io.File

data class ExportOptions(
    val includeTitle: Boolean = true,
    val includeAuthor: Boolean = true,
    val includeArtist: Boolean = true,
    val mediaType: MediaType? = null,
)

class LibraryExporter(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    fun exportCsv(target: File, options: ExportOptions = ExportOptions()): Int {
        val entries = sqlDelight.getLibraryEntries(options.mediaType, extrasStore)
            .sortedBy { it.effectiveTitle.lowercase() }
        val headers = buildList {
            add("media_type")
            if (options.includeTitle) add("title")
            if (options.includeAuthor) add("author")
            if (options.includeArtist) add("artist")
        }
        target.parentFile?.mkdirs()
        target.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine(headers.joinToString(","))
            entries.forEach { entry ->
                val row = buildList {
                    add(csvCell(entry.mediaType.name))
                    if (options.includeTitle) add(csvCell(entry.effectiveTitle))
                    if (options.includeAuthor) add(csvCell(entry.effectiveAuthor.orEmpty()))
                    if (options.includeArtist) add(csvCell(entry.effectiveArtist.orEmpty()))
                }
                writer.appendLine(row.joinToString(","))
            }
        }
        return entries.size
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"$escaped\""
        } else {
            escaped
        }
    }
}
