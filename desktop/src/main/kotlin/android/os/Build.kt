package android.os

object Build {
    object VERSION {
        @JvmField
        val SDK_INT: Int = 35

        @JvmField
        val RELEASE: String = "15"
    }

    @JvmField
    val MODEL: String = "Desktop"

    @JvmField
    val MANUFACTURER: String = "Animetail"

    @JvmField
    val BRAND: String = "Animetail"

    @JvmField
    val DEVICE: String = "desktop"

    @JvmField
    val PRODUCT: String = "animetail-desktop"

    @JvmField
    val SUPPORTED_ABIS: Array<String> = arrayOf(System.getProperty("os.arch") ?: "x86_64")
}
