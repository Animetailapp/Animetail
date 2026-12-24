package com.animetail.desktop.player

import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.SocketChannel
import java.util.UUID

enum class PlayerKind {
    MPV,
    VLC,
    SYSTEM,
    NONE,
}

data class DetectedPlayer(
    val kind: PlayerKind,
    val executable: String?,
)

data class PlaybackSessionState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val episodeId: Long = 0,
    val positionSeconds: Long = 0,
    val durationSeconds: Long = 0,
    val playerUsed: String = "",
    val statusMessage: String = "",
)

class MpvPlayerController(private val scope: CoroutineScope) {

    private val _session = MutableStateFlow(PlaybackSessionState())
    val session: StateFlow<PlaybackSessionState> = _session.asStateFlow()

    @Volatile
    private var activeProcess: Process? = null
    private var monitorJob: Job? = null

    fun detectPlayerBinary(configuredPath: String): DetectedPlayer {
        val trimmed = configuredPath.trim()
        if (trimmed.isNotEmpty()) {
            val file = File(trimmed)
            if (file.exists() && file.canExecute()) {
                val kind = when {
                    file.name.lowercase().contains("mpv") -> PlayerKind.MPV
                    file.name.lowercase().contains("vlc") -> PlayerKind.VLC
                    else -> PlayerKind.MPV
                }
                return DetectedPlayer(kind, file.absolutePath)
            }
        }

        findOnPath("mpv")?.let { return DetectedPlayer(PlayerKind.MPV, it) }

        val os = System.getProperty("os.name").lowercase()
        val candidates = when {
            os.contains("win") -> listOf(
                "C:\\Program Files\\mpv\\mpv.exe",
                "C:\\Program Files (x86)\\mpv\\mpv.exe",
                "C:\\mpv\\mpv.exe",
                "${System.getProperty("user.home")}\\scoop\\apps\\mpv\\current\\mpv.exe",
                "${System.getenv("LOCALAPPDATA")}\\Microsoft\\WinGet\\Links\\mpv.exe",
                "C:\\ProgramData\\chocolatey\\bin\\mpv.exe",
            )

            os.contains("mac") -> listOf(
                "/opt/homebrew/bin/mpv",
                "/usr/local/bin/mpv",
                "/Applications/mpv.app/Contents/MacOS/mpv",
            )

            else -> listOf("/usr/bin/mpv", "/usr/local/bin/mpv")
        }
        candidates.firstOrNull { File(it).exists() }?.let { return DetectedPlayer(PlayerKind.MPV, it) }

        findOnPath("vlc")?.let { return DetectedPlayer(PlayerKind.VLC, it) }
        if (os.contains("win")) {
            val vlcWin = listOf(
                "C:\\Program Files\\VideoLAN\\VLC\\vlc.exe",
                "C:\\Program Files (x86)\\VideoLAN\\VLC\\vlc.exe",
            )
            vlcWin.firstOrNull { File(it).exists() }?.let { return DetectedPlayer(PlayerKind.VLC, it) }
        }

        return DetectedPlayer(PlayerKind.SYSTEM, null)
    }

    private fun findOnPath(command: String): String? = runCatching {
        val os = System.getProperty("os.name").lowercase()
        val lookup = if (os.contains("win")) listOf("where.exe", command) else listOf("which", command)
        val proc = ProcessBuilder(lookup).redirectErrorStream(true).start()
        val output = proc.inputStream.bufferedReader().readLines()
        val exit = proc.waitFor()
        if (exit == 0) output.firstOrNull { it.isNotBlank() && File(it.trim()).exists() }?.trim() else null
    }.getOrNull()

