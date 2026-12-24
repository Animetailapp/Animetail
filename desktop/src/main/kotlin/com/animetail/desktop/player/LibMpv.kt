@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package com.animetail.desktop.player

import com.animetail.desktop.core.AppPaths
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import java.io.File

@Structure.FieldOrder("event_id", "error", "reply_userdata", "data")
class MpvEvent : Structure() {
    @JvmField
    var event_id: Int = 0

    @JvmField
    var error: Int = 0

    @JvmField
    var reply_userdata: Long = 0L

    @JvmField
    var data: Pointer? = null
}

@Structure.FieldOrder("reason", "error")
class MpvEventEndFile(pointer: Pointer? = null) : Structure(pointer) {
    @JvmField
    var reason: Int = 0

    @JvmField
    var error: Int = 0

    init {
        if (pointer != null) read()
    }
}

object MpvEventIds {
    const val NONE = 0
    const val SHUTDOWN = 1
    const val START_FILE = 6
    const val END_FILE = 7
    const val FILE_LOADED = 8
    const val END_FILE_REASON_EOF = 0
    const val END_FILE_REASON_ERROR = 4
}

@Suppress("FunctionName")
interface LibMpv : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_command(ctx: Pointer, args: Array<String?>): Int
    fun mpv_command_async(ctx: Pointer, replyUserdata: Long, args: Array<String?>): Int
    fun mpv_command_string(ctx: Pointer, args: String): Int
    fun mpv_wait_event(ctx: Pointer, timeout: Double): MpvEvent?
    fun mpv_wakeup(ctx: Pointer)
    fun mpv_free(data: Pointer)
    fun mpv_terminate_destroy(ctx: Pointer)
    fun mpv_error_string(error: Int): String
}

data class LoadedLibMpv(
    val lib: LibMpv,
    val source: String,
    val version: String,
)

object LibMpvLoader {
    @Volatile
    private var cached: Result<LoadedLibMpv>? = null

    fun load(): Result<LoadedLibMpv> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val result = runCatching { loadInternal() }
            cached = result
            return result
        }
    }

    private fun candidateFiles(): List<File> {
        val os = System.getProperty("os.name").lowercase()
        val libNames = when {
            os.contains("win") -> listOf("libmpv-2.dll", "mpv-2.dll", "mpv-1.dll")
            os.contains("mac") -> listOf("libmpv.dylib", "libmpv.2.dylib")
            else -> listOf("libmpv.so.2", "libmpv.so")
        }
        val dirs = buildList {
            System.getProperty("compose.application.resources.dir")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
            System.getProperty("animetail.libmpv.dir")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
            add(File("desktop/build/appResources/windows-x64"))
            add(File("build/appResources/windows-x64"))
            add(File(AppPaths.defaultRootDir(), "runtime"))
        }
        return dirs.flatMap { dir -> libNames.map { File(dir, it) } }
    }

    private fun loadInternal(): LoadedLibMpv {
        val errors = mutableListOf<String>()

        for (file in candidateFiles()) {
            if (file.exists() && file.isFile) {
                try {
                    val lib = Native.load(file.absolutePath, LibMpv::class.java)
                    val version = probeVersion(lib)
                    return LoadedLibMpv(lib, file.absolutePath, version)
                } catch (t: Throwable) {
                    errors.add("${file.absolutePath}: ${t.message}")
                }
            }
        }

        val os = System.getProperty("os.name").lowercase()
        val systemNames = when {
            os.contains("win") -> listOf("libmpv-2", "mpv-2", "mpv")
            os.contains("mac") -> listOf("mpv", "libmpv.2.dylib", "libmpv.dylib")
            else -> listOf("mpv", "libmpv.so.2")
        }
        for (name in systemNames) {
            try {
                val lib = Native.load(name, LibMpv::class.java)
                val version = probeVersion(lib)
                return LoadedLibMpv(lib, name, version)
            } catch (t: Throwable) {
                errors.add("$name: ${t.message}")
            }
        }

        error("Failed to load libmpv. Attempts:\n${errors.joinToString("\n")}")
    }

    private fun probeVersion(lib: LibMpv): String {
        val handle = lib.mpv_create() ?: return "unknown"
        return try {
            lib.mpv_set_option_string(handle, "vo", "null")
            lib.mpv_set_option_string(handle, "ao", "null")
            lib.mpv_initialize(handle)
            val ptr = lib.mpv_get_property_string(handle, "mpv-version") ?: return "unknown"
            try {
                ptr.getString(0, "UTF-8")
            } finally {
                lib.mpv_free(ptr)
            }
        } finally {
            lib.mpv_terminate_destroy(handle)
        }
    }
}
