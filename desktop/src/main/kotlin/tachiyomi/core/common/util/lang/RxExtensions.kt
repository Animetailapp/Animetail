package tachiyomi.core.common.util.lang

import kotlinx.coroutines.suspendCancellableCoroutine
import rx.Observable
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Observable<T>.awaitSingle(): T = suspendCancellableCoroutine { cont ->
    val sub = single().subscribe(
        { value ->
            if (cont.isActive) cont.resume(value)
        },
        { error ->
            if (cont.isActive) cont.resumeWithException(error)
        },
    )
    cont.invokeOnCancellation { sub.unsubscribe() }
}
