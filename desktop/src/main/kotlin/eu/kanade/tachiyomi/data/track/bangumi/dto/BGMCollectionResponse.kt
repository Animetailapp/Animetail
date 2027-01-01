package eu.kanade.tachiyomi.data.track.bangumi.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BGMCollectionResponse(
    val rate: Int? = null,
    val type: Int? = null,
    @SerialName("ep_status")
    val epStatus: Int? = 0,
    @SerialName("vol_status")
    val volStatus: Int? = 0,
    val private: Boolean = false,
    val subject: BGMSlimSubject? = null,
) {
    fun getStatus(): Long = when (type) {
        1 -> 3L

        // PLAN_TO_READ
        2 -> 5L

        // COMPLETED
        3 -> 1L

        // READING
        4 -> 4L

        // ON_HOLD
        5 -> 6L

        // DROPPED
        else -> 7L // OTHER
    }
}

@Serializable
data class BGMSlimSubject(
    val volumes: Int? = null,
    val eps: Int? = null,
)
