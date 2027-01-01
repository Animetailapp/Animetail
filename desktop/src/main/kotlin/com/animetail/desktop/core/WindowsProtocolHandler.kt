package com.animetail.desktop.core

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.nio.file.Paths
import kotlin.concurrent.thread

/**
 * Registers `animetail://` and `app.animetail:` custom URI schemes in `HKCU\Software\Classes`
 * (no admin rights required) and forwards OAuth / deep-link URIs from secondary launches
 * directly to the already-running desktop window via a localhost-only loopback socket.
 */
object WindowsProtocolHandler {

    private const val LOOPBACK_PORT = 47621
    private val SCHEMES = listOf("animetail", "app.animetail")

    @Volatile
    private var serverSocket: ServerSocket? = null

    /**
     * Attempts to forward [deepLinks] to an already-running instance.
     * Returns `true` if forwarded (caller should exit without opening a duplicate window).
     */
    fun forwardToRunningInstance(deepLinks: List<String>): Boolean {
        if (deepLinks.isEmpty()) return false
        return runCatching {
            Socket(InetAddress.getLoopbackAddress(), LOOPBACK_PORT).use { socket ->
                socket.soTimeout = 1500
                PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8).use { out ->
                    deepLinks.forEach { link -> out.println(link) }
                }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Starts listening on `127.0.0.1:47621` for forwarded deep links / OAuth callbacks.
     */
    fun startListener(onUri: (String) -> Unit) {
        if (serverSocket != null) return
        val socket = runCatching {
            ServerSocket(LOOPBACK_PORT, 8, InetAddress.getLoopbackAddress())
        }.getOrNull() ?: return
        serverSocket = socket
        thread(isDaemon = true, name = "animetail-uri-handoff") {
            while (!socket.isClosed) {
                runCatching {
                    socket.accept().use { client ->
                        client.soTimeout = 2000
                        BufferedReader(
                            InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8),
                        ).use { reader ->
                            while (true) {
                                val line = reader.readLine() ?: break
                                val trimmed = line.trim()
                                if (trimmed.startsWith("animetail://", ignoreCase = true) ||
                                    trimmed.startsWith("app.animetail:", ignoreCase = true)
                                ) {
                                    onUri(trimmed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun stopListener() {
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    /**
     * Registers `HKCU\Software\Classes\<scheme>\shell\open\command` pointing at the packaged `Animetail.exe`
     * when running on Windows from a packaged executable.
     */
    fun registerWindowsSchemesIfPackaged() {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (!os.contains("win")) return
        val exePath = resolvePackagedExePath() ?: return
        val escapedExe = exePath.replace("'", "''")
        val psScript = SCHEMES.joinToString("; ") { scheme ->
            "\$q=[char]34; \$cmd=\$q+'$escapedExe'+\$q+' '+\$q+'%1'+\$q; " +
                "New-Item -Path 'HKCU:\\Software\\Classes\\$scheme\\shell\\open\\command' -Force | Out-Null; " +
                "Set-ItemProperty -Path 'HKCU:\\Software\\Classes\\$scheme' " +
                "-Name '(default)' -Value 'URL:Animetail Protocol'; " +
                "Set-ItemProperty -Path 'HKCU:\\Software\\Classes\\$scheme' -Name 'URL Protocol' -Value ''; " +
                "Set-ItemProperty -Path 'HKCU:\\Software\\Classes\\$scheme\\shell\\open\\command' " +
                "-Name '(default)' -Value \$cmd"
        }
        runCatching {
            ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", psScript)
                .redirectErrorStream(true).start().waitFor()
        }
    }

    private fun resolvePackagedExePath(): String? {
        val handle = ProcessHandle.current().info().command().orElse(null) ?: return null
        val path = runCatching { Paths.get(handle).toFile() }.getOrNull() ?: return null
        return if (path.isFile && path.name.equals("Animetail.exe", ignoreCase = true)) {
            path.absolutePath
        } else {
            null
        }
    }
}
