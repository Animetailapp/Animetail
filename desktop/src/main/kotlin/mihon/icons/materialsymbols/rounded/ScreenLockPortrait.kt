package mihon.icons.materialsymbols.rounded

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.Rounded.ScreenLockPortrait: ImageVector
    get() {
        if (_ScreenLockPortrait != null) {
            return _ScreenLockPortrait!!
        }
        _ScreenLockPortrait = ImageVector.Builder(
            name = "Rounded.ScreenLockPortrait",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(280f, 920f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(200f, 840f)
                verticalLineToRelative(-720f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(280f, 40f)
                horizontalLineToRelative(400f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(760f, 120f)
                verticalLineToRelative(124f)
                quadToRelative(18f, 7f, 29f, 22f)
                reflectiveQuadToRelative(11f, 34f)
                verticalLineToRelative(80f)
                quadToRelative(0f, 19f, -11f, 34f)
                reflectiveQuadToRelative(-29f, 22f)
                verticalLineToRelative(404f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(680f, 920f)
                lineTo(280f, 920f)
                close()
                moveTo(280f, 840f)
                horizontalLineToRelative(400f)
                verticalLineToRelative(-720f)
                lineTo(280f, 120f)
                verticalLineToRelative(720f)
                close()
                moveTo(280f, 840f)
                verticalLineToRelative(-720f)
                verticalLineToRelative(720f)
                close()
                moveTo(394f, 640f)
                horizontalLineToRelative(172f)
                quadToRelative(14f, 0f, 24f, -10f)
                reflectiveQuadToRelative(10f, -24f)
                verticalLineToRelative(-132f)
                quadToRelative(0f, -14f, -10f, -24f)
                reflectiveQuadToRelative(-24f, -10f)
                horizontalLineToRelative(-6f)
                verticalLineToRelative(-40f)
                quadToRelative(0f, -33f, -23.5f, -56.5f)
                reflectiveQuadTo(480f, 320f)
                quadToRelative(-33f, 0f, -56.5f, 23.5f)
                reflectiveQuadTo(400f, 400f)
                verticalLineToRelative(40f)
                horizontalLineToRelative(-6f)
                quadToRelative(-14f, 0f, -24f, 10f)
                reflectiveQuadToRelative(-10f, 24f)
                verticalLineToRelative(132f)
                quadToRelative(0f, 14f, 10f, 24f)
                reflectiveQuadToRelative(24f, 10f)
                close()
                moveTo(440f, 440f)
                verticalLineToRelative(-40f)
                quadToRelative(0f, -17f, 11.5f, -28.5f)
                reflectiveQuadTo(480f, 360f)
                quadToRelative(17f, 0f, 28.5f, 11.5f)
                reflectiveQuadTo(520f, 400f)
                verticalLineToRelative(40f)
                horizontalLineToRelative(-80f)
                close()
            }
        }.build()

        return _ScreenLockPortrait!!
    }

@Suppress("ObjectPropertyName")
private var _ScreenLockPortrait: ImageVector? = null
