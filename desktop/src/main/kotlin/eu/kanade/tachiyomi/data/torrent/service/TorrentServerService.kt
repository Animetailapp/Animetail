package eu.kanade.tachiyomi.data.torrent.service

import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService

/**
 * Desktop bridge delegating TorrServer configuration and stream resolution to [TorrentStreamService].
 */
class TorrentServerService(
    val streamService: TorrentStreamService,
) {
    fun testConnection(config: TorrentServerConfig): Result<String> = streamService.testConnection(config)

    fun pushSettings(config: TorrentServerConfig): Result<Unit> = streamService.pushSettings(config)

    fun resolveToStreamUrl(config: TorrentServerConfig, magnetOrTorrentUrl: String): Result<String> =
        streamService.resolveToStreamUrl(config, magnetOrTorrentUrl)
}
