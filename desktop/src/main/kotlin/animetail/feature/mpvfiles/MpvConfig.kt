package animetail.feature.mpvfiles

import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.player.MpvConfigManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Desktop port of Android's `MpvConfig` (`animetail.feature.mpvfiles`).
 * Manages persistent `mpv/` directory layout (`scripts/`, `script-opts/`, `shaders/`, `fonts/`),
 * copies user files when enabled, and writes `custombuttons.lua` for libmpv.
 */
class MpvConfig(private val rootDir: File) {

    val mpvDir: File get() = MpvConfigManager.mpvConfigDir(rootDir)
    val scriptsDir: File get() = File(mpvDir, MPV_SCRIPTS_DIR)
    val scriptOptsDir: File get() = File(mpvDir, MPV_SCRIPTS_OPTS_DIR)
    val shadersDir: File get() = File(mpvDir, MPV_SHADERS_DIR)
    val fontsDir: File get() = File(mpvDir, MPV_FONTS_DIR)

    suspend fun copyFiles(
        userFilesDir: String = "",
        customButtons: List<CustomButtonItem> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        mpvDir.mkdirs()
        scriptsDir.mkdirs()
        scriptOptsDir.mkdirs()
        shadersDir.mkdirs()
        fontsDir.mkdirs()

        val userRoot = userFilesDir.trim().takeIf { it.isNotEmpty() }?.let(::File)
        if (userRoot != null && userRoot.exists() && userRoot.isDirectory) {
            copySubdirectory(File(userRoot, MPV_SCRIPTS_DIR), scriptsDir)
            copySubdirectory(File(userRoot, MPV_SCRIPTS_OPTS_DIR), scriptOptsDir)
            copySubdirectory(File(userRoot, MPV_SHADERS_DIR), shadersDir)
            copySubdirectory(File(userRoot, MPV_FONTS_DIR), fontsDir)
        }

        if (customButtons.isNotEmpty()) {
            setupCustomButtons(customButtons)
        }
    }

    fun setupCustomButtons(buttons: List<CustomButtonItem>): File {
        scriptsDir.mkdirs()
        val scriptPath = scriptsDir.absolutePath.replace("\\", "/")
        val content = buildString {
            appendLine(
                """
                local lua_modules = mp.find_config_file('scripts')
                if lua_modules then
                    package.path = package.path .. ';' .. lua_modules .. '/?.lua;' .. lua_modules .. '/?/init.lua;' .. '$scriptPath/?.lua'
                end

                local function register_button_action(message, action)
                    mp.register_script_message(message, function()
                        local ok, err = pcall(action)
                        if not ok then
                            local detail = tostring(err)
                            mp.msg.error(message .. ': ' .. detail)
                            mp.set_property('user-data/animetail/button_error', detail)
                        end
                    end)
                end
                """.trimIndent(),
            )
            buttons.forEach { btn ->
                appendLine()
                if (btn.onStartup.isNotBlank()) {
                    appendLine(btn.onStartup)
                }
                appendLine("function button${btn.id}()")
                if (btn.content.isNotBlank()) appendLine("    ${btn.content}")
                appendLine("end")
                appendLine("register_button_action('call_button_${btn.id}', button${btn.id})")
                appendLine("function button${btn.id}long()")
                if (btn.longPressContent.isNotBlank()) appendLine("    ${btn.longPressContent}")
                appendLine("end")
                appendLine("register_button_action('call_button_${btn.id}_long', button${btn.id}long)")
            }
        }
        val out = File(scriptsDir, "custombuttons.lua")
        out.writeText(content, Charsets.UTF_8)
        return out
    }

    private fun copySubdirectory(src: File, dst: File) {
        if (!src.exists() || !src.isDirectory) return
        dst.mkdirs()
        src.listFiles()?.filter { it.isFile }?.forEach { file ->
            runCatching { file.copyTo(File(dst, file.name), overwrite = true) }
        }
    }

    companion object {
        const val MPV_DIR = "mpv"
        const val MPV_FONTS_DIR = "fonts"
        const val MPV_SCRIPTS_DIR = "scripts"
        const val MPV_SCRIPTS_OPTS_DIR = "script-opts"
        const val MPV_SHADERS_DIR = "shaders"
    }
}
