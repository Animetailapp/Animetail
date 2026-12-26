package eu.kanade.tachiyomi.util.system

/**
 * On Windows desktop, accent color extraction via DWM is available through `MonetColorScheme`.
 */
val DeviceUtil.isDynamicColorAvailable: Boolean by lazy {
    System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
}
