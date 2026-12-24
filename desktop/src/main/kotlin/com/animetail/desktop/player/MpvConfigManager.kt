package com.animetail.desktop.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.stringRes
import java.awt.Desktop
import java.io.File

enum class MpvPreset(val id: String, val stringKey: String, val fallbackLabel: String) {
    BALANCED("balanced", "desktop_mpv_preset_balanced", "Balanced"),
    HIGH_QUALITY("hq", "desktop_mpv_preset_hq", "High Quality"),
    ANIME4K("anime4k", "desktop_mpv_preset_anime4k", "Anime4K"),
    LOW_SPEC("lowspec", "desktop_mpv_preset_lowspec", "Low Spec"),
    ;

    val mpvConfContent: String
        get() = when (this) {
            BALANCED -> MpvConfigManager.PRESET_BALANCED
            HIGH_QUALITY -> MpvConfigManager.PRESET_HIGH_QUALITY
            ANIME4K -> MpvConfigManager.PRESET_ANIME4K
            LOW_SPEC -> MpvConfigManager.PRESET_LOW_SPEC
        }
}

/**
 * Manages persistent `mpv.conf` and `input.conf` files, presets, and option parsing
 * for both the embedded libmpv engine and external mpv launches.
 */
object MpvConfigManager {

    const val MPV_CONF_FILE = "mpv.conf"
    const val INPUT_CONF_FILE = "input.conf"

    val PRESET_BALANCED = """
        # Animetail Desktop - Balanced Preset
        profile=fast
        hwdec=auto-safe
        cache=yes
        demuxer-max-bytes=64MiB
        demuxer-max-back-bytes=32MiB
        deband=no
        sub-auto=fuzzy
        audio-file-auto=fuzzy
        keep-open=yes
        volume-max=200
    """.trimIndent()

    val PRESET_HIGH_QUALITY = """
        # Animetail Desktop - High Quality Preset
        profile=high-quality
        hwdec=auto-copy
        scale=ewa_lanczossharp
        cscale=ewa_lanczossharp
        dscale=mitchell
        deband=yes
        deband-iterations=4
        deband-threshold=48
        deband-range=16
        deband-grain=32
        interpolation=yes
        video-sync=display-resample
        tscale=oversample
        dither-depth=auto
        cache=yes
        demuxer-max-bytes=128MiB
        demuxer-max-back-bytes=64MiB
    """.trimIndent()

    val PRESET_ANIME4K = """
        # Animetail Desktop - Anime4K Friendly Preset
        # Place Anime4K GLSL shaders in the shaders/ subfolder inside this config dir.
        profile=high-quality
        hwdec=auto-copy
        scale=ewa_lanczossharp
        cscale=ewa_lanczossharp
        deband=yes
        deband-iterations=2
        deband-threshold=35
        dither-depth=auto
        cache=yes
        demuxer-max-bytes=128MiB
        demuxer-max-back-bytes=64MiB
        # Uncomment when shaders are installed:
        # glsl-shaders="~~/shaders/Anime4K_Clamp_Highlights.glsl;~~/shaders/Anime4K_Restore_CNN_M.glsl;~~/shaders/Anime4K_Upscale_CNN_x2_M.glsl"
    """.trimIndent()

    val PRESET_LOW_SPEC = """
        # Animetail Desktop - Low Spec Preset
        profile=fast
        hwdec=auto-safe
        scale=bilinear
        cscale=bilinear
        dscale=bilinear
        deband=no
        interpolation=no
        correct-downscaling=no
        sigmoid-upscaling=no
        cache=yes
        demuxer-max-bytes=32MiB
        demuxer-max-back-bytes=16MiB
    """.trimIndent()

    val DEFAULT_INPUT_CONF = """
        # Animetail Desktop - Custom input.conf bindings
        # Format: <key> <mpv command>
        # Example:
        # SPACE cycle pause
        # RIGHT seek 5
        # LEFT seek -5
        # Ctrl+UP add volume 5
        # Ctrl+DOWN add volume -5
        # b cycle deband
        # d cycle deinterlace
        # z add sub-delay -0.05
        # x add sub-delay +0.05
    """.trimIndent()

