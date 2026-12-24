package eu.kanade.tachiyomi.util.system

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BarcodeDetectionCallTest {

    private fun isBarcodeDetectionCall(className: String, methodName: String) = WebViewUtil.isBarcodeDetectionCall(
        arrayOf(
            StackTraceElement("eu.kanade.tachiyomi.App", "getPackageName", "App.kt", 1),
            StackTraceElement(className, methodName, null, -1),
        ),
    )

    @Test
    fun `barcode detection is recognized`() {
        assertTrue(isBarcodeDetectionCall(INTERFACE_REGISTRAR, "bindBarcodeDetectionProvider"))
    }

    @Test
    fun `face and text detection keep the real package name`() {
        assertFalse(isBarcodeDetectionCall(INTERFACE_REGISTRAR, "bindFaceDetectionProvider"))
        assertFalse(isBarcodeDetectionCall(INTERFACE_REGISTRAR, "bindTextDetection"))
    }

    @Test
    fun `the same method of another class keeps the real package name`() {
        assertFalse(isBarcodeDetectionCall("org.example.Scanner", "bindBarcodeDetectionProvider"))
    }

    private companion object {
        const val INTERFACE_REGISTRAR = "org.chromium.shape_detection.InterfaceRegistrar"
    }
}
