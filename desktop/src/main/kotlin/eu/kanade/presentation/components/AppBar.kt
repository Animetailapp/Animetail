package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.secondaryItemAlpha

sealed interface AppBarActionItem {
    data class Action(
        val title: String,
        val icon: ImageVector,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : AppBarActionItem

    data class OverflowAction(
        val title: String,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : AppBarActionItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBar(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = {
            if (!title.isNullOrBlank()) {
                AppBarTitle(title = title, subtitle = subtitle)
            }
        },
        modifier = modifier,
        navigationIcon = {
            if (navigateUp != null) {
                IconButton(onClick = navigateUp) {
                    Icon(
                        imageVector = navigationIcon ?: Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringRes("action_cancel", "Back"),
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun AppBarTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.secondaryItemAlpha(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBarActions(
    actions: List<AppBarActionItem>,
) {
    var showOverflow by remember { mutableStateOf(false) }
    val primaryActions = actions.filterIsInstance<AppBarActionItem.Action>()
    val overflowActions = actions.filterIsInstance<AppBarActionItem.OverflowAction>()

    primaryActions.forEach { action ->
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = { PlainTooltip { Text(action.title) } },
            state = rememberTooltipState(),
        ) {
            IconButton(
                onClick = action.onClick,
                enabled = action.enabled,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.title,
                )
            }
        }
    }

    if (overflowActions.isNotEmpty()) {
        IconButton(onClick = { showOverflow = true }) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringRes("label_more", "More"),
            )
        }
        DropdownMenu(
            expanded = showOverflow,
            onDismissRequest = { showOverflow = false },
        ) {
            overflowActions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.title) },
                    enabled = action.enabled,
                    onClick = {
                        showOverflow = false
                        action.onClick()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchToolbar(
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
    modifier: Modifier = Modifier,
    titleContent: @Composable () -> Unit = {},
    navigateUp: (() -> Unit)? = null,
    placeholderText: String? = null,
    onSearch: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val isSearching = searchQuery != null

    LaunchedEffect(isSearching) {
        if (isSearching) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    TopAppBar(
        modifier = modifier,
        title = {
            if (isSearching) {
                BasicTextField(
                    value = searchQuery.orEmpty(),
                    onValueChange = { onChangeSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .runOnEnterKeyPressed { onSearch(searchQuery.orEmpty()) },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isNullOrEmpty()) {
                            Text(
                                text = placeholderText ?: stringRes("action_search", "Search"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    },
                )
            } else {
                titleContent()
            }
        },
        navigationIcon = {
            if (isSearching) {
                IconButton(onClick = { onChangeSearchQuery(null) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringRes("action_cancel", "Back"),
                    )
                }
            } else if (navigateUp != null) {
                IconButton(onClick = navigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringRes("action_cancel", "Back"),
                    )
                }
            }
        },
        actions = {
            if (isSearching) {
                if (!searchQuery.isNullOrEmpty()) {
                    IconButton(onClick = { onChangeSearchQuery("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringRes("action_reset", "Clear"),
                        )
                    }
                }
            } else {
                IconButton(onClick = { onChangeSearchQuery("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringRes("action_search", "Search"),
                    )
                }
                actions()
            }
        },
        scrollBehavior = scrollBehavior,
    )
}