    // Options that must not be overridden inside embedded libmpv because the UI controls them directly
    private val EMBEDDED_PROTECTED_OPTIONS = setOf(
        "wid",
        "vo",
        "ao",
        "osc",
        "force-window",
        "input-ipc-server",
    )

    fun mpvConfigDir(rootDir: File): File = File(rootDir, "mpv")

    fun mpvConfFile(rootDir: File): File = File(mpvConfigDir(rootDir), MPV_CONF_FILE)

    fun inputConfFile(rootDir: File): File = File(mpvConfigDir(rootDir), INPUT_CONF_FILE)

    fun loadMpvConf(rootDir: File, fallback: String = ""): String {
        val file = mpvConfFile(rootDir)
        return if (file.exists() && file.isFile) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault(fallback)
        } else {
            fallback
        }
    }

    fun loadInputConf(rootDir: File, fallback: String = ""): String {
        val file = inputConfFile(rootDir)
        return if (file.exists() && file.isFile) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault(fallback)
        } else {
            fallback
        }
    }

    fun saveConfigs(rootDir: File, mpvConf: String, inputConf: String): Result<Unit> = runCatching {
        val dir = mpvConfigDir(rootDir)
        dir.mkdirs()
        mpvConfFile(rootDir).writeText(mpvConf, Charsets.UTF_8)
        inputConfFile(rootDir).writeText(inputConf, Charsets.UTF_8)
    }

    fun saveMpvConf(configDir: File, mpvConf: String): Result<Unit> = runCatching {
        configDir.mkdirs()
        File(configDir, MPV_CONF_FILE).writeText(mpvConf, Charsets.UTF_8)
    }

    fun saveInputConf(configDir: File, inputConf: String): Result<Unit> = runCatching {
        configDir.mkdirs()
        File(configDir, INPUT_CONF_FILE).writeText(inputConf, Charsets.UTF_8)
    }

    /**
     * Parses `mpv.conf` content into key/value option pairs.
     * Stops before conditional `[profile]` sections so top-level options apply cleanly.
     */
    fun parseMpvConfOptions(content: String, forEmbedded: Boolean = false): List<Pair<String, String>> {
        if (content.isBlank()) return emptyList()
        val result = mutableListOf<Pair<String, String>>()
        for (rawLine in content.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                // Stop parsing top-level options at profile headers
                break
            }
            val eqIdx = trimmed.indexOf('=')
            val key: String
            val value: String
            if (eqIdx > 0) {
                key = trimmed.substring(0, eqIdx).trim().removePrefix("--")
                value = stripInlineCommentAndQuotes(trimmed.substring(eqIdx + 1).trim())
            } else {
                val tokens = trimmed.split(Regex("\\s+"), limit = 2)
                key = tokens[0].trim().removePrefix("--")
                value = if (tokens.size > 1) stripInlineCommentAndQuotes(tokens[1].trim()) else "yes"
            }
            if (key.isBlank()) continue
            if (forEmbedded && key.lowercase() in EMBEDDED_PROTECTED_OPTIONS) continue
            result.add(key to value)
        }
        return result
    }

    fun toCliArgs(content: String): List<String> =
        parseMpvConfOptions(content, forEmbedded = false).map { (k, v) ->
            if (v.isEmpty()) "--$k" else "--$k=$v"
        }

    data class MpvUserFiles(
        val scripts: List<File> = emptyList(),
        val shaders: List<File> = emptyList(),
        val fontsDir: File? = null,
    )

    /**
     * Discovers user scripts (`.lua`, `.js`), shaders (`.glsl`, `.hook`), and `fonts/` inside
     * `playerMpvUserFilesDir` so both embedded libmpv and external mpv can load them.
     */
    fun discoverUserFiles(userFilesDir: String): MpvUserFiles {
        val trimmed = userFilesDir.trim()
        if (trimmed.isEmpty()) return MpvUserFiles()
        val root = File(trimmed)
        if (!root.exists() || !root.isDirectory) return MpvUserFiles()
        val scripts = File(root, "scripts").takeIf { it.isDirectory }
            ?.listFiles { f -> f.isFile && f.extension.lowercase() in setOf("lua", "js") }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        val shaders = File(root, "shaders").takeIf { it.isDirectory }
            ?.listFiles { f -> f.isFile && f.extension.lowercase() in setOf("glsl", "hook") }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        val fontsDir = File(root, "fonts").takeIf { it.isDirectory && !it.listFiles().isNullOrEmpty() }
        return MpvUserFiles(scripts = scripts, shaders = shaders, fontsDir = fontsDir)
    }

    private fun stripInlineCommentAndQuotes(raw: String): String {
        if (raw.isEmpty()) return ""
        val first = raw[0]
        if (first == '"' || first == '\'') {
            val end = raw.indexOf(first, startIndex = 1)
            if (end > 0) return raw.substring(1, end)
            return raw.substring(1)
        }
        val commentIdx = raw.indexOf(" #")
        val withoutComment = if (commentIdx >= 0) raw.substring(0, commentIdx).trim() else raw
        return withoutComment
    }

    fun buildHighlightedConfig(text: String, isInputConf: Boolean, isDark: Boolean): AnnotatedString {
        val commentColor = if (isDark) Color(0xFF7F8C8D) else Color(0xFF6A737D)
        val sectionColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFB45309)
        val keyColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF0B57D0)
        val eqColor = if (isDark) Color(0xFFB0BEC5) else Color(0xFF475569)
        val valueColor = if (isDark) Color(0xFF81C784) else Color(0xFF15803D)
        val boolColor = if (isDark) Color(0xFFCE93D8) else Color(0xFF7E22CE)

        return buildAnnotatedString {
            append(text)
            var offset = 0
            val lines = text.split("\n")
            lines.forEachIndexed { idx, line ->
                val lineStart = offset
                val trimmedStart = line.indexOfFirst { !it.isWhitespace() }
                if (trimmedStart >= 0) {
                    val trimmed = line.substring(trimmedStart).trimEnd()
                    when {
                        trimmed.startsWith("#") -> {
                            addStyle(
                                SpanStyle(color = commentColor),
                                lineStart + trimmedStart,
                                lineStart + line.length,
                            )
                        }

                        !isInputConf && trimmed.startsWith("[") && trimmed.endsWith("]") -> {
                            addStyle(
                                SpanStyle(color = sectionColor, fontWeight = FontWeight.Bold),
                                lineStart + trimmedStart,
                                lineStart + trimmedStart + trimmed.length,
                            )
                        }

                        isInputConf -> {
                            val spIdx = trimmed.indexOfFirst { it.isWhitespace() }
                            if (spIdx > 0) {
                                val keyStart = lineStart + trimmedStart
                                val keyEnd = keyStart + spIdx
                                addStyle(
                                    SpanStyle(color = sectionColor, fontWeight = FontWeight.SemiBold),
                                    keyStart,
                                    keyEnd,
                                )
                                val commentIdx = line.indexOf('#', startIndex = trimmedStart + spIdx)
                                val valEnd = if (commentIdx >= 0) lineStart + commentIdx else lineStart + line.length
                                addStyle(SpanStyle(color = keyColor), keyEnd, valEnd)
                                if (commentIdx >= 0) {
                                    addStyle(SpanStyle(color = commentColor), valEnd, lineStart + line.length)
                                }
                            } else {
                                addStyle(
                                    SpanStyle(color = sectionColor),
                                    lineStart + trimmedStart,
                                    lineStart + line.length,
                                )
                            }
                        }

                        else -> {
                            val eqIdx = line.indexOf('=', startIndex = trimmedStart)
                            if (eqIdx > trimmedStart) {
                                addStyle(
                                    SpanStyle(color = keyColor, fontWeight = FontWeight.Medium),
                                    lineStart + trimmedStart,
                                    lineStart + eqIdx,
                                )
                                addStyle(
                                    SpanStyle(color = eqColor),
                                    lineStart + eqIdx,
                                    lineStart + eqIdx + 1,
                                )
                                val inlineComment = line.indexOf(" #", startIndex = eqIdx + 1)
                                val valStart = lineStart + eqIdx + 1
                                val valEnd = if (inlineComment >= 0) {
                                    lineStart + inlineComment
                                } else {
                                    lineStart + line.length
                                }
                                val valText = line.substring(eqIdx + 1, valEnd - lineStart).trim().lowercase()
                                val styleColor = if (valText in setOf("yes", "no", "true", "false", "auto")) {
                                    boolColor
                                } else {
                                    valueColor
                                }
                                addStyle(SpanStyle(color = styleColor), valStart, valEnd)
                                if (inlineComment >= 0) {
                                    addStyle(SpanStyle(color = commentColor), valEnd, lineStart + line.length)
                                }
                            } else {
                                addStyle(
                                    SpanStyle(color = keyColor),
                                    lineStart + trimmedStart,
                                    lineStart + line.length,
                                )
                            }
                        }
                    }
                }
                offset += line.length + if (idx < lines.lastIndex) 1 else 0
            }
        }
    }
}

