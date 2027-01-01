package eu.kanade.tachiyomi.data.track

import com.animetail.desktop.data.TrackerIds

enum class TrackStatus(val int: Long, val labelKey: String) {
    READING(1, "reading"),
    WATCHING(11, "watching"),
    REPEATING(2, "repeating"),
    REWATCHING(17, "repeating_anime"),
    PLAN_TO_READ(3, "plan_to_read"),
    PLAN_TO_WATCH(16, "plan_to_watch"),
    PAUSED(4, "on_hold"),
    COMPLETED(5, "completed"),
    DROPPED(6, "dropped"),
    OTHER(7, "not_tracked"),
    ;

    companion object {
        fun parseTrackerStatus(tracker: Long, statusLong: Long): TrackStatus? {
            return when (tracker) {
                TrackerIds.MY_ANIME_LIST -> when (statusLong) {
                    1L -> READING
                    2L -> COMPLETED
                    3L -> PAUSED
                    4L -> DROPPED
                    6L -> PLAN_TO_READ
                    7L -> REPEATING
                    11L -> WATCHING
                    16L -> PLAN_TO_WATCH
                    17L -> REWATCHING
                    else -> null
                }

                TrackerIds.ANILIST -> when (statusLong) {
                    1L -> READING
                    2L -> REPEATING
                    3L -> PLAN_TO_READ
                    4L -> PAUSED
                    5L -> COMPLETED
                    6L -> DROPPED
                    11L -> WATCHING
                    16L -> PLAN_TO_WATCH
                    17L -> REWATCHING
                    else -> null
                }

                TrackerIds.KITSU,
                TrackerIds.SHIKIMORI,
                TrackerIds.BANGUMI,
                TrackerIds.MANGA_UPDATES,
                TrackerIds.SIMKL,
                TrackerIds.TRAKT,
                TrackerIds.TMDB,
                TrackerIds.KOMGA,
                TrackerIds.KAVITA,
                TrackerIds.SUWAYOMI,
                TrackerIds.JELLYFIN,
                -> entries.firstOrNull { it.int == statusLong }

                else -> null
            }
        }
    }
}
