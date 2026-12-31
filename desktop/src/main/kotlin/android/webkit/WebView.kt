package android.webkit

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.WebSocket
import java.nio.file.Files
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

interface ValueCallback<T> {
    fun onReceiveValue(value: T)
}

interface WebResourceRequest {
    fun getUrl(): Uri
    fun isForMainFrame(): Boolean
    fun isRedirect(): Boolean
    fun hasGesture(): Boolean
    fun getMethod(): String
    fun getRequestHeaders(): Map<String, String>
}

open class WebResourceResponse @JvmOverloads constructor(
    open var mimeType: String? = null,
    open var encoding: String? = null,
    open var statusCode: Int = 200,
    open var reasonPhrase: String = "OK",
    open var responseHeaders: Map<String, String>? = null,
    open var data: InputStream? = null,
) {
    constructor(mimeType: String?, encoding: String?, data: InputStream?) : this(
        mimeType = mimeType,
        encoding = encoding,
        statusCode = 200,
        reasonPhrase = "OK",
        responseHeaders = null,
        data = data,
    )
}

open class WebSettings {
    private var jsEnabled: Boolean = false
    private var domStorage: Boolean = false
    private var dbEnabled: Boolean = false
    private var wideViewPort: Boolean = false
    private var overviewMode: Boolean = false
    private var uaString: String = ""
    var javaScriptCanOpenWindowsAutomatically: Boolean = false
    var mediaPlaybackRequiresUserGesture: Boolean = true
    var mixedContentMode: Int = 0
    var cacheMode: Int = -1
    var allowFileAccess: Boolean = false
    var allowContentAccess: Boolean = false

    fun setJavaScriptEnabled(flag: Boolean) { jsEnabled = flag }
    fun setDomStorageEnabled(flag: Boolean) { domStorage = flag }
    fun setDatabaseEnabled(flag: Boolean) { dbEnabled = flag }
    fun setUseWideViewPort(use: Boolean) { wideViewPort = use }
    fun setLoadWithOverviewMode(overview: Boolean) { overviewMode = overview }
    fun setUserAgentString(ua: String?) { uaString = ua.orEmpty() }
    fun getUserAgentString(): String = uaString
    fun getJavaScriptEnabled(): Boolean = jsEnabled
    fun getDomStorageEnabled(): Boolean = domStorage
    fun getDatabaseEnabled(): Boolean = dbEnabled
    fun getUseWideViewPort(): Boolean = wideViewPort
    fun getLoadWithOverviewMode(): Boolean = overviewMode
}

open class WebChromeClient {
    open fun onProgressChanged(view: WebView?, newProgress: Int) = Unit
    open fun onReceivedTitle(view: WebView?, title: String?) = Unit
}

open class WebViewClient {
    open fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = null

    @Deprecated("Use WebResourceRequest overload")
    open fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? = null

    open fun onPageStarted(view: WebView, url: String?, favicon: Any?) = Unit
    open fun onPageFinished(view: WebView, url: String?) = Unit
    open fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false

    @Deprecated("Use WebResourceRequest overload")
    open fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = false
}

/**
 * Desktop JVM implementation of android.webkit.WebView backed by a headless
 * Chromium/Edge process controlled over Chrome DevTools Protocol (CDP).
 * Supports JS execution, DOM storage, custom User-Agent/headers, and live
 * network request interception via WebViewClient.shouldInterceptRequest.
 */
open class WebView(private val context: Context) {

    private val settings = WebSettings()
    @Volatile
    private var webViewClient: WebViewClient = WebViewClient()
    @Volatile
    private var webChromeClient: WebChromeClient? = null
    @Volatile
    private var currentUrl: String? = null

