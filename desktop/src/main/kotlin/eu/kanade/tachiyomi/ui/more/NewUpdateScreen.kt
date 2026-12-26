package eu.kanade.tachiyomi.ui.more

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import eu.kanade.presentation.more.NewUpdateScreen as NewUpdatePresentationScreen

class NewUpdateScreen(
    private val screenModel: NewUpdateScreenModel,
    private val onOpenInBrowser: (String) -> Unit,
    private val onAcceptUpdate: () -> Unit,
    private val onRejectUpdate: () -> Unit,
) {
    @Composable
    fun Content() {
        val state by screenModel.state.collectAsState()
        NewUpdatePresentationScreen(
            versionName = state.versionName,
            changelogInfo = state.changelogInfo,
            onOpenInBrowser = { onOpenInBrowser(state.releaseUrl) },
            onRejectUpdate = onRejectUpdate,
            onAcceptUpdate = onAcceptUpdate,
        )
    }
}
