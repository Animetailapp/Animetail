package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferenceScaffold(
    titleKey: String,
    defaultTitle: String = titleKey,
    actions: @Composable RowScope.() -> Unit = {},
    onBackPressed: (() -> Unit)? = null,
    itemsProvider: @Composable () -> List<Preference>,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringRes(titleKey, defaultTitle),
                navigateUp = onBackPressed,
                actions = actions,
            )
        },
        content = { contentPadding ->
            PreferenceScreen(
                items = itemsProvider(),
                contentPadding = contentPadding,
            )
        },
    )
}