    private val destroyed = AtomicBoolean(false)
    private val nextId = AtomicInteger(1)
    private val pendingResults = ConcurrentHashMap<Int, CompletableFuture<JSONObject>>()
    private val worker: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "DesktopWebView-CDP").apply { isDaemon = true }
    }

    @Volatile
    private var browserProcess: Process? = null
    @Volatile
    private var profileDir: File? = null
    @Volatile
    private var webSocket: WebSocket? = null
    @Volatile
    private var wsReady: CompletableFuture<WebSocket>? = null
    @Volatile
    private var fetchEnabled = false

    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    open fun getContext(): Context = context
    open fun getSettings(): WebSettings = settings
    open fun getUrl(): String? = currentUrl

    open fun setWebViewClient(client: WebViewClient) {
        webViewClient = client
    }

    open fun setWebChromeClient(client: WebChromeClient?) {
        webChromeClient = client
    }

    open fun loadUrl(url: String) {
        loadUrl(url, emptyMap())
    }

    open fun loadUrl(url: String, additionalHttpHeaders: Map<String, String>) {
        if (destroyed.get()) return
        currentUrl = url
        worker.submit {
            runCatching {
                val ws = ensureSession()
                if (destroyed.get()) return@submit
                sendCommandAwait(ws, "Network.enable", JSONObject())
                sendCommandAwait(ws, "Page.enable", JSONObject())
                enableRequestInterception(ws)
                sendCommandAwait(
                    ws,
                    "Emulation.setScriptExecutionDisabled",
                    JSONObject().put("value", !settings.getJavaScriptEnabled()),
                )

                val ua = settings.getUserAgentString().trim().ifEmpty {
                    additionalHttpHeaders.entries
                        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                        ?.value
                        ?.trim()
                        .orEmpty()
                }
                if (ua.isNotEmpty()) {
                    sendCommandAwait(
                        ws,
                        "Network.setUserAgentOverride",
                        JSONObject().put("userAgent", ua),
                    )
                }

                val extraHeaders = JSONObject()
                additionalHttpHeaders.forEach { (k, v) ->
                    if (!k.equals("User-Agent", ignoreCase = true)) {
                        extraHeaders.put(k, v)
                    }
                }
                if (extraHeaders.length() > 0) {
                    sendCommandAwait(
                        ws,
                        "Network.setExtraHTTPHeaders",
                        JSONObject().put("headers", extraHeaders),
                    )
                }

                webViewClient.onPageStarted(this, url, null)
                sendCommandAwait(ws, "Page.navigate", JSONObject().put("url", url))
            }.onFailure { err ->
                System.err.println("[DesktopWebView] Failed to load $url: ${err.message}")
            }
        }
    }

    open fun evaluateJavascript(script: String, resultCallback: ValueCallback<String>?) {
        if (destroyed.get()) {
            resultCallback?.onReceiveValue("null")
            return
        }
        worker.submit {
            val value = runCatching {
                val ws = ensureSession()
                enableRequestInterception(ws)
                val res = sendCommandAwait(
                    ws,
                    "Runtime.evaluate",
                    JSONObject().put("expression", script).put("returnByValue", true),
                )
                val resultObj = res?.optJSONObject("result")?.optJSONObject("result")
                resultObj?.opt("value")?.toString() ?: "null"
            }.getOrDefault("null")
            resultCallback?.onReceiveValue(value)
        }
    }

    open fun stopLoading() {
        val ws = webSocket ?: return
        runCatching { sendCommand(ws, "Page.stopLoading", JSONObject()) }
    }

    open fun destroy() {
        if (!destroyed.compareAndSet(false, true)) return
        pendingResults.values.forEach { it.cancel(true) }
        pendingResults.clear()
        val ws = webSocket
        webSocket = null
        wsReady = null
        fetchEnabled = false
        runCatching { ws?.sendClose(WebSocket.NORMAL_CLOSURE, "destroy") }
        val proc = browserProcess
        browserProcess = null
        if (proc != null) {
            runCatching {
                proc.descendants().forEach { it.destroyForcibly() }
                proc.destroyForcibly()
            }
        }
        val dir = profileDir
        profileDir = null
        if (dir != null) {
            Thread {
                runCatching {
                    Thread.sleep(500)
                    dir.deleteRecursively()
                }
            }.apply { isDaemon = true }.start()
        }
        worker.shutdownNow()
    }

    @Synchronized
    private fun ensureSession(): WebSocket {
        webSocket?.let { return it }
        wsReady?.let { return it.get(15, TimeUnit.SECONDS) }

        val binary = findBrowserBinary()
            ?: error("No Chromium/Edge browser found for desktop WebView")

        val tmpDir = Files.createTempDirectory("animetail-webview-").toFile()
        profileDir = tmpDir

        val cmd = buildList {
            add(binary.absolutePath)
            add("--headless=new")
            add("--remote-debugging-address=127.0.0.1")
            add("--remote-debugging-port=0")
            add("--remote-allow-origins=*")
            add("--disable-gpu")
            add("--disable-dev-shm-usage")
            add("--no-first-run")
            add("--no-default-browser-check")
            add("--mute-audio")
            add("--disable-background-networking")
            add("--disable-extensions")
            if (System.getenv("ANIMETAIL_WEBVIEW_NO_SANDBOX") == "1") {
                add("--no-sandbox")
            }
            add("--user-data-dir=${tmpDir.absolutePath}")
            add("about:blank")
        }
        val proc = ProcessBuilder(cmd)
            .redirectErrorStream(true)
            .start()
        browserProcess = proc

        // Drain stdout/stderr so the browser process never blocks on a full pipe.
        Thread {
            runCatching {
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line -> System.err.println("[DesktopWebView browser] $line") }
                }
            }
        }.apply {
            name = "DesktopWebView-ProcDrain"
            isDaemon = true
            start()
        }

        val wsUrl = waitForPageDebuggerUrl(tmpDir)
        val ready = CompletableFuture<WebSocket>()
        wsReady = ready

        val messageBuffer = StringBuilder()
        val listener = object : WebSocket.Listener {
            override fun onText(ws: WebSocket, data: CharSequence, last: Boolean): CompletionStage<*>? {
                messageBuffer.append(data)
                if (last) {
                    val payload = messageBuffer.toString()
                    messageBuffer.setLength(0)
                    handleCdpMessage(payload)
                }
                // Java's WebSocket starts with a demand of one. Explicitly request
                // the next fragment until the complete CDP message is received.
                ws.request(1)
                return null
            }

            override fun onError(ws: WebSocket, error: Throwable) {
                if (!ready.isDone) ready.completeExceptionally(error)
            }

            override fun onClose(ws: WebSocket, statusCode: Int, reason: String?): CompletionStage<*>? {
                pendingResults.values.forEach { it.completeExceptionally(IllegalStateException("CDP closed")) }
                pendingResults.clear()
                return null
            }
        }

        val ws = httpClient.newWebSocketBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .buildAsync(URI.create(wsUrl), listener)
            .get(15, TimeUnit.SECONDS)
        webSocket = ws
        ready.complete(ws)
        return ws
    }

    private fun waitForPageDebuggerUrl(profileDir: File): String {
        val deadline = System.currentTimeMillis() + 20_000L
        var lastErr: Throwable? = null
        var port = -1
        while (System.currentTimeMillis() < deadline && !destroyed.get()) {
            if (port <= 0) {
                val activePortFile = File(profileDir, "DevToolsActivePort")
                if (activePortFile.isFile) {
                    port = runCatching {
                        activePortFile.readLines().firstOrNull()?.toIntOrNull() ?: -1
                    }.getOrElse { -1 }
                }
            }
            if (port > 0) {
                try {
                    val req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port/json/list"))
                        .timeout(Duration.ofSeconds(2))
                        .GET()
                        .build()
                    val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString())
                    if (resp.statusCode() == 200) {
                        val arr = JSONArray(resp.body())
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val type = obj.optString("type")
                            val ws = obj.optString("webSocketDebuggerUrl")
                            if (type == "page" && ws.isNotBlank()) return ws
                        }
                        // Fallback: create a new target if list has no page yet.
                        val newReq = HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port/json/new?about:blank"))
                            .timeout(Duration.ofSeconds(2))
                            .PUT(HttpRequest.BodyPublishers.noBody())
                            .build()
                        val newResp = httpClient.send(newReq, HttpResponse.BodyHandlers.ofString())
                        if (newResp.statusCode() == 200) {
                            val ws = JSONObject(newResp.body()).optString("webSocketDebuggerUrl")
                            if (ws.isNotBlank()) return ws
                        } else {
                            lastErr = IllegalStateException("CDP target creation returned HTTP ${newResp.statusCode()}")
                        }
                    } else {
                        lastErr = IllegalStateException("CDP discovery returned HTTP ${resp.statusCode()}")
                    }
                } catch (t: Throwable) {
                    lastErr = t
                }
            }
            val process = browserProcess
            if (process != null && !process.isAlive) {
                lastErr = IllegalStateException("Chrome exited before exposing its CDP endpoint (exit ${process.exitValue()})")
                break
            }
            Thread.sleep(150)
        }
        val processState = browserProcess?.let { if (it.isAlive) "running" else "exited" } ?: "not started"
        error("Timed out waiting for headless browser CDP endpoint (port $port, process $processState): ${lastErr?.message}")
    }

    private fun enableRequestInterception(ws: WebSocket) {
        if (fetchEnabled) return
        sendCommandAwait(
            ws,
            "Fetch.enable",
            JSONObject().put(
                "patterns",
                JSONArray().put(JSONObject().put("urlPattern", "*")),
            ),
        )
        fetchEnabled = true
    }

    private fun sendCommand(ws: WebSocket, method: String, params: JSONObject): Int {
        val id = nextId.getAndIncrement()
        val msg = JSONObject()
            .put("id", id)
            .put("method", method)
            .put("params", params)
            .toString()
        ws.sendText(msg, true)
        return id
    }

    private fun sendCommandAwait(ws: WebSocket, method: String, params: JSONObject): JSONObject? {
        val id = nextId.getAndIncrement()
        val future = CompletableFuture<JSONObject>()
        pendingResults[id] = future
        val msg = JSONObject()
            .put("id", id)
            .put("method", method)
            .put("params", params)
            .toString()
        ws.sendText(msg, true)
        return try {
            val response = future.get(10, TimeUnit.SECONDS)
            response.optJSONObject("error")?.let {
                throw IllegalStateException("CDP command $method failed: $it")
            }
            response
        } finally {
            pendingResults.remove(id)
        }
    }

    private fun handleCdpMessage(raw: String) {
        if (destroyed.get()) return
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (json.has("id")) {
            val id = json.optInt("id")
            pendingResults.remove(id)?.complete(json)
            return
        }
        val method = json.optString("method")
        val params = json.optJSONObject("params") ?: return
        when (method) {
            "Fetch.requestPaused" -> handleFetchRequestPaused(params)

            "Page.loadEventFired" -> {
                val loadedUrl = currentUrl
                runCatching { webViewClient.onPageFinished(this, loadedUrl) }
                runCatching { webChromeClient?.onProgressChanged(this, 100) }
            }
        }
    }

    private fun handleFetchRequestPaused(params: JSONObject) {
        val requestId = params.optString("requestId")
        val request = params.optJSONObject("request") ?: return
        val url = request.optString("url")
        val ws = webSocket ?: return
        if (requestId.isBlank() || url.isBlank()) {
            runCatching { sendCommand(ws, "Fetch.continueRequest", JSONObject().put("requestId", requestId)) }
            return
        }
        val headers = request.optJSONObject("headers")
        val resourceRequest = DesktopWebResourceRequest(
            uri = Uri.parse(url),
            mainFrame = params.optString("resourceType") == "Document",
            redirect = params.has("responseStatusCode"),
            httpMethod = request.optString("method", "GET"),
            headers = buildMap<String, String> {
                headers?.keys()?.forEach { key -> put(key, headers.optString(key)) }
            },
        )
        val response = runCatching {
            webViewClient.shouldInterceptRequest(this, resourceRequest)
        }.getOrNull() ?: runCatching {
            @Suppress("DEPRECATION")
            webViewClient.shouldInterceptRequest(this, url)
        }.getOrNull()

        if (response == null) {
            runCatching { sendCommand(ws, "Fetch.continueRequest", JSONObject().put("requestId", requestId)) }
            return
        }

        val responseHeaders = JSONArray()
        response.responseHeaders?.forEach { (name, value) ->
            if (!name.equals("content-length", ignoreCase = true)) {
                responseHeaders.put(JSONObject().put("name", name).put("value", value))
            }
        }
        val body = response.data?.use { it.readBytes() } ?: ByteArray(0)
        runCatching {
            sendCommand(
                ws,
                "Fetch.fulfillRequest",
                JSONObject()
                    .put("requestId", requestId)
                    .put("responseCode", response.statusCode)
                    .put("responseHeaders", responseHeaders)
                    .put("body", java.util.Base64.getEncoder().encodeToString(body)),
            )
        }
    }

    private class DesktopWebResourceRequest(
        private val uri: Uri,
        private val mainFrame: Boolean,
        private val redirect: Boolean,
        private val httpMethod: String,
        private val headers: Map<String, String>,
    ) : WebResourceRequest {
        override fun getUrl(): Uri = uri
        override fun isForMainFrame(): Boolean = mainFrame
        override fun isRedirect(): Boolean = redirect
        override fun hasGesture(): Boolean = false
        override fun getMethod(): String = httpMethod
        override fun getRequestHeaders(): Map<String, String> = headers
    }

    companion object {
        private fun findBrowserBinary(): File? {
            val candidates = listOf(
                "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
                "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
                "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
                "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe",
                "/usr/bin/chromium",
                "/usr/bin/chromium-browser",
                "/usr/bin/google-chrome",
                "/usr/bin/microsoft-edge",
                "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
                "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge",
            )
            return candidates.map(::File).firstOrNull { it.isFile && it.canExecute() }
        }
    }
}
