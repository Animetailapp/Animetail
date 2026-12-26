package tachiyomi.data.release

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.release.model.Release
import tachiyomi.domain.release.service.ReleaseService

class ReleaseServiceImpl(
    private val networkService: NetworkHelper,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ReleaseService {

    override suspend fun latest(arguments: GetApplicationRelease.Arguments): Release? {
        val release = networkService.client
            .newCall(GET("https://api.github.com/repos/${arguments.repository}/releases/latest"))
            .awaitSuccess()
            .parseAs<GithubRelease>(json)
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        val ext = when {
            "win" in osName -> listOf(".msi", ".exe", ".zip")
            "mac" in osName -> listOf(".dmg", ".pkg", ".zip")
            else -> listOf(".AppImage", ".deb", ".rpm", ".tar.gz")
        }
        val downloadLink = release.assets.firstOrNull { a -> ext.any { a.name.endsWith(it, true) } }?.downloadLink
            ?: release.assets.firstOrNull()?.downloadLink
            ?: return null
        return Release(
            version = release.version,
            info = release.info.replace(gitHubUsernameMentionRegex) { mention ->
                "[${mention.value}](https://github.com/${mention.value.substring(1)})"
            },
            releaseLink = release.releaseLink,
            downloadLink = downloadLink,
        )
    }

    companion object {
        private val gitHubUsernameMentionRegex =
            """\B@([a-z0-9](?:-(?=[a-z0-9])|[a-z0-9]){0,38}(?<=[a-z0-9]))""".toRegex(RegexOption.IGNORE_CASE)
    }
}
