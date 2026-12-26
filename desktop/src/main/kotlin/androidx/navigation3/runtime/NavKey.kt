package androidx.navigation3.runtime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList

/**
 * Pure-CMP replacement for AndroidX Navigation 3 `NavKey`.
 */
interface NavKey

interface NavMetadataKey<T>

class NavMetadata internal constructor(private val map: Map<NavMetadataKey<*>, Any?>) {
    operator fun <T> get(key: NavMetadataKey<T>): T? {
        @Suppress("UNCHECKED_CAST")
        return map[key] as? T
    }

    operator fun contains(key: NavMetadataKey<*>): Boolean = key in map

    companion object {
        val Empty: NavMetadata = NavMetadata(emptyMap())
    }
}

class NavMetadataBuilder internal constructor() {
    private val map = mutableMapOf<NavMetadataKey<*>, Any?>()

    fun <T> put(key: NavMetadataKey<T>, value: T) {
        map[key] = value
    }

    internal fun build(): NavMetadata = NavMetadata(map.toMap())
}

fun metadata(builder: NavMetadataBuilder.() -> Unit): NavMetadata {
    return NavMetadataBuilder().apply(builder).build()
}

open class NavEntry<T : Any>(
    val key: T,
    val contentKey: Any = key,
    val metadata: NavMetadata = NavMetadata.Empty,
    private val content: @Composable (T) -> Unit,
) {
    @Composable
    fun Content() {
        content(key)
    }
}

fun interface NavEntryDecorator<T : Any> {
    @Composable
    fun Decorate(entry: NavEntry<T>)
}

typealias NavBackStack<T> = SnapshotStateList<T>

@Composable
fun rememberNavBackStack(root: NavKey): NavBackStack<NavKey> {
    return remember(root) { mutableStateListOf(root) }
}
