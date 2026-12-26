package eu.kanade.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter

/**
 * Desktop counterpart of Android's animated vector painter: switches cleanly between [enter]
 * and [exit] Compose [ImageVector]s without requiring Android's `animation-graphics` artifact.
 */
@Composable
fun rememberAnimatedVectorPainter(
    enter: ImageVector,
    exit: ImageVector,
    atEnd: Boolean,
): Painter = rememberVectorPainter(if (atEnd) enter else exit)
