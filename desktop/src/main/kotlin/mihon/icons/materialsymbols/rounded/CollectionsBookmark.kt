package mihon.icons.materialsymbols.rounded

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.Rounded.CollectionsBookmark: ImageVector
    get() {
        if (_CollectionsBookmark != null) {
            return _CollectionsBookmark!!
        }
        _CollectionsBookmark = ImageVector.Builder(
            name = "Rounded.CollectionsBookmark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(320f, 640f)
                horizontalLineToRelative(480f)
                verticalLineToRelative(-480f)
                horizontalLineToRelative(-80f)
                verticalLineToRelative(245f)
                quadToRelative(0f, 12f, -10f, 18f)
                reflectiveQuadToRelative(-20f, -1f)
                lineToRelative(-49f, -29f)
                quadToRelative(-10f, -6f, -21.5f, -6f)
                reflectiveQuadToRelative(-20.5f, 6f)
                lineToRelative(-49f, 29f)
                quadToRelative(-11f, 7f, -20.5f, 1f)
                reflectiveQuadToRelative(-9.5f, -18f)
                verticalLineToRelative(-245f)
                lineTo(320f, 160f)
                verticalLineToRelative(480f)
                close()
                moveTo(320f, 720f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(240f, 640f)
                verticalLineToRelative(-480f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(320f, 80f)
                horizontalLineToRelative(480f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(880f, 160f)
                verticalLineToRelative(480f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(800f, 720f)
                lineTo(320f, 720f)
                close()
                moveTo(160f, 880f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(80f, 800f)
                verticalLineToRelative(-520f)
                quadToRelative(0f, -17f, 11.5f, -28.5f)
                reflectiveQuadTo(120f, 240f)
                quadToRelative(17f, 0f, 28.5f, 11.5f)
                reflectiveQuadTo(160f, 280f)
                verticalLineToRelative(520f)
                horizontalLineToRelative(520f)
                quadToRelative(17f, 0f, 28.5f, 11.5f)
                reflectiveQuadTo(720f, 840f)
                quadToRelative(0f, 17f, -11.5f, 28.5f)
                reflectiveQuadTo(680f, 880f)
                lineTo(160f, 880f)
                close()
                moveTo(320f, 160f)
                verticalLineToRelative(480f)
                verticalLineToRelative(-480f)
                close()
                moveTo(520f, 405f)
                quadToRelative(0f, 12f, 9.5f, 18f)
                reflectiveQuadToRelative(20.5f, -1f)
                lineToRelative(49f, -29f)
                quadToRelative(9f, -6f, 20.5f, -6f)
                reflectiveQuadToRelative(21.5f, 6f)
                lineToRelative(49f, 29f)
                quadToRelative(10f, 7f, 20f, 1f)
                reflectiveQuadToRelative(10f, -18f)
                quadToRelative(0f, 12f, -10f, 18f)
                reflectiveQuadToRelative(-20f, -1f)
                lineToRelative(-49f, -29f)
                quadToRelative(-10f, -6f, -21.5f, -6f)
                reflectiveQuadToRelative(-20.5f, 6f)
                lineToRelative(-49f, 29f)
                quadToRelative(-11f, 7f, -20.5f, 1f)
                reflectiveQuadToRelative(-9.5f, -18f)
                close()
            }
        }.build()

        return _CollectionsBookmark!!
    }

@Suppress("ObjectPropertyName")
private var _CollectionsBookmark: ImageVector? = null
