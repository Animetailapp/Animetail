package eu.kanade.tachiyomi.data.track.mangabaka.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MangaBakaListEntry(
    val id: Long = 0L,
    val state: String = "",
    @SerialName("progress_chapter")
    val progressChapter: Double? = null,
    val rating: Double? = null,
    @SerialName("start_date")
    val startDate: String? = null,
    @SerialName("finish_date")
    val finishDate: String? = null,
    val private: Boolean = false,
)
