package tachiyomi.data.custombutton

import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.domain.custombuttons.model.CustomButtonUpdate
import tachiyomi.domain.custombuttons.repository.CustomButtonRepository

class CustomButtonRepositoryImpl(
    private val db: DesktopDatabase,
) : CustomButtonRepository {

    override fun subscribeAll(): Flow<List<CustomButton>> =
        db.changes.map { getAll() }

    override suspend fun getAll(): List<CustomButton> =
        db.getCustomButtons().map { it.toDomain() }

    override suspend fun insertCustomButton(
        name: String,
        sortIndex: Long,
        content: String,
        longPressContent: String,
        onStartup: String,
    ) {
        db.upsertCustomButton(
            CustomButtonItem(
                name = name,
                isFavorite = false,
                sortIndex = sortIndex,
                content = content,
                longPressContent = longPressContent,
                onStartup = onStartup,
            ),
        )
    }

    override suspend fun updatePartialCustomButton(update: CustomButtonUpdate) {
        val current = db.getCustomButtons().firstOrNull { it.id == update.id } ?: return
        db.upsertCustomButton(
            current.copy(
                name = update.name ?: current.name,
                isFavorite = update.isFavorite ?: current.isFavorite,
                sortIndex = update.sortIndex ?: current.sortIndex,
                content = update.content ?: current.content,
                longPressContent = update.longPressContent ?: current.longPressContent,
                onStartup = update.onStartup ?: current.onStartup,
            ),
        )
    }

    override suspend fun updatePartialCustomButtons(updates: List<CustomButtonUpdate>) {
        updates.forEach { updatePartialCustomButton(it) }
    }

    override suspend fun deleteCustomButton(customButtonId: Long) {
        db.deleteCustomButton(customButtonId)
    }

    private fun CustomButtonItem.toDomain() = CustomButton(
        id = id,
        name = name,
        isFavorite = isFavorite,
        sortIndex = sortIndex,
        content = content,
        longPressContent = longPressContent,
        onStartup = onStartup,
    )
}
