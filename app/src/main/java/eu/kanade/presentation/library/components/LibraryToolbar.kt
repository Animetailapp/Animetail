package eu.kanade.presentation.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.TopLevelTitleRow
import eu.kanade.presentation.components.topLevelToolbar
import eu.kanade.tachiyomi.ui.library.secretUnlockTaps
import kotlinx.coroutines.flow.drop
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Cancel
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.FlipToBack
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.SelectAll
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.secondaryItemAlpha
import tachiyomi.presentation.core.util.showSoftKeyboard

@Composable
fun LibraryToolbar(
    hasActiveFilters: Boolean,
    selectedCount: Int,
    title: LibraryToolbarTitle,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
    onClickFilter: () -> Unit,
    onClickReshuffle: (() -> Unit)? = null,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickOpenRandomEntry: () -> Unit,
    onClickSyncNow: () -> Unit,
    onClickReindexDownloads: () -> Unit,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
    navigateUp: (() -> Unit)? = null,
    onSecretUnlock: (() -> Unit)? = null,
) = when {
    selectedCount > 0 -> LibrarySelectionToolbar(
        selectedCount = selectedCount,
        onClickUnselectAll = onClickUnselectAll,
        onClickSelectAll = onClickSelectAll,
        onClickInvertSelection = onClickInvertSelection,
    )

    else -> LibraryRegularToolbar(
        title = title,
        hasFilters = hasActiveFilters,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onClickFilter = onClickFilter,
        onClickRefresh = onClickRefresh,
        onClickGlobalUpdate = onClickGlobalUpdate,
        onClickOpenRandomEntry = onClickOpenRandomEntry,
        onClickSyncNow = onClickSyncNow,
        onClickReindexDownloads = onClickReindexDownloads,
        scrollBehavior = scrollBehavior,
        navigateUp = navigateUp,
        onSecretUnlock = onSecretUnlock,
        onClickReshuffle = onClickReshuffle,
    )
}

