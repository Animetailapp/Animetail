package eu.kanade.tachiyomi.ui.deeplink.anime

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.animetail.desktop.ui.DesktopAppState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun DeepLinkAnimeScreen(
    query: String,
    appState: DesktopAppState,
    onSearchFallback: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val model = remember(appState) { DeepLinkAnimeScreenModel(appState) }
    val state by model.state.collectAsState()

    LaunchedEffect(query) {
        model.resolve(query)
    }

    LaunchedEffect(state) {
        if (state is DeepLinkAnimeState.Search) {
            onSearchFallback((state as DeepLinkAnimeState.Search).query)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (state) {
            DeepLinkAnimeState.Loading -> CircularProgressIndicator()
            is DeepLinkAnimeState.Resolved -> Unit
            is DeepLinkAnimeState.Search -> Text(text = query)
            DeepLinkAnimeState.NotFound -> Text(text = stringResource(MR.strings.no_results_found))
        }
    }
}