    fun buildMpvCommand(
        mpvBinary: String,
        video: Video,
        mediaTitle: String,
        startSeconds: Long = 0,
        subtitleUrl: String? = null,
        audioUrl: String? = null,
        ipcEndpoint: String? = null,
        extraArgs: String = "",
        mpvConfEnabled: Boolean = false,
        mpvConfContent: String = "",
        bufferMb: Int = 0,
        tryHw: Boolean = true,
        useYuv420p: Boolean = false,
        smoothSeek: Boolean = true,
        subBlackBars: Boolean = false,
        userFilesDir: String = "",
    ): List<String> {
        val cmd = mutableListOf(mpvBinary)
        cmd.add("--force-media-title=$mediaTitle")
        if (startSeconds > 5) {
            cmd.add("--start=$startSeconds")
        }
        if (!ipcEndpoint.isNullOrBlank()) {
            cmd.add("--input-ipc-server=$ipcEndpoint")
        }

        if (bufferMb > 0) {
            val clamped = bufferMb.coerceIn(16, 512)
            cmd.add("--demuxer-max-bytes=${clamped}MiB")
            cmd.add("--demuxer-max-back-bytes=${(clamped / 2).coerceAtLeast(8)}MiB")
        }
        if (!tryHw) {
            cmd.add("--hwdec=no")
        }
        if (useYuv420p) {
            cmd.add("--vf=format=yuv420p")
        }
        if (!smoothSeek) {
            cmd.add("--hr-seek=no")
        }
        if (subBlackBars) {
            cmd.add("--sub-use-margins=yes")
            cmd.add("--sub-ass-force-margins=yes")
        }
        val userFiles = MpvConfigManager.discoverUserFiles(userFilesDir)
        if (userFiles.scripts.isNotEmpty()) {
            cmd.add("--scripts=${userFiles.scripts.joinToString(File.pathSeparator) { it.absolutePath }}")
        }
        if (userFiles.shaders.isNotEmpty()) {
            cmd.add("--glsl-shaders=${userFiles.shaders.joinToString(File.pathSeparator) { it.absolutePath }}")
        }
        userFiles.fontsDir?.let { cmd.add("--sub-fonts-dir=${it.absolutePath}") }

        if (mpvConfEnabled && mpvConfContent.isNotBlank()) {
            cmd.addAll(MpvConfigManager.toCliArgs(mpvConfContent))
        }

        video.headers?.let { headers ->
            val extraHeaders = mutableListOf<String>()
            for (i in 0 until headers.size) {
                val name = headers.name(i).trim()
                val value = headers.value(i).replace('\r', ' ').replace('\n', ' ').trim()
                if (name.isEmpty() || value.isEmpty()) continue
                when (name.lowercase()) {
                    "user-agent" -> cmd.add("--user-agent=$value")
                    "referer", "referrer" -> cmd.add("--referrer=$value")
                    "accept", "accept-encoding", "connection", "host" -> continue
                    else -> extraHeaders.add("$name: ${value.replace(",", "\\,")}")
                }
            }
            if (extraHeaders.isNotEmpty()) {
                cmd.add("--http-header-fields=${extraHeaders.joinToString(",")}")
            }
        }

        if (!subtitleUrl.isNullOrBlank()) {
            cmd.add("--sub-file=$subtitleUrl")
        }
        if (!audioUrl.isNullOrBlank()) {
            cmd.add("--audio-file=$audioUrl")
        }

        video.mpvArgs.forEach { (k, v) ->
            val flag = if (k.startsWith("--")) k else "--$k"
            cmd.add(if (v.isEmpty()) flag else "$flag=$v")
        }

        if (extraArgs.isNotBlank()) {
            extraArgs.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { cmd.add(it) }
        }

        cmd.add(video.videoUrl)
        return cmd
    }

