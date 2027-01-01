package mihon.icons.materialsymbols.rounded

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.Rounded.ViewModule: ImageVector
    get() {
        if (_ViewModule != null) {
            return _ViewModule!!
        }
        _ViewModule = ImageVector.Builder(
            name = "Rounded.ViewModule",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(627f, 440f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(627f, 280f)
                verticalLineToRelative(160f)
                close()
                moveTo(413f, 440f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(413f, 280f)
                verticalLineToRelative(160f)
                close()
                moveTo(200f, 440f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(200f, 280f)
                verticalLineToRelative(160f)
                close()
                moveTo(200f, 680f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(200f, 520f)
                verticalLineToRelative(160f)
                close()
                moveTo(413f, 680f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(413f, 520f)
                verticalLineToRelative(160f)
                close()
                moveTo(627f, 680f)
                horizontalLineToRelative(133f)
                verticalLineToRelative(-160f)
                lineTo(627f, 520f)
                verticalLineToRelative(160f)
                close()
                moveTo(120f, 680f)
                verticalLineToRelative(-400f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(200f, 200f)
                horizontalLineToRelative(560f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(840f, 280f)
                verticalLineToRelative(400f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(760f, 760f)
                lineTo(200f, 760f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(120f, 680f)
                close()
            }
        }.build()

        return _ViewModule!!
    }

@Suppress("ObjectPropertyName")
private var _ViewModule: ImageVector? = null