@Composable
private fun LibraryRegularToolbar(
    title: LibraryToolbarTitle,
    hasFilters: Boolean,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onClickFilter: () -> Unit,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickOpenRandomEntry: () -> Unit,
    onClickSyncNow: () -> Unit,
    onClickReindexDownloads: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
    navigateUp: (() -> Unit)?,
    onSecretUnlock: (() -> Unit)?,
    onClickReshuffle: (() -> Unit)?,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val currentOnSecretUnlock by rememberUpdatedState(onSecretUnlock)

    if (scrollBehavior != null && !scrollBehavior.isPinned) {
        SideEffect {
            if (scrollBehavior.state.heightOffsetLimit != 0f) {
                scrollBehavior.state.heightOffsetLimit = 0f
            }
        }
    }

    val isSearchActive = searchQuery != null

    val focusRequester = remember { FocusRequester() }
    val searchFieldState = rememberTextFieldState(searchQuery.orEmpty())
    val currentOnSearchQueryChange by rememberUpdatedState(onSearchQueryChange)
    val searchOpen by rememberUpdatedState(isSearchActive)
    val searchInteractionSource = remember { MutableInteractionSource() }

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .drop(1)
            .collect { if (searchOpen) currentOnSearchQueryChange(it) }
    }
    LaunchedEffect(searchQuery) {
        when {
            searchQuery == null -> searchFieldState.clearText()

            searchQuery != searchFieldState.text.toString() -> {
                searchFieldState.setTextAndPlaceCursorAtEnd(searchQuery)
            }
        }
    }

    // Attach tap detector without click indication/semantics so secret unlock stays undetectable.
    val secretTitleModifier = if (onSecretUnlock != null) {
        Modifier.secretUnlockTaps { currentOnSecretUnlock?.invoke() }
    } else {
        Modifier
    }

    Column(modifier = Modifier.topLevelToolbar(scrollBehavior, isSearchActive)) {
        if (isSearchActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryPillSearchField(
                    searchQuery = searchQuery,
                    searchFieldState = searchFieldState,
                    focusRequester = focusRequester,
                    onClear = {
                        searchFieldState.clearText()
                        onSearchQueryChange("")
                        focusRequester.requestFocus()
                    },
                    interactionSource = searchInteractionSource,
                    modifier = Modifier.weight(1f),
                )
                val cancelInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .clip(AppleShapes.Capsule)
                        .applePressable(pressedScale = 0.94f, interactionSource = cancelInteraction)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                haptics.lightImpact()
                                onSearchQueryChange(null)
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(MR.strings.action_cancel),
                        style = AppleTypography.callout.copy(fontWeight = FontWeight.Medium),
                        color = appleColors.accent,
                        maxLines = 1,
                    )
                }
            }
        } else {
            TopLevelTitleRow(
                title = title.text,
                count = title.numberOfEntries,
                titleModifier = secretTitleModifier,
                navigateUp = navigateUp,
                onSearch = { onSearchQueryChange("") },
            ) {
                AppBarActions(
                    listOfNotNull(
                        onClickReshuffle?.let { reshuffle ->
                            AppBar.ActionCompose(
                                title = stringResource(TLMR.strings.action_reshuffle_library),
                            ) {
                                LibraryReshuffleActionButton(onClick = reshuffle)
                            }
                        },
                        AppBar.ActionCompose(
                            title = stringResource(MR.strings.action_filter),
                        ) {
                            LibraryFilterActionButton(
                                hasActiveFilters = hasFilters,
                                onClick = onClickFilter,
                            )
                        },
                        AppBar.OverflowAction(
                            title = stringResource(MR.strings.action_update_library),
                            onClick = onClickGlobalUpdate,
                        ),
                        AppBar.OverflowAction(
                            title = stringResource(MR.strings.action_update_category),
                            onClick = onClickRefresh,
                        ),
                        AppBar.OverflowAction(
                            title = stringResource(MR.strings.action_open_random_manga),
                            onClick = onClickOpenRandomEntry,
                        ),
                        AppBar.OverflowAction(
                            title = stringResource(TLMR.strings.sync_library),
                            onClick = onClickSyncNow,
                        ),
                        AppBar.OverflowAction(
                            title = stringResource(MR.strings.pref_invalidate_download_cache),
                            onClick = onClickReindexDownloads,
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
private fun LibraryReshuffleActionButton(
    onClick: () -> Unit,
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val title = stringResource(TLMR.strings.action_reshuffle_library)

    TooltipBox(
        positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(title)
            }
        },
        state = rememberTooltipState(),
        focusable = false,
    ) {
        IconButton(
            onClick = {
                haptics.lightImpact()
                onClick()
            },
            interactionSource = interactionSource,
            modifier = Modifier
                .clip(AppleShapes.Capsule)
                .applePressable(pressedScale = 0.90f, interactionSource = interactionSource),
        ) {
            Icon(
                imageVector = Icons.Outlined.Shuffle,
                tint = LocalContentColor.current,
                contentDescription = title,
            )
        }
    }
}

@Composable
private fun LibraryFilterActionButton(
    hasActiveFilters: Boolean,
    onClick: () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val filterTitle = stringResource(MR.strings.action_filter)

    TooltipBox(
        positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(filterTitle)
            }
        },
        state = rememberTooltipState(),
        focusable = false,
    ) {
        IconButton(
            onClick = {
                haptics.lightImpact()
                onClick()
            },
            interactionSource = interactionSource,
            modifier = Modifier
                .clip(AppleShapes.Capsule)
                .applePressable(pressedScale = 0.90f, interactionSource = interactionSource),
        ) {
            Box {
                Icon(
                    imageVector = MaterialSymbols.Rounded.FilterList,
                    tint = if (hasActiveFilters) appleColors.accent else LocalContentColor.current,
                    contentDescription = filterTitle,
                )
                if (hasActiveFilters) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(6.dp)
                            .background(color = appleColors.accent, shape = CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryPillSearchField(
    searchQuery: String,
    searchFieldState: TextFieldState,
    focusRequester: FocusRequester,
    onClear: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val haptics = currentAppleHaptics()
    val isDark = isSystemInDarkTheme()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val containerColor = if (appleColors.isDark == isDark) {
        appleColors.tertiaryGroupedBackground.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
    }
    val borderWidth = if (accessibility.increaseContrast) 1.dp else 0.5.dp
    val borderColor = appleColors.separator.copy(
        alpha = if (accessibility.increaseContrast) 0.85f else 0.35f,
    )

    val searchAndClearFocus: () -> Unit = f@{
        val query = searchFieldState.text.toString()
        if (query.isBlank()) return@f
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(AppleShapes.Capsule)
            .background(color = containerColor, shape = AppleShapes.Capsule)
            .border(width = borderWidth, color = borderColor, shape = AppleShapes.Capsule)
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicTextField(
            state = searchFieldState,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .runOnEnterKeyPressed(action = searchAndClearFocus)
                .showSoftKeyboard(remember { searchQuery.isEmpty() })
                .clearFocusOnSoftKeyboardHide(),
            textStyle = AppleTypography.callout.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { searchAndClearFocus() },
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(appleColors.accent),
            interactionSource = interactionSource,
            decorator = TextFieldDefaults.decorator(
                state = searchFieldState,
                enabled = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                outputTransformation = null,
                interactionSource = interactionSource,
                placeholder = {
                    Text(
                        modifier = Modifier.secondaryItemAlpha(),
                        text = stringResource(MR.strings.action_search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = AppleTypography.callout,
                    )
                },
                contentPadding = PaddingValues(vertical = 2.dp),
                container = {},
            ),
        )
        AnimatedVisibility(
            visible = searchQuery.isNotEmpty(),
            enter = fadeIn(animationSpec = tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)),
            exit = fadeOut(animationSpec = tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)),
        ) {
            val clearInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(AppleShapes.Capsule)
                    .applePressable(pressedScale = 0.88f, interactionSource = clearInteraction)
                    .clickable(
                        interactionSource = clearInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptics.lightImpact()
                            onClear()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Cancel,
                    contentDescription = stringResource(MR.strings.action_reset),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun LibrarySelectionToolbar(
    selectedCount: Int,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val accent = if (appleColors.isDark == isSystemInDarkTheme()) {
        appleColors.accent
    } else {
        MaterialTheme.colorScheme.primary
    }

    AppBar(
        titleContent = {
            Pill(
                text = "$selectedCount",
                color = accent.copy(alpha = 0.16f),
                contentColor = accent,
                style = AppleTypography.headline.tabular(),
            )
        },
        actions = {
            AppBarActions(
                listOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_all),
                        icon = MaterialSymbols.Rounded.SelectAll,
                        onClick = onClickSelectAll,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_inverse),
                        icon = MaterialSymbols.Rounded.FlipToBack,
                        onClick = onClickInvertSelection,
                    ),
                ),
            )
        },
        isActionMode = true,
        onCancelActionMode = onClickUnselectAll,
    )
}

@Immutable
data class LibraryToolbarTitle(
    val text: String,
    val numberOfEntries: Int? = null,
)
