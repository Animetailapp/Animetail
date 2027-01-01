package eu.kanade.presentation.more.settings.screen.player.editor

import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorFileType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class PlayerEditorFileItem(
    val file: File,
    val type: EditorFileType,
)

sealed interface PlayerEditorScreenState {
    data object Loading : PlayerEditorScreenState
    data class Success(
        val selectedType: EditorFileType = EditorFileType.CONF,
        val files: List<PlayerEditorFileItem> = emptyList(),
        val showCreateDialog: Boolean = false,
        val deleteTarget: PlayerEditorFileItem? = null,
    ) : PlayerEditorScreenState
}

class PlayerSettingsEditorScreenModel(
    private val configDir: File,
) {
    private val _state = MutableStateFlow<PlayerEditorScreenState>(PlayerEditorScreenState.Loading)
    val state: StateFlow<PlayerEditorScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(
        selectedType: EditorFileType = (_state.value as? PlayerEditorScreenState.Success)?.selectedType
            ?: EditorFileType.CONF,
    ) {
        if (!configDir.exists()) configDir.mkdirs()
        val allFiles = configDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
            .mapNotNull { file ->
                val type = when {
                    file.name.equals("mpv.conf", ignoreCase = true) -> EditorFileType.CONF
                    file.name.equals("input.conf", ignoreCase = true) -> EditorFileType.INPUT
                    file.name.endsWith(".lua", ignoreCase = true) -> EditorFileType.LUA
                    file.name.endsWith(".glsl", ignoreCase = true) -> EditorFileType.GLSL
                    else -> null
                }
                type?.let { PlayerEditorFileItem(file = file, type = it) }
            }
        _state.value = PlayerEditorScreenState.Success(
            selectedType = selectedType,
            files = allFiles,
        )
    }

    fun selectType(type: EditorFileType) {
        _state.update { if (it is PlayerEditorScreenState.Success) it.copy(selectedType = type) else it }
    }

    fun setCreateDialogVisible(visible: Boolean) {
        _state.update { if (it is PlayerEditorScreenState.Success) it.copy(showCreateDialog = visible) else it }
    }

    fun setDeleteTarget(item: PlayerEditorFileItem?) {
        _state.update { if (it is PlayerEditorScreenState.Success) it.copy(deleteTarget = item) else it }
    }

    fun createFile(name: String, type: EditorFileType): File {
        val cleanName = if (name.endsWith(type.extension, ignoreCase = true)) name else "$name${type.extension}"
        val target = File(configDir, cleanName)
        if (!target.exists()) target.createNewFile()
        refresh(type)
        return target
    }

    fun deleteFile(item: PlayerEditorFileItem) {
        item.file.delete()
        refresh()
    }
}
