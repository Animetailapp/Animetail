package com.animetail.desktop

import com.animetail.desktop.player.EmbeddedMpvEngine
import com.animetail.desktop.player.LibMpvLoader
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import org.junit.jupiter.api.Test

class LibMpvTest {

    @Test
    fun `loads bundled libmpv and runs headless engine commands`() {
        val loaded = LibMpvLoader.load().getOrThrow()
        loaded.version.shouldNotBeBlank()
        loaded.source.shouldNotBeBlank()

        val engine = EmbeddedMpvEngine()
        try {
            engine.initialize(wid = null, headless = true).getOrThrow()
            engine.isInitialized shouldBe true
            engine.getStringProperty("mpv-version").orEmpty().shouldNotBeBlank()

            engine.setVolume(65)
            engine.setSpeed(1.5)

            val snap = engine.pollState()
            snap.ready shouldBe true
            snap.volume shouldBe 65
            snap.speed shouldBe 1.5
        } finally {
            val start = System.currentTimeMillis()
            engine.destroy()
            val elapsedMs = System.currentTimeMillis() - start
            engine.isInitialized shouldBe false
            (elapsedMs < 2000L) shouldBe true
        }
    }
}
