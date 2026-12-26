package eu.kanade.presentation.more.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.settings.widget.AppThemeModeOption
import eu.kanade.presentation.more.settings.widget.AppThemeModePreferenceWidget
import tachiyomi.presentation.core.components.material.padding

internal class ThemeStep(
    private val currentMode: AppThemeModeOption,
    private val onModeChange: (AppThemeModeOption) -> Unit,
) : OnboardingStep {
    override val isComplete: Boolean = true

    @Composable
    override fun Content() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MaterialTheme.padding.medium),
        ) {
            Text(
                text = stringRes("pref_category_theme", "Theme"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
            )
            AppThemeModePreferenceWidget(
                value = currentMode,
                onItemClick = onModeChange,
            )
        }
    }
}
