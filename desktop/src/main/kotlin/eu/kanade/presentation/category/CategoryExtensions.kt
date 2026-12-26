package eu.kanade.presentation.category

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.i18n.stringRes

/**
 * Desktop counterpart of Android `CategoryExtensions.kt`.
 */
val CategoryItem.visualName: String
    @Composable
    get() = when {
        id == 0L -> stringRes("label_default", "Default")
        else -> name
    }

val CategoryItem.isSystemCategory: Boolean
    get() = id == 0L
