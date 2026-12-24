package com.animetail.desktop.player

import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO

/**
 * Copies raster images (PNG/JPEG/BMP/etc.) directly into the system clipboard as native image data.
 */
object ClipboardImageHelper {

    private class ImageTransferable(private val image: Image) : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = DataFlavor.imageFlavor.equals(flavor)

        override fun getTransferData(flavor: DataFlavor): Any {
            if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
            return image
        }
    }

    fun copyImageFile(file: File): Boolean = runCatching {
        if (!file.exists() || !file.isFile) return@runCatching false
        val buffered = ImageIO.read(file) ?: return@runCatching false
        Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageTransferable(buffered), null)
        true
    }.getOrDefault(false)

    fun copyImageBytes(bytes: ByteArray): Boolean = runCatching {
        if (bytes.isEmpty()) return@runCatching false
        val buffered = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching false
        Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageTransferable(buffered), null)
        true
    }.getOrDefault(false)
}
