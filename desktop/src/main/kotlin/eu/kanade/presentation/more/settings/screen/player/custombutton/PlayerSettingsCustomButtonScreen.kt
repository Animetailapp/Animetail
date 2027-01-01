package eu.kanade.presentation.more.settings.screen.player.custombutton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import eu.kanade.presentation.more.settings.screen.player.custombutton.components.CustomButtonCreateDialog
import eu.kanade.presentation.more.settings.screen.player.custombutton.components.CustomButtonDeleteDialog
import eu.kanade.presentation.more.settings.screen.player.custombutton.components.CustomButtonEditDialog
import eu.kanade.presentation.more.settings.screen.player.custombutton.components.CustomButtonScreen

@Composable
fun PlayerSettingsCustomButtonScreen(
    screenModel: PlayerSettingsCustomButtonScreenModel,
    navigateUp: () -> Unit,
) {
    val state by screenModel.state.collectAsState()

    CustomButtonScreen(
        state = state,
        onClickCreate = { screenModel.showDialog(CustomButtonDialog.Create) },
        onClickFavorite = { btn -> screenModel.toggleFavorite(btn.id) },
        onClickEdit = { btn -> screenModel.showDialog(CustomButtonDialog.Edit(btn)) },
        onClickDelete = { btn -> screenModel.showDialog(CustomButtonDialog.Delete(btn)) },
        navigateUp = navigateUp,
    )

    val dialog = (state as? CustomButtonScreenState.Success)?.dialog
    when (dialog) {
        CustomButtonDialog.Create -> {
            CustomButtonCreateDialog(
                onDismissRequest = screenModel::dismissDialog,
                onCreate = screenModel::createCustomButton,
            )
        }

        is CustomButtonDialog.Edit -> {
            CustomButtonEditDialog(
                button = dialog.customButton,
                onDismissRequest = screenModel::dismissDialog,
                onEdit = { name, content, longPress, startup ->
                    screenModel.editCustomButton(dialog.customButton.id, name, content, longPress, startup)
                },
            )
        }

        is CustomButtonDialog.Delete -> {
            CustomButtonDeleteDialog(
                button = dialog.customButton,
                onDismissRequest = screenModel::dismissDialog,
                onDelete = { screenModel.deleteCustomButton(dialog.customButton.id) },
            )
        }

        null -> Unit
    }
}
