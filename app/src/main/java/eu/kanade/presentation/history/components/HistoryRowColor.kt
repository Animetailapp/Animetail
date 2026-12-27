package eu.kanade.presentation.history.components

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** Background of a history row: [base], tinted while the row is selected so its secondary text stays readable. */
internal fun ColorScheme.historyRowColor(base: Color, selected: Boolean): Color =
    if (selected) primary.copy(alpha = 0.2f).compositeOver(base) else base
