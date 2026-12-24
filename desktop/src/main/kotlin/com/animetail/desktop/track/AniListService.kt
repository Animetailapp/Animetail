package com.animetail.desktop.track

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class AniListMediaItem(
    val id: Long,
    val title: String,
    val coverUrl: String?,
    val bannerUrl: String?,
    val description: String?,
    val genres: List<String>,
    val averageScore: Int?,
    val episodesOrChapters: Int?,
    val status: String?,
    val mediaType: MediaType,
    val siteUrl: String,
)

data class RelatedMediaItem(
    val id: Long,
    val title: String,
    val coverUrl: String?,
    val relationLabel: String,
    val mediaType: MediaType,
)

class AniListService(private val client: OkHttpClient) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun authUrl(): String =
        "https://anilist.co/api/v2/oauth/authorize?client_id=$CLIENT_ID&response_type=token"

    suspend fun fetchTrending(mediaType: MediaType, perPage: Int = 18): List<AniListMediaItem> =
        queryMediaPage(
            type = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA",
            sort = "TRENDING_DESC",
            search = null,
            perPage = perPage,
            mediaType = mediaType,
        )

    suspend fun fetchPopular(mediaType: MediaType, perPage: Int = 18): List<AniListMediaItem> =
        queryMediaPage(
            type = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA",
            sort = "POPULARITY_DESC",
            search = null,
            perPage = perPage,
            mediaType = mediaType,
        )

    suspend fun searchMedia(mediaType: MediaType, query: String, perPage: Int = 15): List<AniListMediaItem> =
        queryMediaPage(
            type = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA",
            sort = "POPULARITY_DESC",
            search = query,
            perPage = perPage,
            mediaType = mediaType,
        )

    private suspend fun queryMediaPage(
        type: String,
        sort: String,
        search: String?,
        perPage: Int,
        mediaType: MediaType,
    ): List<AniListMediaItem> = withContext(Dispatchers.IO) {
        val gql = if (search.isNullOrBlank()) {
            """
            query (${'$'}type: MediaType, ${'$'}sort: [MediaSort], ${'$'}perPage: Int) {
              Page(page: 1, perPage: ${'$'}perPage) {
                media(type: ${'$'}type, sort: ${'$'}sort, isAdult: false) {
                  id
                  title { userPreferred romaji english }
                  coverImage { extraLarge large }
                  bannerImage
                  description(asHtml: false)
                  genres
                  averageScore
                  episodes
                  chapters
                  status
                  siteUrl
                }
              }
            }
            """.trimIndent()
        } else {
            """
            query (${'$'}type: MediaType, ${'$'}sort: [MediaSort], ${'$'}search: String, ${'$'}perPage: Int) {
              Page(page: 1, perPage: ${'$'}perPage) {
                media(type: ${'$'}type, sort: ${'$'}sort, search: ${'$'}search, isAdult: false) {
                  id
                  title { userPreferred romaji english }
                  coverImage { extraLarge large }
                  bannerImage
                  description(asHtml: false)
                  genres
                  averageScore
                  episodes
                  chapters
                  status
                  siteUrl
                }
              }
            }
            """.trimIndent()
        }
        val variables = JSONObject()
            .put("type", type)
            .put("sort", JSONArray().put(sort))
            .put("perPage", perPage)
        if (!search.isNullOrBlank()) variables.put("search", search)

        val root = executeGraphQl(gql, variables, token = null)
        val media = root.optJSONObject("data")
            ?.optJSONObject("Page")
            ?.optJSONArray("media") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until media.length()) {
                val m = media.optJSONObject(i) ?: continue
                val titleObj = m.optJSONObject("title")
                val title = titleObj?.optString("userPreferred")
                    ?.ifBlank { titleObj.optString("english") }
                    ?.ifBlank { titleObj.optString("romaji") }
                    .orEmpty()
                val coverObj = m.optJSONObject("coverImage")
                val coverUrl = coverObj?.optString("extraLarge")
                    ?.ifBlank { coverObj.optString("large") }
                    ?.ifBlank { null }
                val genresArr = m.optJSONArray("genres")
                val genres = buildList {
                    if (genresArr != null) {
                        for (g in 0 until genresArr.length()) {
                            genresArr.optString(g).takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }
                val cleanDesc = m.optString("description")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#039;", "'")
                    .trim()
                    .ifBlank { null }

                add(
                    AniListMediaItem(
                        id = m.getLong("id"),
                        title = title,
                        coverUrl = coverUrl,
                        bannerUrl = m.optString("bannerImage").ifBlank { null },
                        description = cleanDesc,
                        genres = genres,
                        averageScore = if (m.isNull("averageScore")) null else m.optInt("averageScore"),
                        episodesOrChapters = if (mediaType == MediaType.ANIME) {
                            if (m.isNull("episodes")) null else m.optInt("episodes")
                        } else {
                            if (m.isNull("chapters")) null else m.optInt("chapters")
                        },
                        status = m.optString("status").ifBlank { null },
                        mediaType = mediaType,
                        siteUrl = m.optString("siteUrl").ifBlank { "https://anilist.co" },
                    ),
                )
            }
        }
    }

    suspend fun fetchCurrentUser(token: String): String = withContext(Dispatchers.IO) {
        val gql = "query { Viewer { id name } }"
        val root = executeGraphQl(gql, JSONObject(), token)
        val viewer = root.optJSONObject("data")?.optJSONObject("Viewer")
            ?: error(LocaleManager.trOrDefault("desktop_err_anilist_token", "Invalid or expired AniList token"))
        viewer.getString("name")
    }

    private val relationsCache = mutableMapOf<String, List<RelatedMediaItem>>()

    suspend fun fetchRelations(title: String, mediaType: MediaType): List<RelatedMediaItem> =
        withContext(Dispatchers.IO) {
            val clean = title.trim()
            if (clean.isEmpty()) return@withContext emptyList()
            val cacheKey = "${mediaType.name}:${clean.lowercase()}"
            relationsCache[cacheKey]?.let { return@withContext it }

            val gql = """
                query (${'$'}search: String, ${'$'}type: MediaType) {
                  Media(search: ${'$'}search, type: ${'$'}type) {
                    relations {
                      edges {
                        relationType(version: 2)
                        node {
                          id
                          type
                          title { romaji english }
                          coverImage { large }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()
            val vars = JSONObject()
                .put("search", clean)
                .put("type", if (mediaType == MediaType.ANIME) "ANIME" else "MANGA")
            val items = runCatching {
                val root = executeGraphQl(gql, vars, null)
                val edges = root.optJSONObject("data")
                    ?.optJSONObject("Media")
                    ?.optJSONObject("relations")
                    ?.optJSONArray("edges")
                    ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until edges.length()) {
                        val edge = edges.optJSONObject(i) ?: continue
                        val node = edge.optJSONObject("node") ?: continue
                        val relRaw = edge.optString("relationType")
                        val titleObj = node.optJSONObject("title")
                        val relTitle = titleObj?.optString("english").takeIf { !it.isNullOrBlank() }
                            ?: titleObj?.optString("romaji").orEmpty()
                        if (relTitle.isBlank()) continue
                        val nodeType = if (node.optString("type") == "MANGA") MediaType.MANGA else MediaType.ANIME
                        add(
                            RelatedMediaItem(
                                id = node.optLong("id"),
                                title = relTitle,
                                coverUrl = node.optJSONObject("coverImage")?.optString("large"),
                                relationLabel = formatRelationLabel(relRaw),
                                mediaType = nodeType,
                            ),
                        )
                    }
                }.distinctBy { it.id }.take(16)
            }.getOrDefault(emptyList())
            relationsCache[cacheKey] = items
            items
        }

    private fun formatRelationLabel(raw: String): String = when (raw.uppercase()) {
        "SEQUEL" -> LocaleManager.trOrDefault("desktop_rel_sequel", "Sequel")
        "PREQUEL" -> LocaleManager.trOrDefault("desktop_rel_prequel", "Prequel")
        "SIDE_STORY" -> LocaleManager.trOrDefault("desktop_rel_side_story", "Side story")
        "SPIN_OFF" -> "Spin-off"
        "ALTERNATIVE" -> LocaleManager.trOrDefault("desktop_rel_alternative", "Alternative")
        "ADAPTATION" -> LocaleManager.trOrDefault("desktop_rel_adaptation", "Adaptation")
        "PARENT" -> "Parent"
        "SUMMARY" -> LocaleManager.trOrDefault("desktop_rel_summary", "Summary")
        "OTHER" -> LocaleManager.trOrDefault("desktop_rel_other", "Related")
        "CHARACTER" -> LocaleManager.trOrDefault("desktop_rel_character", "Characters")
        else -> raw.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    suspend fun syncProgress(
        token: String,
        mediaId: Long,
        progress: Int,
        status: String = "CURRENT",
        score: Double? = null,
    ): Long = withContext(Dispatchers.IO) {
        val gql = """
            mutation (${'$'}mediaId: Int, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Float) {
              SaveMediaListEntry(mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score) {
                id
                progress
              }
            }
        """.trimIndent()
        val vars = JSONObject()
            .put("mediaId", mediaId.toInt())
            .put("progress", progress.coerceAtLeast(0))
            .put("status", status)
        if (score != null && score > 0) vars.put("score", score)

        val root = executeGraphQl(gql, vars, token)
        root.optJSONObject("data")?.optJSONObject("SaveMediaListEntry")?.optLong("id")
            ?: error(LocaleManager.trOrDefault("desktop_err_anilist_update", "Could not update AniList"))
    }

    private fun executeGraphQl(query: String, variables: JSONObject, token: String?): JSONObject {
        val payload = JSONObject()
            .put("query", query)
            .put("variables", variables)
            .toString()
        val reqBuilder = Request.Builder()
            .url(ENDPOINT)
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                error("AniList HTTP ${resp.code}: $text")
            }
            val obj = JSONObject(text)
            if (obj.has("errors")) {
                val msg = obj.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
                    ?: LocaleManager.trOrDefault("desktop_err_graphql", "GraphQL Error")
                error("AniList: $msg")
            }
            return obj
        }
    }

    companion object {
        const val CLIENT_ID = "18376"
        private const val ENDPOINT = "https://graphql.anilist.co/"
    }
}
