package mihon.core.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

val LocalNavigator = compositionLocalOf<Navigator> {
    error("LocalNavigator not initialized!")
}

internal val LocalNavAnimatedContentScope = compositionLocalOf<AnimatedContentScope?> { null }

/**
 * Scene abstraction matching AndroidX Navigation 3 `Scene` for pure-CMP desktop navigation.
 */
interface Scene<T : Any> {
    val key: Any
    val previousEntries: List<NavEntry<T>>
    val entries: List<NavEntry<T>>
    val content: @Composable () -> Unit
}

interface OverlayScene<T : Any> : Scene<T> {
    val overlaidEntries: List<NavEntry<T>>
}

class SceneStrategyScope<T : Any>

fun interface SceneStrategy<T : Any> {
    fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>?
}

private data class SinglePaneScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    private val entry: NavEntry<T>,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    override val content: @Composable () -> Unit = { entry.Content() }
}

/**
 * Pure-CMP desktop back stack manager matching Android `mihon.core.navigation.Navigator`.
 */
@Stable
class Navigator internal constructor(internal val backStack: NavBackStack<NavKey>) {

    val routes: List<NavKey> get() = backStack

    val current: NavKey get() = backStack.last()

    val previous: NavKey? get() = backStack.getOrNull(backStack.lastIndex - 1)

    val canPop: Boolean get() = backStack.size > 1

    fun push(route: NavKey) {
        if (current != route) backStack.add(route)
    }

    fun pop(): Boolean {
        if (!canPop) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun replace(route: NavKey) {
        pop()
        push(route)
    }

    fun popTo(predicate: (NavKey) -> Boolean): Boolean {
        val index = backStack.indexOfLast(predicate)
        if (index == -1) return false
        while (backStack.lastIndex > index) backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun popToRoot() {
        while (pop()) Unit
    }

    fun replaceAll(route: NavKey) {
        popToRoot()
        push(route)
    }
}

@Composable
fun rememberNavigator(root: NavKey): Navigator {
    val backStack = rememberNavBackStack(root)
    return remember(backStack) { Navigator(backStack) }
}

@Composable
fun NavigatorDisplay(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    entryDecorators: List<NavEntryDecorator<NavKey>> = emptyList(),
    sceneStrategies: List<SceneStrategy<NavKey>> = emptyList(),
    transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        fadeIn() togetherWith fadeOut()
    },
    entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
    val routes = navigator.backStack.toList()
    val navEntries = remember(routes) {
        val counts = mutableMapOf<Any, Int>()
        routes.map { route ->
            val entry = entryProvider(route)
            val count = (counts[entry.contentKey] ?: 0) + 1
            counts[entry.contentKey] = count
            if (count == 1) return@map entry
            NavEntry(route, contentKey = "${entry.contentKey}#$count", metadata = entry.metadata) { entry.Content() }
        }
    }

    val allDecorators = remember(entryDecorators) {
        entryDecorators
    }
    val leavingDecorator = rememberLeavingEntryInputNavEntryDecorator<NavKey>()
    val decoratedEntries = remember(navEntries, allDecorators, leavingDecorator) {
        val chain = allDecorators + leavingDecorator
        navEntries.map { entry ->
            chain.fold(entry) { acc, decorator ->
                NavEntry(acc.key, acc.contentKey, acc.metadata) {
                    decorator.Decorate(acc)
                }
            }
        }
    }

    val scope = remember { SceneStrategyScope<NavKey>() }
    val scene: Scene<NavKey> = sceneStrategies.firstNotNullOfOrNull { strategy ->
        with(strategy) { scope.calculateScene(decoratedEntries) }
    } ?: SinglePaneScene(
        key = decoratedEntries.last().contentKey,
        previousEntries = decoratedEntries.dropLast(1),
        entry = decoratedEntries.last(),
    )

    Box(modifier = modifier) {
        if (scene is OverlayScene<NavKey> && scene.overlaidEntries.isNotEmpty()) {
            scene.overlaidEntries.last().Content()
        }
        AnimatedContent(
            targetState = scene,
            contentKey = { it.key },
            transitionSpec = transitionSpec,
            label = "NavigatorDisplay",
        ) { targetScene ->
            CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
                targetScene.content()
            }
        }
    }
}

internal fun EnterExitState.isLeaving(): Boolean = this == EnterExitState.PostExit
