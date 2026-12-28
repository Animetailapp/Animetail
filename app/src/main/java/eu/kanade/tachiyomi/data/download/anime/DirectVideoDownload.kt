package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Video
import java.io.File
import java.io.FileOutputStream

/**
 * Whether [video] can be saved as the file its host serves: an MP4 with everything in it, so there is
 * nothing for FFmpeg to merge, pick or change.
 */
internal fun canSaveDirectly(video: Video, probe: SourceProbe): Boolean =
    probe.isMp4 &&
        video.subtitleTracks.isEmpty() &&
        video.audioTracks.isEmpty() &&
        video.ffmpegStreamArgs.isEmpty() &&
        video.ffmpegVideoArgs.isEmpty()

/**
 * Downloads the file at [url], of [size] bytes, into [file]. It goes on from what [file] already holds,
 * and leaves there what it got when it is interrupted.
 *
 * @param onProgress called with the bytes in [file], first with those it already held.
 */
internal fun DownloadStreamRelay.downloadFile(url: String, size: Long, file: File, onProgress: (Long) -> Unit) {
    if (file.length() > size) file.delete()
    var written = file.length()
    onProgress(written)
    if (written == size) return
    FileOutputStream(file, true).use { output ->
        openFile(url, written, size).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 8)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                output.write(buffer, 0, count)
                written += count
                onProgress(written)
            }
        }
    }
    if (written != size) throw IncompleteVideoException("Downloaded $written of $size bytes")
}
