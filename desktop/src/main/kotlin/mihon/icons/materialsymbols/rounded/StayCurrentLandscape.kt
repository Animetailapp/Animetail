package mihon.icons.materialsymbols.rounded

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.Rounded.StayCurrentLandscape: ImageVector
    get() {
        if (_StayCurrentLandscape != null) {
            return _StayCurrentLandscape!!
        }
        _StayCurrentLandscape = ImageVector.Builder(
            name = "Rounded.StayCurrentLandscape",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(120f, 760f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(40f, 680f)
                verticalLineToRelative(-400f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(120f, 200f)
                horizontalLineToRelative(124f)
                quadToRelative(7f, -18f, 22f, -29f)
                reflectiveQuadToRelative(34f, -11f)
                horizontalLineToRelative(80f)
                quadToRelative(19f, 0f, 34f, 11f)
                reflectiveQuadToRelative(22f, 29f)
                horizontalLineToRelative(404f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(920f, 280f)
                verticalLineToRelative(400f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(840f, 760f)
                lineTo(120f, 760f)
                close()
                moveTo(840f, 680f)
                verticalLineToRelative(-400f)
                lineTo(120f, 280f)
                verticalLineToRelative(400f)
                horizontalLineToRelative(720f)
                close()
                moveTo(120f, 280f)
                verticalLineToRelative(400f)
                verticalLineToRelative(-400f)
                close()
                moveTo(228.5f, 508.5f)
                quadTo(240f, 497f, 240f, 480f)
                reflectiveQuadToRelative(-11.5f, -28.5f)
                quadTo(217f, 440f, 200f, 440f)
                reflectiveQuadToRelative(-28.5f, 11.5f)
                quadTo(160f, 463f, 160f, 480f)
                reflectiveQuadToRelative(11.5f, 28.5f)
                quadTo(183f, 520f, 200f, 520f)
                reflectiveQuadToRelative(28.5f, -11.5f)
                close()
            }
        }.build()

        return _StayCurrentLandscape!!
    }

@Suppress("ObjectPropertyName")
private var _StayCurrentLandscape: ImageVector? = null
