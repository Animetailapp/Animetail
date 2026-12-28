package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.POST
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 1:1 desktop port of Android's `AniSkipApi`.
 */
class AniSkipApi(
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val client: OkHttpClient = OkHttpClient(),
) {
    fun getResult(malId: Int, episodeNumber: Int, episodeLength: Long): List<TimeStamp>? {
        val url =
            "https://api.aniskip.com/v2/skip-times/$malId/$episodeNumber?types[]=ed" +
                "&types[]=mixed-ed&types[]=mixed-op&types[]=op&types[]=recap&episodeLength=$episodeLength"
        return runCatching {
            client.newCall(GET(url)).execute().use { response ->
                val body = response.body.string()
                val res = json.decodeFromString<AniSkipResponse>(body)
                if (res.found) {
                    res.results?.map {
                        TimeStamp(
                            start = it.interval.startTime,
                            end = it.interval.endTime,
                            name = it.skipType.getString(),
                            type = it.skipType.toChapterType(),
                        )
                    }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    fun getMalIdFromAL(id: Long): Long {
        val query = """
            query {
                Media(id:$id) { idMal }
            }
        """.trimIndent()
        val body = buildJsonObject { put("query", query) }.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        return runCatching {
            client.newCall(POST("https://graphql.anilist.co", body = body)).execute().use { response ->
                response.body.string()
                    .substringAfter("\"idMal\":")
                    .substringBefore("}")
                    .substringBefore(",")
                    .trim()
                    .toLongOrNull() ?: 0L
            }
        }.getOrDefault(0L)
    }

    fun missingDownloadSegments(
        segments: List<EpisodeSegment>,
        existingTypes: Set<ChapterType>,
        fileSize: Long,
    ): List<TimeStamp> = DownloadSegmentStamps.missingStamps(segments, existingTypes, fileSize)

    fun createChapterUtils(): ChapterUtils = ChapterUtils()

    fun createSkipPlanner(): ChapterSkipPlanner = ChapterSkipPlanner()

    fun createEarlyEndDetector(
        maxJumpSeconds: Float = 30f,
        endMarginSeconds: Float = 60f,
    ): PlaybackEarlyEndDetector = PlaybackEarlyEndDetector(
        maxJumpSeconds = maxJumpSeconds,
        endMarginSeconds = endMarginSeconds,
    )
}

@Serializable
data class AniSkipResponse(
    val found: Boolean,
    val results: List<Stamp>? = null,
)

@Serializable
data class Stamp(
    val interval: AniSkipInterval,
    val skipType: SkipType,
)

@Serializable
enum class SkipType {
    @SerialName("op")
    OP,

    @SerialName("ed")
    ED,

    @SerialName("recap")
    RECAP,

    @SerialName("mixed-op")
    MIXED_OP,

    @SerialName("mixed-ed")
    MIXED_ED,
    ;

    fun getString(): String = when (this) {
        OP -> "Opening"
        ED -> "Ending"
        RECAP -> "Recap"
        MIXED_OP -> "Mixed-op"
        MIXED_ED -> "Mixed-ed"
    }

    fun toChapterType(): ChapterType = when (this) {
        OP -> ChapterType.Opening
        ED -> ChapterType.Ending
        RECAP -> ChapterType.Recap
        MIXED_OP -> ChapterType.MixedOp
        MIXED_ED -> ChapterType.Ending
    }
}

@Serializable
data class AniSkipInterval(
    val startTime: Double,
    val endTime: Double,
)
