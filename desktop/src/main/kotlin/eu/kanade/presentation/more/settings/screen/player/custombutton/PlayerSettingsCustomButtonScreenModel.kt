package eu.kanade.presentation.more.settings.screen.player.custombutton

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CustomButtonEntry(
    val id: Long,
    val name: String,
    val isFavorite: Boolean,
    val content: String,
    val longPressContent: String = "",
    val onStartup: String = "",
)

sealed interface CustomButtonScreenState {
    data object Loading : CustomButtonScreenState
    data class Success(
        val customButtons: List<CustomButtonEntry>,
        val dialog: CustomButtonDialog? = null,
    ) : CustomButtonScreenState
}

sealed interface CustomButtonDialog {
    data object Create : CustomButtonDialog
    data class Edit(val customButton: CustomButtonEntry) : CustomButtonDialog
    data class Delete(val customButton: CustomButtonEntry) : CustomButtonDialog
}

class PlayerSettingsCustomButtonScreenModel(
    initialButtons: List<CustomButtonEntry> = emptyList(),
    private val onPersist: (List<CustomButtonEntry>) -> Unit = {},
) {
    private val _state = MutableStateFlow<CustomButtonScreenState>(
        CustomButtonScreenState.Success(customButtons = initialButtons),
    )
    val state: StateFlow<CustomButtonScreenState> = _state.asStateFlow()

    fun showDialog(dialog: CustomButtonDialog) {
        _state.update { if (it is CustomButtonScreenState.Success) it.copy(dialog = dialog) else it }
    }

    fun dismissDialog() {
        _state.update { if (it is CustomButtonScreenState.Success) it.copy(dialog = null) else it }
    }

    fun createCustomButton(
        name: String,
        content: String,
        longPressContent: String = "",
        onStartup: String = "",
    ) {
        if (name.isBlank() || content.isBlank()) return
        _state.update { current ->
            if (current is CustomButtonScreenState.Success) {
                val nextId = (current.customButtons.maxOfOrNull { it.id } ?: 0L) + 1L
                val updated = current.customButtons + CustomButtonEntry(
                    id = nextId,
                    name = name.trim(),
                    isFavorite = false,
                    content = content,
                    longPressContent = longPressContent,
                    onStartup = onStartup,
                )
                onPersist(updated)
                current.copy(customButtons = updated, dialog = null)
            } else {
                current
            }
        }
    }

    fun editCustomButton(
        id: Long,
        name: String,
        content: String,
        longPressContent: String,
        onStartup: String,
    ) {
        _state.update { current ->
            if (current is CustomButtonScreenState.Success) {
                val updated = current.customButtons.map { btn ->
                    if (btn.id == id) {
                        btn.copy(
                            name = name.trim(),
                            content = content,
                            longPressContent = longPressContent,
                            onStartup = onStartup,
                        )
                    } else {
                        btn
                    }
                }
                onPersist(updated)
                current.copy(customButtons = updated, dialog = null)
            } else {
                current
            }
        }
    }

    fun deleteCustomButton(id: Long) {
        _state.update { current ->
            if (current is CustomButtonScreenState.Success) {
                val updated = current.customButtons.filterNot { it.id == id }
                onPersist(updated)
                current.copy(customButtons = updated, dialog = null)
            } else {
                current
            }
        }
    }

    fun toggleFavorite(id: Long) {
        _state.update { current ->
            if (current is CustomButtonScreenState.Success) {
                val updated = current.customButtons.map { btn ->
                    if (btn.id == id) btn.copy(isFavorite = !btn.isFavorite) else btn
                }
                onPersist(updated)
                current.copy(customButtons = updated)
            } else {
                current
            }
        }
    }
}
