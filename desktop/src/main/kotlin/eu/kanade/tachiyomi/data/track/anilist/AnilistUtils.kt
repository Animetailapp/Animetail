package eu.kanade.tachiyomi.data.track.anilist

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

object AnilistUtils {
    fun parseFuzzyDateToEpochMillis(year: Int?, month: Int?, day: Int?): Long {
        if (year == null || month == null || day == null || year <= 0 || month !in 1..12 || day !in 1..31) {
            return 0L
        }
        return runCatching {
            LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(0L)
    }

    fun epochMillisToFuzzyDate(millis: Long): Triple<Int, Int, Int>? {
        if (millis <= 0L) return null
        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
        return Triple(date.year, date.monthValue, date.dayOfMonth)
    }

    fun mediaListStatusToLocal(raw: String?): Long = when (raw?.uppercase()) {
        "CURRENT" -> 1L
        "REPEATING" -> 2L
        "PLANNING" -> 3L
        "PAUSED" -> 4L
        "COMPLETED" -> 5L
        "DROPPED" -> 6L
        else -> 7L
    }

    fun localStatusToMediaListStatus(status: Long): String = when (status) {
        1L, 11L -> "CURRENT"
        2L, 17L -> "REPEATING"
        3L, 16L -> "PLANNING"
        4L -> "PAUSED"
        5L -> "COMPLETED"
        6L -> "DROPPED"
        else -> "PLANNING"
    }
}
