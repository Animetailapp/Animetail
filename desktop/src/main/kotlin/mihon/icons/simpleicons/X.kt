package mihon.icons.simpleicons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("UnusedReceiverParameter")
val SimpleIcons.X: ImageVector
    get() {
        if (_X != null) {
            return _X!!
        }
        _X = ImageVector.Builder(
            name = "X",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.234f, 10.162f)
                lineTo(22.977f, 0f)
                horizontalLineToRelative(-2.072f)
                lineToRelative(-7.591f, 8.824f)
                lineTo(7.251f, 0f)
                lineTo(0.258f, 0f)
                lineToRelative(9.168f, 13.343f)
                lineTo(0.258f, 24f)
                lineTo(2.33f, 24f)
                lineToRelative(8.016f, -9.318f)
                lineTo(16.749f, 24f)
                horizontalLineToRelative(6.993f)
                close()
                moveTo(11.397f, 13.461f)
                lineTo(10.468f, 12.132f)
                lineTo(3.076f, 1.56f)
                horizontalLineToRelative(3.182f)
                lineToRelative(5.965f, 8.532f)
                lineToRelative(0.929f, 1.329f)
                lineToRelative(7.754f, 11.09f)
                horizontalLineToRelative(-3.182f)
                close()
            }
        }.build()

        return _X!!
    }

@Suppress("ObjectPropertyName")
private var _X: ImageVector? = null
