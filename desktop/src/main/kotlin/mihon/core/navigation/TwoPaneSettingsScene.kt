package mihon.core.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata
import tachiyomi.presentation.core.components.TwoPanelBox

val LocalBackButtonVisibility = compositionLocalOf { true }

/**
 * Pure-CMP desktop adaptation of Android `TwoPaneSettingsScene` using `TwoPanelBox`.
 */
data class TwoPaneSettingsScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    val firstEntry: NavEntry<T>,
    val secondEntry: NavEntry<T>,
    private val detailDepth: Int,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOf(firstEntry, secondEntry)
    override val content: @Composable () -> Unit = {
        TwoPanelBox(
            startContent = { firstEntry.Content() },
            endContent = {
                CompositionLocalProvider(LocalBackButtonVisibility provides false) {
                    AnimatedContent(
                        targetState = secondEntry to detailDepth,
                        contentKey = { (entry) -> entry.contentKey },
                        transitionSpec = {
                            val forward = targetState.second >= initialState.second
                            val sign = if (forward) 1 else -1
                            (slideInHorizontally { it / 8 * sign } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 8 * sign } + fadeOut())
                        },
                        label = "TwoPaneSettingsDetail",
                    ) { (entry) ->
                        entry.Content()
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    companion object {
        fun listPane() = metadata {
            put(ListKey, true)
        }

        fun fullScreen() = metadata {
            put(FullScreenKey, true)
        }
    }

    object ListKey : NavMetadataKey<Boolean>

    object FullScreenKey : NavMetadataKey<Boolean>
}

@Composable
fun <T : Any> rememberTwoPaneSettingsSceneStrategy(isTabletUi: Boolean = true): TwoPaneSettingsSceneStrategy<T> {
    return remember(isTabletUi) {
        TwoPaneSettingsSceneStrategy(isTabletUi)
    }
}

class TwoPaneSettingsSceneStrategy<T : Any>(val isTabletUi: Boolean) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isTabletUi) {
            return null
        }

        val detailEntry =
            entries.lastOrNull()?.takeUnless { TwoPaneSettingsScene.ListKey in it.metadata } ?: return null
        val listEntry = entries.findLast { TwoPaneSettingsScene.ListKey in it.metadata } ?: return null
        val details = entries.subList(entries.lastIndexOf(listEntry) + 1, entries.size)
        if (details.any { TwoPaneSettingsScene.FullScreenKey in it.metadata }) return null

        val sceneKey = listEntry.contentKey
        val popped = if (entries[entries.lastIndex - 1] === listEntry) 2 else 1

        return TwoPaneSettingsScene(
            key = sceneKey,
            previousEntries = entries.dropLast(popped),
            firstEntry = listEntry,
            secondEntry = detailEntry,
            detailDepth = details.size,
        )
    }
}
