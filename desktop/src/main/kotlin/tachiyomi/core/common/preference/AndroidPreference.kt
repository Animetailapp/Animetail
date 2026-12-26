package tachiyomi.core.common.preference

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Pure-JVM implementation of AndroidPreference backed by [AndroidPreferenceStore]'s JSON store.
 */
class AndroidPreference<T>(
    private val store: AndroidPreferenceStore,
    private val key: String,
    private val defaultValue: T,
    private val reader: (key: String, defaultValue: T) -> T,
    private val writer: (key: String, value: T) -> Unit,
) : Preference<T> {

    override fun key(): String = key

    override fun get(): T = reader(key, defaultValue)

    override fun set(value: T) {
        writer(key, value)
    }

    override fun isSet(): Boolean = store.contains(key)

    override fun delete() {
        store.remove(key)
    }

    override fun defaultValue(): T = defaultValue

    override fun changes(): Flow<T> = store.versionFlow()
        .map { get() }
        .distinctUntilChanged()
        .conflate()

    override fun stateIn(scope: CoroutineScope): StateFlow<T> =
        changes().stateIn(scope, SharingStarted.Eagerly, get())
}
