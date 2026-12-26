package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

enum class AppThemeModeOption(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

@Composable
internal fun AppThemeModePreferenceWidget(
    value: AppThemeModeOption,
    onItemClick: (AppThemeModeOption) -> Unit,
) {
    val options = listOf(
        AppThemeModeOption.SYSTEM to stringRes("theme_system", "Follow system"),
        AppThemeModeOption.LIGHT to stringRes("theme_light", "Light"),
        AppThemeModeOption.DARK to stringRes("theme_dark", "Dark"),
    )
    BasePreferenceWidget(
        subcomponent = {
            MultiChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrefsHorizontalPadding),
            ) {
                options.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        checked = mode == value,
                        onCheckedChange = { onItemClick(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index,
                            options.size,
                        ),
                    ) {
                        Text(label)
                    }
                }
            }
        },
    )
}
