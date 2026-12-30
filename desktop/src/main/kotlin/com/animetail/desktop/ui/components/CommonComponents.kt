package com.animetail.desktop.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import kotlinx.coroutines.suspendCancellableCoroutine
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowBack
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.presentation.core.components.CombinedCircularProgressIndicator
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import kotlin.coroutines.resume
import tachiyomi.presentation.core.components.ListGroupHeader as AndroidListGroupHeader

@Composable
fun MediaPosterCard(
    title: String,
    thumbnailUrl: String?,
    mediaType: MediaType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    badgeCount: Int = 0,
    rating: Int? = null,
    subtitle: String? = null,
    inLibrary: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        if (isHovered) MaterialTheme.colorScheme.primary else Color.Transparent,
    )

    val cardModifier = (if (width != null) modifier.width(width) else modifier.fillMaxWidth())
        .hoverable(interaction)

    Column(
        modifier = cardModifier.clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(if (isHovered) 2.dp else 0.dp, borderColor),
            tonalElevation = if (isHovered) 6.dp else 1.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (mediaType ==
                                MediaType.ANIME
                            ) {
                                Icons.Default.Movie
                            } else {
                                Icons.Default.MenuBook
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                // Bottom gradient scrim for readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )

                // Unread/unseen badge
                if (badgeCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                } else if (inLibrary) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f),
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    ) {
                        Text(
                            text = stringRes("label_library", "Library"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Rating badge
                if (rating != null && rating > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        contentColor = Color(0xFFFFD54F),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "$rating%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Media type pill
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                ) {
                    Text(
                        text = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        action?.invoke()
    }
}

@Composable
fun EmptyState(
    icon: ImageVector = Icons.Default.BrokenImage,
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun LoadingState(message: String? = null, modifier: Modifier = Modifier) {
    val resolvedMessage = message ?: stringRes("loading", "Loading…")
    Column(
        modifier = modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CombinedCircularProgressIndicator(progress = { 0f })
        Spacer(Modifier.height(12.dp))
        Text(
            text = resolvedMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
@ReadOnlyComposable
fun formatRelativeDate(timestampMillis: Long, settings: AppSettings): String {
    return LocalStrings.current.formatRelativeDate(
        timestampMillis = timestampMillis,
        dateFormat = settings.dateFormat,
        relativeEnabled = settings.relativeTimestamps,
    )
}

@Composable
@ReadOnlyComposable
fun formatRelativeDateTime(timestampMillis: Long, settings: AppSettings): String {
    return LocalStrings.current.formatRelativeDateTime(
        timestampMillis = timestampMillis,
        dateFormat = settings.dateFormat,
        relativeEnabled = settings.relativeTimestamps,
    )
}

@Composable
fun desktopScrollbarStyle(): ScrollbarStyle {
    val unhover = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
    val hover = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    return remember(unhover, hover) {
        ScrollbarStyle(
            minimalHeight = 44.dp,
            thickness = 8.dp,
            shape = RoundedCornerShape(4.dp),
            hoverDurationMillis = 150,
            unhoverColor = unhover,
            hoverColor = hover,
        )
    }
}

@Composable
fun BoxScope.DesktopVerticalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
) {
    VerticalScrollbar(
        adapter = adapter,
        style = desktopScrollbarStyle(),
        modifier = modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .padding(end = 2.dp, top = 2.dp, bottom = 2.dp),
    )
}

@Composable
fun BoxScope.DesktopVerticalScrollbar(
    scrollState: LazyListState,
    modifier: Modifier = Modifier,
) {
    DesktopVerticalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
    )
}

@Composable
fun BoxScope.DesktopVerticalScrollbar(
    scrollState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    DesktopVerticalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
    )
}

@Composable
fun BoxScope.DesktopVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    DesktopVerticalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
    )
}

@Composable
fun BoxScope.DesktopHorizontalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
) {
    HorizontalScrollbar(
        adapter = adapter,
        style = desktopScrollbarStyle(),
        modifier = modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
    )
}

@Composable
fun BoxScope.DesktopHorizontalScrollbar(
    scrollState: LazyListState,
    modifier: Modifier = Modifier,
) {
    DesktopHorizontalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
    )
}

@Composable
fun BoxScope.DesktopHorizontalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    DesktopHorizontalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
    )
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun pickFile(
    title: String,
    extensions: List<String> = emptyList(),
    saveMode: Boolean = false,
    defaultName: String = "",
): File? {
    val dialog = FileDialog(null as Frame?, title, if (saveMode) FileDialog.SAVE else FileDialog.LOAD)
    return try {
        if (defaultName.isNotBlank()) dialog.file = defaultName
        if (extensions.isNotEmpty()) {
            dialog.setFilenameFilter { _, name ->
                extensions.any { ext -> name.lowercase().endsWith(".$ext") }
            }
        }
        dialog.isVisible = true
        val file = dialog.file ?: return null
        val dir = dialog.directory ?: return null
        File(dir, file)
    } finally {
        dialog.dispose()
    }
}

