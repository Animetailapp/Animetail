package eu.kanade.tachiyomi.ui.player.cast

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.CastManager
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CastMiniController(
    castManager: CastManager,
    modifier: Modifier = Modifier,
    onControllerClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentMedia by castManager.currentMedia.collectAsState()
    val isPlaying by castManager.isPlaying.collectAsState()
    val currentPosition by castManager.positionSeconds.collectAsState()
    val duration by castManager.durationSeconds.collectAsState()

    CastMiniBar(
        title = currentMedia?.title.orEmpty(),
        subtitle = currentMedia?.subtitle.orEmpty(),
        thumbnail = currentMedia?.thumbnail,
        isPlaying = isPlaying,
        positionSeconds = currentPosition,
        durationSeconds = duration,
        onClick = {
            val direct = castManager.backend == CastBackend.DIRECT
            openCastControls(context, direct)
            if (!direct) (context as? ComponentActivity)?.overrideOpenTransition()
        },
        onPrevious = castManager::previousVideo,
        onSeekBack = { castManager.seekRelative(-10) },
        onTogglePlay = castManager::togglePlayPause,
        onSeekForward = { castManager.seekRelative(10) },
        onNext = castManager::nextVideo,
        modifier = modifier,
        onControllerClick = onControllerClick,
    )
}

private fun ComponentActivity.overrideOpenTransition() {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_OPEN, R.anim.fade_in, R.anim.slide_out_up)
    } else {
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_up)
    }
}