private class MpvConfigVisualTransformation(
    private val isInputConf: Boolean,
    private val isDark: Boolean,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(
        MpvConfigManager.buildHighlightedConfig(text.text, isInputConf = isInputConf, isDark = isDark),
        OffsetMapping.Identity,
    )
}

/**
 * Reusable syntax-highlighted editor dialog for `mpv.conf` and `input.conf`.
 * Can be launched from both SettingsScreen and EmbeddedPlayerScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MpvConfigEditorDialog(
    initialMpvConf: String,
    initialInputConf: String,
    mpvConfEnabled: Boolean,
    configDir: File,
    onDismiss: () -> Unit,
    onSave: (mpvConf: String, inputConf: String, enabled: Boolean) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(mpvConfEnabled) }
    var mpvConf by remember { mutableStateOf(initialMpvConf) }
    var inputConf by remember { mutableStateOf(initialInputConf) }
    val scrollState = rememberScrollState()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = (colorScheme.background.red + colorScheme.background.green + colorScheme.background.blue) < 1.5f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringRes("desktop_mpv_config_editor", "mpv.conf / input.conf Editor"),
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringRes("desktop_mpv_conf_enable", "Apply"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.width(680.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("mpv.conf") },
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("input.conf") },
                    )
                }

                if (activeTab == 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MpvPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = mpvConf.trim() == preset.mpvConfContent.trim(),
                                onClick = { mpvConf = preset.mpvConfContent },
                                label = { Text(stringRes(preset.stringKey, preset.fallbackLabel), fontSize = 12.sp) },
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { inputConf = MpvConfigManager.DEFAULT_INPUT_CONF }) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringRes("action_reset", "Reset"))
                        }
                    }
                }

                val isInput = activeTab == 1
                val activeText = if (isInput) inputConf else mpvConf
                val visualTransformation = remember(isInput, isDark) {
                    MpvConfigVisualTransformation(isInputConf = isInput, isDark = isDark)
                }

                Surface(
                    color = colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(10.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(12.dp),
                    ) {
                        BasicTextField(
                            value = activeText,
                            onValueChange = { next ->
                                if (isInput) inputConf = next else mpvConf = next
                            },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(colorScheme.primary),
                            visualTransformation = visualTransformation,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val lines = if (activeText.isBlank()) 0 else activeText.count { it == '\n' } + 1
                    Text(
                        "${configDir.absolutePath} · $lines lines",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            runCatching {
                                configDir.mkdirs()
                                if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(configDir)
                            }
                        },
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringRes("desktop_mpv_open_folder", "Open folder"))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(mpvConf, inputConf, enabled) }) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringRes("action_save", "Save"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        if (activeTab == 0) mpvConf = "" else inputConf = ""
                    },
                ) {
                    Text(stringRes("action_reset", "Clear"))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            }
        },
    )
}
