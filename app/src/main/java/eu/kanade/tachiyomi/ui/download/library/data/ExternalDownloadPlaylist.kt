package eu.kanade.tachiyomi.ui.download.library.data

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import eu.kanade.tachiyomi.ui.player.MX_PLAYER
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_FREE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_PRO
import eu.kanade.tachiyomi.ui.player.cast.DownloadedCastEpisode
import eu.kanade.tachiyomi.ui.player.externalEpisodeTitle
import eu.kanade.tachiyomi.ui.player.externalPlaybackPosition
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.tail.TLMR
import java.io.File

internal fun externalDownloadPlaylist(context: Context, videos: List<DownloadedCastEpisode>): Intent {
    val authority = "${context.packageName}.provider"
    val preferences = context.appGraph.playerPreferences
    val externalPlayer = preferences.externalPlayerPreference().get()
    val first = videos.first()
    val playlistTitle = if (videos.all { it.anime.id == first.anime.id }) {
        first.anime.title
    } else {
        context.stringResource(TLMR.strings.downloads_library_title)
    }
    val entries = videos.map { (anime, episode, video) ->
        val uri = video.videoUrl.toUri()
        val contentUri = if (uri.scheme == "content") {
            uri
        } else {
            FileProvider.getUriForFile(context, authority, File(requireNotNull(uri.path)))
        }
        ExternalPlaylistEntry(
            uri = contentUri.toString(),
            title = context.externalEpisodeTitle(anime, episode),
            durationSeconds = episode.totalSeconds.takeIf { it > 0 }?.div(1000),
        )
    }
    val uris = entries.map { it.uri.toUri() }

    if (externalPlayer in mxPlayers) {
        val position = externalPlaybackPosition(first.episode, preferences.preserveWatchingPosition().get())
        val native = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uris.first(), "video/*")
            component = ComponentName(externalPlayer, "$externalPlayer.ActivityScreen")
            putExtra(Intent.EXTRA_TITLE, entries.first().title)
            putExtra("title", entries.first().title)
            putExtra("position", position.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
            putExtra("video_list", uris.toTypedArray())
            putExtra("video_list.name", entries.map { it.title }.toTypedArray())
            putExtra("video_list_is_explicit", true)
            grantPlaylistAccess(playlistTitle, uris.first(), uris)
        }
        if (native.resolveActivity(context.packageManager) != null) return native
    }

    val playlist = FileProvider.getUriForFile(context, authority, writePlaylistFile(context, playlistTitle, entries))
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(playlist, "application/vnd.apple.mpegurl")
        putExtra(Intent.EXTRA_TITLE, playlistTitle)
        putExtra("title", playlistTitle)
        grantPlaylistAccess(playlistTitle, playlist, uris)
        if (externalPlayer.isNotEmpty()) {
            setPackage(externalPlayer)
            if (resolveActivity(context.packageManager) == null) {
                setDataAndType(playlist, "audio/x-mpegurl")
            }
            if (resolveActivity(context.packageManager) == null) {
                setPackage(null)
                setDataAndType(playlist, "application/vnd.apple.mpegurl")
            }
        }
    }
}

/**
 * Writes the playlist that the external player opens, replacing the previous one: it names the episodes, and an entry
 * made secret later must not stay named in a stored file.
 */
private fun writePlaylistFile(context: Context, title: String, entries: List<ExternalPlaylistEntry>): File {
    val folder = File(context.cacheDir, "download_playlists").apply { mkdirs() }
    folder.listFiles()?.forEach(File::delete)
    val file = File.createTempFile("downloads-", ".m3u8", folder)
    file.bufferedWriter().use { it.writeDownloadPlaylist(title, entries) }
    return file
}

private fun Intent.grantPlaylistAccess(title: String, dataUri: Uri, media: List<Uri>) {
    clipData = ClipData.newRawUri(title, dataUri).apply {
        media.distinct().filterNot { it == dataUri }.forEach { addItem(ClipData.Item(it)) }
    }
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

private val mxPlayers = setOf(MX_PLAYER, MX_PLAYER_FREE, MX_PLAYER_PRO)

internal data class ExternalPlaylistEntry(val uri: String, val title: String, val durationSeconds: Long?)

internal fun Appendable.writeDownloadPlaylist(title: String, entries: List<ExternalPlaylistEntry>) {
    appendLine("#EXTM3U")
    appendLine("#PLAYLIST:${title.playlistLine()}")
    for (entry in entries) {
        appendLine("#EXTINF:${entry.durationSeconds ?: -1},${entry.title.playlistLine()}")
        appendLine(entry.uri)
    }
}

private fun String.playlistLine(): String = replace('\r', ' ').replace('\n', ' ')