fun pickFileAsync(
    title: String,
    extensions: List<String> = emptyList(),
    saveMode: Boolean = false,
    defaultName: String = "",
    onResult: (File?) -> Unit,
) {
    // Defer modal AWT FileDialog off the active Compose FlushCoroutineDispatcher stack to prevent re-entrancy crashes.
    SwingUtilities.invokeLater {
        val result = runCatching { pickFile(title, extensions, saveMode, defaultName) }.getOrNull()
        onResult(result)
    }
}

suspend fun pickFileSuspend(
    title: String,
    extensions: List<String> = emptyList(),
    saveMode: Boolean = false,
    defaultName: String = "",
): File? = suspendCancellableCoroutine { cont ->
    SwingUtilities.invokeLater {
        if (!cont.isActive) return@invokeLater
        val result = runCatching { pickFile(title, extensions, saveMode, defaultName) }.getOrNull()
        if (cont.isActive) cont.resume(result)
    }
}

fun pickDirectory(title: String): File? {
    val chooser = JFileChooser().apply {
        dialogTitle = title
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        isAcceptAllFileFilterUsed = false
    }
    val res = chooser.showOpenDialog(null)
    return if (res == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

fun pickDirectoryAsync(title: String, onResult: (File?) -> Unit) {
    // Defer modal JFileChooser off the active Compose FlushCoroutineDispatcher stack to prevent re-entrancy crashes.
    SwingUtilities.invokeLater {
        val result = runCatching { pickDirectory(title) }.getOrNull()
        onResult(result)
    }
}

fun openUrlInBrowser(url: String) {
    runCatching {
        java.awt.Desktop.getDesktop().browse(java.net.URI(url))
    }
}

private const val ANI_LOGO_PATH =
    "m100.5,699.8c27.7,-16.5 248.4,-124.3 432,-237.3 47.2,-29 80.7,-104.7 77.9,-164.1 " +
        "-4.2,-88.6 -36.9,-93 -33.7,-153.8 -15.4,31.6 -32.7,57.1 -26.5,125.5 1.7,-21.6 " +
        "21.2,-59.1 31.6,-26.7 26.6,143.4 -104.3,205.4 -130.3,205.5 118.4,-134.3 59.7,-273.7 " +
        "110.6,-310.4 -16.8,4 -65.7,-12 -76,75.1 -11.4,133.1 -40.3,146.8 -77,181.1 41.7,-44.9 " +
        "57.4,-114.4 61.6,-198.3 1.6,-31.3 11.3,-41.1 28.7,-53.9 -41.8,6.1 -72.8,29.5 -78.6,63.4 " +
        "-15.4,90 -26.6,109.8 -62.6,138 55,-76 33.4,-140.8 26,-164.5 -1.5,50.1 -14.1,77.5 " +
        "-41,99.3 17.1,-27.5 20.3,-64.8 18.5,-98.7 -13.2,45.9 -61.1,45.6 -89.1,51.2 -158.5,31.9 " +
        "-125.1,200.9 -114.2,220.4 48.1,-77.8 108,-65.1 124.8,-50.2 -14.4,58.2 -16.8,106.9 " +
        "73.2,113.3l-166.9,106.8 -0.3,-67.3z"

val AnimetailLogoVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "AnimetailLogo",
        defaultWidth = 64.dp,
        defaultHeight = 64.dp,
        viewportWidth = 700f,
        viewportHeight = 800f,
    ).addPath(
        pathData = PathParser().parsePathString(ANI_LOGO_PATH).toNodes(),
        fill = SolidColor(Color.Black),
    ).build()
}

@Composable
fun LogoHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = AnimetailLogoVector,
            contentDescription = "Animetail",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 32.dp).size(64.dp),
        )
        HorizontalDivider()
    }
}

