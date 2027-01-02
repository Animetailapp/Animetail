package eu.kanade.tachiyomi.data.watchparty.open

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.runningReduce
import kotlin.time.Duration

/** @param isSearching whether those that exist may still be missing. New ones keep showing up afterwards. */
data class RoomSearch<T>(val rooms: List<T> = emptyList(), val isSearching: Boolean = true)

/** For rooms that show up by themselves, without anything to tell that there are no more. */
internal fun <T> Flow<List<T>>.searchingFor(time: Duration): Flow<RoomSearch<T>> {
    val isSearching = flow {
        emit(true)
        delay(time)
        emit(false)
    }
    return combine(isSearching) { rooms, searching -> RoomSearch(rooms, searching) }
}

/**
 * Starts [search] again with each value, keeping the rooms already found until it ends. Otherwise they would disappear
 * for a moment each time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> Flow<*>.searchingAgain(id: (T) -> String, search: () -> Flow<RoomSearch<T>>): Flow<RoomSearch<T>> =
    flatMapLatest { search() }.runningReduce { shown, found ->
        if (found.isSearching) found.copy(rooms = (found.rooms + shown.rooms).distinctBy(id)) else found
    }