    fun launchPlayback(
        configuredPath: String,
        extraArgs: String,
        video: Video,
        mediaTitle: String,
        episodeId: Long,
        startSeconds: Long = 0,
        subtitleUrl: String? = null,
        audioUrl: String? = null,
        markSeenPercent: Int = 85,
        mpvConfEnabled: Boolean = false,
        mpvConfContent: String = "",
        bufferMb: Int = 0,
        tryHw: Boolean = true,
        useYuv420p: Boolean = false,
        smoothSeek: Boolean = true,
        subBlackBars: Boolean = false,
        userFilesDir: String = "",
        onProgress: (positionSec: Long, durationSec: Long, finished: Boolean) -> Unit,
    ): String {
        stopCurrent()
        val detected = detectPlayerBinary(configuredPath)
        val os = System.getProperty("os.name").lowercase()

        if (detected.kind == PlayerKind.MPV && detected.executable != null) {
            val ipcEndpoint = if (os.contains("win")) {
                "\\\\.\\pipe\\animetail_mpv_${UUID.randomUUID().toString().take(8)}"
            } else {
                File(
                    System.getProperty("java.io.tmpdir"),
                    "animetail_mpv_${UUID.randomUUID().toString().take(8)}.sock",
                ).absolutePath
            }
            val cmd = buildMpvCommand(
                mpvBinary = detected.executable,
                video = video,
                mediaTitle = mediaTitle,
                startSeconds = startSeconds,
                subtitleUrl = subtitleUrl,
                audioUrl = audioUrl,
                ipcEndpoint = ipcEndpoint,
                extraArgs = extraArgs,
                mpvConfEnabled = mpvConfEnabled,
                mpvConfContent = mpvConfContent,
                bufferMb = bufferMb,
                tryHw = tryHw,
                useYuv420p = useYuv420p,
                smoothSeek = smoothSeek,
                subBlackBars = subBlackBars,
                userFilesDir = userFilesDir,
            )
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            activeProcess = proc
            _session.value = PlaybackSessionState(
                isPlaying = true,
                title = mediaTitle,
                episodeId = episodeId,
                positionSeconds = startSeconds,
                playerUsed = "mpv",
                statusMessage = LocaleManager.trOrDefault("desktop_player_playing_mpv", "Playing in mpv…"),
            )
            monitorJob = scope.launch(Dispatchers.IO) {
                var lastPos = startSeconds
                var lastDur = 0L
                delay(1500)
                val threshold = markSeenPercent.coerceIn(50, 100) / 100.0
                while (isActive && proc.isAlive) {
                    val pos = queryMpvProperty(ipcEndpoint, "time-pos")?.toLong()
                    val dur = queryMpvProperty(ipcEndpoint, "duration")?.toLong()
                    if (pos != null && pos >= 0) lastPos = pos
                    if (dur != null && dur > 0) lastDur = dur
                    val finished = lastDur > 0 && lastPos >= (lastDur * threshold).toLong()
                    _session.value = _session.value.copy(
                        positionSeconds = lastPos,
                        durationSeconds = lastDur,
                    )
                    if (lastPos > 0) {
                        onProgress(lastPos, lastDur, finished)
                    }
                    delay(2000)
                }
                val finalFinished = lastDur > 0 && lastPos >= (lastDur * threshold).toLong()
                if (lastPos > 0) {
                    onProgress(lastPos, lastDur, finalFinished)
                }
                if (!os.contains("win")) {
                    runCatching { File(ipcEndpoint).delete() }
                }
                _session.value = PlaybackSessionState(
                    isPlaying = false,
                    title = mediaTitle,
                    episodeId = episodeId,
                    positionSeconds = lastPos,
                    durationSeconds = lastDur,
                    playerUsed = "mpv",
                    statusMessage = LocaleManager.trOrDefault("desktop_player_finished", "Playback finished"),
                )
            }
            return LocaleManager.trOrDefault("desktop_player_launched_mpv", "Launched in mpv")
        }

        if (detected.kind == PlayerKind.VLC && detected.executable != null) {
            val cmd = listOf(detected.executable, "--meta-title=$mediaTitle", video.videoUrl)
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            activeProcess = proc
            _session.value = PlaybackSessionState(
                isPlaying = true,
                title = mediaTitle,
                episodeId = episodeId,
                playerUsed = "VLC",
                statusMessage = LocaleManager.trOrDefault("desktop_player_playing_vlc", "Playing in VLC"),
            )
            monitorJob = scope.launch(Dispatchers.IO) {
                proc.waitFor()
                _session.value = _session.value.copy(
                    isPlaying = false,
                    statusMessage = LocaleManager.trOrDefault("desktop_player_finished", "Playback finished"),
                )
            }
            return LocaleManager.trOrDefault("desktop_player_launched_vlc", "Launched in VLC")
        }

        // System fallback
        runCatching {
            val target = video.videoUrl
            val desktop = java.awt.Desktop.getDesktop()
            if (target.startsWith("http://") || target.startsWith("https://")) {
                desktop.browse(java.net.URI(target))
            } else {
                desktop.open(File(target))
            }
        }.onFailure { err ->
            val msg = LocaleManager.trOrDefault(
                "desktop_player_not_found",
                "Neither mpv nor VLC was found (${err.message.orEmpty()})",
            )
            _session.value = PlaybackSessionState(
                isPlaying = false,
                statusMessage = msg,
            )
            return msg
        }

        val systemMsg = LocaleManager.trOrDefault(
            "desktop_player_opened_system",
            "Opened with system player",
        )
        _session.value = PlaybackSessionState(
            isPlaying = false,
            title = mediaTitle,
            episodeId = episodeId,
            playerUsed = "System",
            statusMessage = systemMsg,
        )
        return systemMsg
    }

    private fun queryMpvProperty(ipcEndpoint: String, property: String): Double? {
        val payload = "{\"command\":[\"get_property\",\"$property\"]}\n"
        val os = System.getProperty("os.name").lowercase()
        return runCatching {
            val line = if (os.contains("win")) {
                RandomAccessFile(ipcEndpoint, "rw").use { pipe ->
                    pipe.write(payload.toByteArray(Charsets.UTF_8))
                    pipe.readLine()
                }
            } else {
                val addr = UnixDomainSocketAddress.of(ipcEndpoint)
                SocketChannel.open(StandardProtocolFamily.UNIX).use { ch ->
                    ch.connect(addr)
                    ch.write(ByteBuffer.wrap(payload.toByteArray(Charsets.UTF_8)))
                    val buf = ByteBuffer.allocate(1024)
                    val read = ch.read(buf)
                    if (read > 0) String(buf.array(), 0, read, Charsets.UTF_8).lineSequence().firstOrNull() else null
                }
            }
            if (line.isNullOrBlank()) return@runCatching null
            val obj = JSONObject(line)
            if (obj.optString("error") == "success" && !obj.isNull("data")) {
                obj.getDouble("data")
            } else {
                null
            }
        }.getOrNull()
    }

    fun stopCurrent() {
        monitorJob?.cancel()
        monitorJob = null
        activeProcess?.let { proc ->
            if (proc.isAlive) {
                runCatching { proc.destroy() }
            }
        }
        activeProcess = null
        _session.value = PlaybackSessionState()
    }
}