@Composable
fun CountPill(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f),
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchTopAppBar(
    title: String,
    countBadge: Int? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    searchPlaceholder: String? = null,
    initialSearchExpanded: Boolean = false,
    onSearchSubmit: ((String) -> Unit)? = null,
    onCloseSearch: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    actionModeCount: Int = 0,
    onCancelActionMode: (() -> Unit)? = null,
    actionModeActions: @Composable RowScope.() -> Unit = {},
) {
    val resolvedSearchPlaceholder = searchPlaceholder ?: stringRes("action_search_hint", "Search…")
    val cancelDesc = stringRes("action_cancel", "Cancel")
    val backDesc = stringRes("action_bar_up_description", "Navigate up")
    val clearDesc = stringRes("desktop_clear", "Clear")
    val searchDesc = stringRes("action_search", "Search")
    var searchExpanded by remember { mutableStateOf(initialSearchExpanded) }
    val focusRequester = remember { FocusRequester() }
    val inActionMode = actionModeCount > 0 && onCancelActionMode != null

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val containerColor = if (inActionMode) {
        MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
    } else {
        MaterialTheme.colorScheme.surface
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            when {
                inActionMode -> IconButton(onClick = { onCancelActionMode?.invoke() }) {
                    Icon(MaterialSymbols.Rounded.Close, contentDescription = cancelDesc)
                }

                searchExpanded && onSearchQueryChange != null -> IconButton(
                    onClick = {
                        if (onCloseSearch != null) {
                            onCloseSearch()
                        } else {
                            onSearchQueryChange("")
                            searchExpanded = false
                        }
                    },
                ) {
                    Icon(MaterialSymbols.AutoMirroredRounded.ArrowBack, contentDescription = backDesc)
                }

                navigationIcon != null -> navigationIcon()
            }
        },
        title = {
            when {
                inActionMode -> Text(
                    text = actionModeCount.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )

                searchExpanded && onSearchQueryChange != null -> {
                    val value = searchQuery.orEmpty()
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = resolvedSearchPlaceholder,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSearchSubmit?.invoke(value) },
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                }

                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (countBadge != null) {
                        CountPill(text = countBadge.toString(), fontSize = 12.sp)
                    }
                }
            }
        },
        actions = {
            when {
                inActionMode -> actionModeActions()

                searchExpanded && onSearchQueryChange != null -> {
                    if (!searchQuery.isNullOrEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(MaterialSymbols.Rounded.Close, contentDescription = clearDesc)
                        }
                    }
                }

                else -> {
                    if (onSearchQueryChange != null) {
                        IconButton(onClick = { searchExpanded = true }) {
                            Icon(MaterialSymbols.Rounded.Search, contentDescription = searchDesc)
                        }
                    }
                    actions()
                }
            }
        },
    )
}

@Composable
fun BadgeGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun BadgeBox(
    text: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(color)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun BadgeIconBox(
    icon: ImageVector,
    color: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(color)
            .padding(horizontal = 3.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(12.dp),
        )
    }
}

@Composable
fun ItemCoverBook(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x1F888888)),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Default.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun ItemCoverSquare(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x1F888888)),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Default.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ListGroupHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    AndroidListGroupHeader(
        text = text,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun DotSeparatorText(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    Text(
        text = " • ",
        maxLines = 1,
        color = color,
        modifier = modifier,
    )
}

@Composable
fun PreferenceGroupHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
    )
}

@Composable
fun BasePreferenceWidget(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val contentAlpha = if (enabled) 1f else DISABLED_ALPHA
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val hoverBg by animateColorAsState(
        if (isHovered && onClick != null && enabled) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        } else {
            Color.Transparent
        },
    )
    val rowModifier = Modifier
        .fillMaxWidth()
        .background(hoverBg)
        .hoverable(interaction)
        .then(
            if (onClick != null && enabled) {
                Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
            } else {
                Modifier
            },
        )
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .alpha(contentAlpha)
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 24.dp).size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(16.dp))
            trailing()
        }
    }
}

@Composable
fun TextPreferenceWidget(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    BasePreferenceWidget(
        title = title,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        onClick = onClick,
        trailing = trailing,
    )
}

@Composable
fun SwitchPreferenceWidget(
    title: String,
    checked: Boolean,
    onCheckedChanged: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    BasePreferenceWidget(
        title = title,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        onClick = { onCheckedChanged(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChanged else null,
                enabled = enabled,
            )
        },
    )
}

@Composable
fun <T> ListPreferenceWidget(
    title: String,
    selectedValue: T,
    entries: List<Pair<T, String>>,
    onValueSelected: (T) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    var showDialog by remember { mutableStateOf(false) }
    val activeLabel = entries.firstOrNull { it.first == selectedValue }?.second.orEmpty()
    TextPreferenceWidget(
        title = title,
        subtitle = subtitle ?: activeLabel,
        icon = icon,
        enabled = enabled,
        onClick = { showDialog = true },
    )
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    entries.forEach { (value, label) ->
                        val selected = value == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showDialog = false
                                    onValueSelected(value)
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }
}

@Composable
fun EditTextPreferenceWidget(
    title: String,
    value: String,
    onValueConfirm: (String) -> Unit,
    subtitle: String? = null,
    placeholder: String = "",
    icon: ImageVector? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
) {
    var showDialog by remember { mutableStateOf(false) }
    val displaySub = subtitle ?: if (isPassword && value.isNotBlank()) "••••••" else value.ifBlank { placeholder }
    TextPreferenceWidget(
        title = title,
        subtitle = displaySub.takeIf { it.isNotBlank() },
        icon = icon,
        enabled = enabled,
        onClick = { showDialog = true },
    )
    if (showDialog) {
        var draft by remember(value) { mutableStateOf(value) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = if (placeholder.isNotBlank()) {
                        { Text(placeholder) }
                    } else {
                        null
                    },
                    singleLine = singleLine,
                    minLines = if (singleLine) 1 else 4,
                    maxLines = if (singleLine) 1 else 10,
                    visualTransformation = if (isPassword) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        onValueConfirm(draft)
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }
}

@Composable
fun SliderPreferenceWidget(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
