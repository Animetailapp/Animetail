package com.animetail.desktop

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.network.DataSaverKind
import com.animetail.desktop.network.DataSaverService
import com.animetail.desktop.network.LibraryCsvExporter
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DataSaverAndCsvTest {

    @Test
    fun `data saver transforms urls for wsrv and bandwidth hero`() {
        val service = DataSaverService(OkHttpClient())
        val original = "https://cdn.example.com/page1.png"

        service.transformUrl(original, DataSaverKind.NONE) shouldBe original

        val wsrv = service.transformUrl(original, DataSaverKind.WSRV_NL, quality = 70)
        wsrv shouldContain "https://wsrv.nl/"
        wsrv shouldContain "q=70"

        val bh = service.transformUrl(
            original,
            DataSaverKind.BANDWIDTH_HERO,
            serverUrl = "https://bh.example.com",
            quality = 60,
            grayscale = true,
        )
        bh shouldContain "https://bh.example.com/"
        bh shouldContain "l=60"
        bh shouldContain "bw=1"
    }

    @Test
    fun `csv exporter writes valid escaped rows`(@TempDir tempDir: File) {
        val out = File(tempDir, "library.csv")
        val entries = listOf(
            MediaEntry(
                id = 1,
                mediaType = MediaType.ANIME,
                sourceId = 1,
                url = "/a",
                title = "Attack on Titan, \"Final\"",
                author = "Isayama",
                genres = listOf("Action", "Drama"),
                totalCount = 10,
                unreadOrUnseenCount = 2,
            ),
        )
        val count = LibraryCsvExporter.exportCsv(entries, out) { "TestSource" }
        count shouldBe 1
        val text = out.readText(Charsets.UTF_8)
        text shouldContain "Title,Type,Source,Status"
        text shouldContain "\"Attack on Titan, \"\"Final\"\"\""
        text shouldContain "TestSource"
    }
}
