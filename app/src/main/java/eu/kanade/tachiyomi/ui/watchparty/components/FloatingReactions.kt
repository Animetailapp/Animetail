package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import eu.kanade.tachiyomi.data.watchparty.PartyReaction
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import kotlinx.coroutines.flow.collect
import mihon.app.di.appGraph
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.util.collectAsState
import kotlin.random.Random

private class RisingReaction(val id: Long, val reaction: PartyReaction, val shift: Float)

/** Each reaction rises and fades, without taking touches from what is below. */
@Composable
internal fun FloatingReactions(
    manager: WatchPartyManager,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.watchPartyPreferences }
    val isShown by remember { preferences.showReactions() }.collectAsState()
    val seconds by remember { preferences.reactionSeconds() }.collectAsState()
    if (!isShown) return
    val rising = remember { mutableStateListOf<RisingReaction>() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(manager, lifecycle) {
        var nextId = 0L
        // Nothing moves behind the player, so the ones already seen there would rise all at once on the way back.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            rising.clear()
            manager.reactions.collect {
                if (rising.size >= MAX_REACTIONS) rising.removeAt(0)
                rising += RisingReaction(nextId++, it, shift = Random.nextFloat())
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.BottomEnd) {
        rising.forEach { item ->
            key(item.id) { Reaction(item, seconds * 1_000, onEnd = { rising.remove(item) }) }
        }
    }
}

@Composable
private fun Reaction(item: RisingReaction, durationMillis: Int, onEnd: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis, easing = LinearOutSlowInEasing))
        onEnd()
    }
    Column(
        modifier = Modifier.graphicsLayer {
            translationY = -RISE.toPx() * progress.value
            translationX = -SPREAD.toPx() * item.shift
            alpha = ((1 - progress.value) * 2).coerceAtMost(1f)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(item.reaction.emoji, style = MaterialTheme.typography.displaySmall)
        // It may be over the video, the panel or the room.
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = .8f)) {
            Text(
                text = item.reaction.participantName,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

private val RISE = 220.dp
private val SPREAD = 72.dp
private const val MAX_REACTIONS = 12
