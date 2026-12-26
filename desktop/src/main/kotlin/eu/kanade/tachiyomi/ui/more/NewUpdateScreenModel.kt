package eu.kanade.tachiyomi.ui.more

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NewUpdateState(
    val versionName: String,
    val changelogInfo: String,
    val releaseUrl: String = "",
    val isDownloading: Boolean = false,
)

class NewUpdateScreenModel(
    versionName: String,
    changelogInfo: String,
    releaseUrl: String = "",
) {
    private val _state = MutableStateFlow(
        NewUpdateState(
            versionName = versionName,
            changelogInfo = changelogInfo,
            releaseUrl = releaseUrl,
        ),
    )
    val state: StateFlow<NewUpdateState> = _state.asStateFlow()

    fun setDownloading(downloading: Boolean) {
        _state.value = _state.value.copy(isDownloading = downloading)
    }
}
