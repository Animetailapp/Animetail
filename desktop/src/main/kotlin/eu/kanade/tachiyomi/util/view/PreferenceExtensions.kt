@file:Suppress("PackageDirectoryMismatch")

package androidx.preference

import tachiyomi.core.common.preference.Preference

fun <T> Preference<T>.toggle(transform: (T) -> T): T {
    val next = transform(get())
    set(next)
    return next
}

fun Preference<Boolean>.flip(): Boolean {
    val next = !get()
    set(next)
    return next
}
