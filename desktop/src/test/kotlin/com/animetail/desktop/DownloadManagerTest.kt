package com.animetail.desktop

import com.animetail.desktop.download.sanitizeFileName
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test

class DownloadManagerTest {

    @Test
    fun `sanitizeFileName strips forbidden characters and trailing dots`() {
        val cleaned = sanitizeFileName("Ep 01: What/If? <Special> *Test*...")
        cleaned shouldNotContain ":"
        cleaned shouldNotContain "/"
        cleaned shouldNotContain "?"
        cleaned shouldNotContain "<"
        cleaned shouldNotContain ">"
        cleaned shouldNotContain "*"
        cleaned.endsWith(".") shouldBe false
        cleaned.startsWith("Ep 01") shouldBe true
    }
}
