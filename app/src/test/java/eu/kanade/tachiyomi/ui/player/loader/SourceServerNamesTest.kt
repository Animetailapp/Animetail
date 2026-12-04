package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SourceServerNamesTest {

    @TempDir
    lateinit var dir: File

    private val file get() = File(dir, "source_server_names.json")

    private fun hosters(vararg names: String) = names.map {
        Hoster(hosterUrl = "https://$it.example/e/1", hosterName = it)
    }

    @Test
    fun `names are kept across restarts without repeating a server`() {
        SourceServerNames(file).apply {
            record(1, hosters("SUB Voe", "SUB Mega"))
            record(1, hosters("sub voe", "DUB Voe"))
            record(2, hosters("Filemoon"))
        }

        val restarted = SourceServerNames(file)

        assertEquals(listOf("SUB Voe", "SUB Mega", "DUB Voe"), restarted.names(1))
        assertEquals(listOf("Filemoon"), restarted.names(2))
    }

    @Test
    fun `clearing a source keeps the names of the others`() {
        val names = SourceServerNames(file).apply {
            record(1, hosters("SUB Voe"))
            record(2, hosters("Filemoon"))
        }

        names.clearSource(1)

        assertEquals(emptyList<String>(), SourceServerNames(file).names(1))
        assertEquals(listOf("Filemoon"), SourceServerNames(file).names(2))
    }
}
