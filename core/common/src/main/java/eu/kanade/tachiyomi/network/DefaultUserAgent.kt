package eu.kanade.tachiyomi.network

import android.webkit.WebView

// Some vendors number their WebView on their own (Huawei's is 14, 15...), which says nothing about its Chromium.
private const val OLDEST_CHROMIUM_VERSION = 80

private const val FALLBACK_CHROME_VERSION = 133

/**
 * The user agent Chrome would send with the installed WebView's version. Cloudflare ties a clearance to the user agent
 * that solved the challenge, and rejects one that claims a different version than the WebView's.
 */
internal fun installedWebViewUserAgent(): String {
    val webView = runCatching { WebView.getCurrentWebViewPackage() }.getOrNull()
    return chromeUserAgent(webView?.versionName)
}

internal fun chromeUserAgent(webViewVersion: String?): String {
    val version = webViewVersion?.substringBefore('.')?.toIntOrNull()
        ?.takeIf { it >= OLDEST_CHROMIUM_VERSION }
        ?: FALLBACK_CHROME_VERSION
    return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/$version.0.0.0 Mobile Safari/537.36"
}
