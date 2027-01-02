package eu.kanade.tachiyomi.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LocalFileRegistryTest {

    private val registry = LocalFileRegistry()

    @Test
    fun `serves only registered files`() {
        val token = registry.register("file:///data/covers/cover", "image/png")

        assertEquals(LocalFileRegistry.Entry("file:///data/covers/cover", "image/png"), registry.find(token))
        assertNull(registry.find("file:///data/data/app/databases/app.db"))
        assertNull(registry.find("0".repeat(32)))
    }

    @Test
    fun `registering a file again keeps its token`() {
        val first = registry.register("content://downloads/ep1")

        assertEquals(first, registry.register("content://downloads/ep1"))
    }

    @Test
    fun `files get different unguessable tokens`() {
        val first = registry.register("content://downloads/ep1")
        val second = registry.register("content://downloads/ep2")

        assertNotEquals(first, second)
        assertEquals(32, first.length)
    }
}
