package eu.kanade.tachiyomi.data.notification

import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Modifier

class NotificationsTest {

    private val notificationIds: Map<String, Int> = Notifications::class.java.declaredFields
        .filter {
            it.name.startsWith("ID_") && it.type == Int::class.javaPrimitiveType &&
                Modifier.isStatic(it.modifiers)
        }
        .associate { field -> field.name to field.getInt(null) }

    @Test
    fun `anime and manga skipped entries use different ids`() {
        assertNotEquals(
            Notifications.ID_ANIME_LIBRARY_SKIPPED,
            Notifications.ID_MANGA_LIBRARY_SKIPPED,
        )
    }

    @Test
    fun `notification ids are unique`() {
        assertTrue(notificationIds.size > 2)
        val duplicates = notificationIds.entries
            .groupBy({ it.value }, { it.key })
            .filterValues { it.size > 1 }
        assertTrue(duplicates.isEmpty(), "Colliding notification ids: $duplicates")
    }
}
