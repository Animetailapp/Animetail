package eu.kanade.presentation.more.settings.screen.browse

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ExtensionStoreEntry(
    val baseUrl: String,
    val name: String,
    val shortName: String? = null,
    val website: String = baseUrl,
)

sealed interface ExtensionStoresScreenState {
    data object Loading : ExtensionStoresScreenState
    data class Success(
        val stores: List<ExtensionStoreEntry>,
        val dialog: ExtensionStoreDialog? = null,
    ) : ExtensionStoresScreenState
}

sealed interface ExtensionStoreDialog {
    data object Create : ExtensionStoreDialog
    data class Delete(val store: ExtensionStoreEntry) : ExtensionStoreDialog
}

class ExtensionStoresViewModel(
    initialStores: List<ExtensionStoreEntry> = emptyList(),
    private val onPersistStores: (List<ExtensionStoreEntry>) -> Unit = {},
) {
    private val _state = MutableStateFlow<ExtensionStoresScreenState>(
        ExtensionStoresScreenState.Success(stores = initialStores),
    )
    val state: StateFlow<ExtensionStoresScreenState> = _state.asStateFlow()

    fun showDialog(dialog: ExtensionStoreDialog) {
        _state.update { current ->
            if (current is ExtensionStoresScreenState.Success) current.copy(dialog = dialog) else current
        }
    }

    fun dismissDialog() {
        _state.update { current ->
            if (current is ExtensionStoresScreenState.Success) current.copy(dialog = null) else current
        }
    }

    fun addStore(url: String, displayName: String? = null) {
        val normalized = url.trim().trimEnd('/')
        if (normalized.isBlank()) return
        val name = displayName?.trim()?.takeIf { it.isNotBlank() } ?: normalized.substringAfterLast('/')
        _state.update { current ->
            if (current is ExtensionStoresScreenState.Success) {
                if (current.stores.any { it.baseUrl == normalized }) return@update current.copy(dialog = null)
                val updated = current.stores + ExtensionStoreEntry(baseUrl = normalized, name = name)
                onPersistStores(updated)
                current.copy(stores = updated, dialog = null)
            } else {
                current
            }
        }
    }

    fun deleteStore(baseUrl: String) {
        _state.update { current ->
            if (current is ExtensionStoresScreenState.Success) {
                val updated = current.stores.filterNot { it.baseUrl == baseUrl }
                onPersistStores(updated)
                current.copy(stores = updated, dialog = null)
            } else {
                current
            }
        }
    }
}
