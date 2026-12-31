package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/** Always dark over white, as many cameras can't read it with the colors of a dark theme. */
@Composable
internal fun QrCode(text: String, contentDescription: String, modifier: Modifier = Modifier) {
    val modules = remember(text) {
        QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))
    }
    Canvas(
        modifier
            .aspectRatio(1f)
            .background(Color.White, RoundedCornerShape(20.dp))
            .padding(18.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val side = size.width / modules.width
        for (y in 0 until modules.height) {
            for (x in 0 until modules.width) {
                // A bit larger than its place, or thin lines show up between them.
                if (modules[x, y]) drawRect(Color.Black, Offset(x * side, y * side), Size(side + .5f, side + .5f))
            }
        }
    }
}
