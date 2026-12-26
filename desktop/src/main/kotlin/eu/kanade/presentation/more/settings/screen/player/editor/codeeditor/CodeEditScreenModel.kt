package eu.kanade.presentation.more.settings.screen.player.editor.codeeditor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class CodeEditState(
    val fileName: String,
    val content: String = "",
    val isModified: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

class CodeEditScreenModel(
    private val file: File,
) {
    private val initialContent = runCatching {
        if (file.exists()) file.readText(Charsets.UTF_8) else ""
    }.getOrDefault("")

    private val _state = MutableStateFlow(
        CodeEditState(
            fileName = file.name,
            content = initialContent,
            isModified = false,
        ),
    )
    val state: StateFlow<CodeEditState> = _state.asStateFlow()

    fun updateContent(newContent: String) {
        _state.update {
            it.copy(
                content = newContent,
                isModified = newContent != initialContent,
                errorMessage = null,
            )
        }
    }

    fun save(): Boolean {
        _state.update { it.copy(isSaving = true, errorMessage = null) }
        return runCatching {
            file.parentFile?.mkdirs()
            file.writeText(_state.value.content, Charsets.UTF_8)
            _state.update { it.copy(isSaving = false, isModified = false) }
            true
        }.getOrElse { ex ->
            _state.update { it.copy(isSaving = false, errorMessage = ex.message) }
            false
        }
    }
}
