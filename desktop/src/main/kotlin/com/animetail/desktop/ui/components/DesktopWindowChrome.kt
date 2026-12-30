package com.animetail.desktop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import com.animetail.desktop.WindowBoundsState
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.routeDisplayLabel
import com.sun.jna.IntegerType
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import kotlinx.coroutines.flow.MutableStateFlow
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import mihon.icons.materialsymbols.roundedfilled.PushPin
import java.awt.Cursor
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Insets
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities
import kotlin.math.abs
import kotlin.math.roundToInt

// Win32 hit-test constants
internal const val HTTRANSPARENT = -1
internal const val HTCLIENT = 1
internal const val HTCAPTION = 2
internal const val HTMAXBUTTON = 9
internal const val HTLEFT = 10
internal const val HTRIGHT = 11
internal const val HTTOP = 12
internal const val HTTOPLEFT = 13
internal const val HTTOPRIGHT = 14
internal const val HTBOTTOM = 15
internal const val HTBOTTOMLEFT = 16
internal const val HTBOTTOMRIGHT = 17

private const val GWLP_WNDPROC = -4

// Win32 message & flag constants
private const val WM_CREATE = 0x0001
private const val WM_NCDESTROY = 0x0082
private const val WM_NCCALCSIZE = 0x0083
private const val WM_NCHITTEST = 0x0084
private const val WM_NCMOUSEMOVE = 0x00A0
private const val WM_NCLBUTTONDOWN = 0x00A1
private const val WM_NCLBUTTONUP = 0x00A2
private const val WM_SYSCOMMAND = 0x0112
private const val WM_MOUSEMOVE = 0x0200
private const val WM_PARENTNOTIFY = 0x0210
private const val WM_CAPTURECHANGED = 0x0215
private const val WM_NCMOUSELEAVE = 0x02A2

private const val SC_MAXIMIZE = 0xF030L
private const val SC_RESTORE = 0xF120L

private const val SWP_NOSIZE = 0x0001
private const val SWP_NOMOVE = 0x0002
private const val SWP_NOZORDER = 0x0004
private const val SWP_NOACTIVATE = 0x0010
private const val SWP_FRAMECHANGED = 0x0020

private const val TME_LEAVE = 0x00000002
private const val TME_NONCLIENT = 0x00000010

internal fun toWin32ColorRef(color: Color): Int {
    val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return (b shl 16) or (g shl 8) or r
}

internal fun unpackSignedLowWord(lParam: Long): Int = (lParam.toInt() shl 16) shr 16

internal fun unpackSignedHighWord(lParam: Long): Int = lParam.toInt() shr 16

internal fun computeNcCalcSizeTop(
    origLeft: Int,
    origTop: Int,
    defLeft: Int,
    isMaximized: Boolean,
): Int = if (isMaximized) {
    origTop + (defLeft - origLeft).coerceAtLeast(0)
} else {
    origTop
}

internal fun resolveTitleBarHitTest(
    clientX: Int,
    clientY: Int,
    clientWidth: Int,
    isMaximized: Boolean,
    isFullscreen: Boolean,
    dpi: Int,
    titleBarHeightPx: Int,
    maximizeButtonRect: IntRect?,
    interactiveRects: Collection<IntRect>,
): Int {
    if (isFullscreen || titleBarHeightPx <= 0) return HTCLIENT
    if (!isMaximized) {
        val topBorderPx = (5 * dpi / 96).coerceAtLeast(4)
        val cornerPx = (12 * dpi / 96).coerceAtLeast(8)
        if (clientY in 0 until topBorderPx) {
            return when {
                clientX < cornerPx -> HTTOPLEFT
                clientX >= clientWidth - cornerPx -> HTTOPRIGHT
                else -> HTTOP
            }
        }
    }
    if (clientY in 0 until titleBarHeightPx) {
        val pt = IntOffset(clientX, clientY)
        if (maximizeButtonRect != null && maximizeButtonRect.contains(pt)) {
            return HTMAXBUTTON
        }
        if (interactiveRects.any { it.contains(pt) }) {
            return HTCLIENT
        }
        return HTCAPTION
    }
    return HTCLIENT
}

// Pointer-sized signed integer for JNA core Win32 bindings (no jna-platform needed)
class WinPtrInt(value: Long = 0L) : IntegerType(Native.POINTER_SIZE, value, false) {
    constructor() : this(0L)

    override fun toByte(): Byte = toLong().toByte()

    override fun toShort(): Short = toLong().toShort()
}

@Structure.FieldOrder("left", "top", "right", "bottom")
class WinRect : Structure() {
    @JvmField var left: Int = 0

    @JvmField var top: Int = 0

    @JvmField var right: Int = 0

    @JvmField var bottom: Int = 0
}

@Structure.FieldOrder("x", "y")
class WinPoint(
    @JvmField var x: Int = 0,
    @JvmField var y: Int = 0,
) : Structure() {
    constructor() : this(0, 0)
}

@Structure.FieldOrder("cxLeftWidth", "cxRightWidth", "cyTopHeight", "cyBottomHeight")
class DwmMargins(
    @JvmField var cxLeftWidth: Int = 0,
    @JvmField var cxRightWidth: Int = 0,
    @JvmField var cyTopHeight: Int = 0,
    @JvmField var cyBottomHeight: Int = 0,
) : Structure() {
    constructor() : this(0, 0, 0, 0)
}

@Structure.FieldOrder("cbSize", "dwFlags", "hwndTrack", "dwHoverTime")
class WinTrackMouseEvent : Structure() {
    @JvmField var cbSize: Int = 0

    @JvmField var dwFlags: Int = 0

    @JvmField var hwndTrack: Pointer? = null

    @JvmField var dwHoverTime: Int = 0

    init {
        cbSize = size()
    }
}

private interface WinWndProc : StdCallLibrary.StdCallCallback {
    fun callback(
        hWnd: Pointer,
        uMsg: Int,
        wParam: WinPtrInt,
        lParam: WinPtrInt,
    ): WinPtrInt
}

private interface EnumChildProc : StdCallLibrary.StdCallCallback {
    fun callback(hWnd: Pointer, lParam: WinPtrInt): Boolean
}

// JNA method names must match the Windows API exports.
@Suppress("FunctionName")
private interface User32Api : StdCallLibrary {
    fun SetWindowLongPtrW(hWnd: Pointer, nIndex: Int, dwNewLong: WinWndProc): WinPtrInt
    fun SetWindowLongPtrW(hWnd: Pointer, nIndex: Int, dwNewLong: Pointer): WinPtrInt
    fun SetWindowLongW(hWnd: Pointer, nIndex: Int, dwNewLong: WinWndProc): Int
    fun SetWindowLongW(hWnd: Pointer, nIndex: Int, dwNewLong: Pointer): Int
    fun CallWindowProcW(
        lpPrevWndFunc: Pointer,
        hWnd: Pointer,
        msg: Int,
        wParam: WinPtrInt,
        lParam: WinPtrInt,
    ): WinPtrInt

    fun DefWindowProcW(
        hWnd: Pointer,
        msg: Int,
        wParam: WinPtrInt,
        lParam: WinPtrInt,
    ): WinPtrInt

    fun IsZoomed(hWnd: Pointer): Boolean
    fun GetClientRect(hWnd: Pointer, lpRect: WinRect): Boolean
    fun ScreenToClient(hWnd: Pointer, lpPoint: WinPoint): Boolean
    fun SetWindowPos(
        hWnd: Pointer,
        hWndInsertAfter: Pointer?,
        x: Int,
        y: Int,
        cx: Int,
        cy: Int,
        uFlags: Int,
    ): Boolean

    fun PostMessageW(hWnd: Pointer, msg: Int, wParam: WinPtrInt, lParam: WinPtrInt): Boolean
    fun EnumChildWindows(hWndParent: Pointer, lpEnumFunc: EnumChildProc, lParam: WinPtrInt): Boolean
    fun GetDpiForWindow(hWnd: Pointer): Int
    fun TrackMouseEvent(lpEventTrack: WinTrackMouseEvent): Boolean
}

@Suppress("FunctionName")
private interface DwmApi : StdCallLibrary {
    fun DwmSetWindowAttribute(
        hwnd: Pointer,
        dwAttribute: Int,
        pvAttribute: Pointer,
        cbAttribute: Int,
    ): Int

    fun DwmExtendFrameIntoClientArea(
        hWnd: Pointer,
        pMarInset: DwmMargins,
    ): Int
}

private val isWindowsOs: Boolean by lazy {
    System.getProperty("os.name").orEmpty().lowercase().contains("win")
}

private val user32Api: User32Api? by lazy {
    if (!isWindowsOs) return@lazy null
    runCatching { Native.load("user32", User32Api::class.java) }.getOrNull()
}

private val dwmNativeApi: DwmApi? by lazy {
    if (!isWindowsOs) return@lazy null
    runCatching { Native.load("dwmapi", DwmApi::class.java) }.getOrNull()
}

object WindowsDwmHelper {
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
    private const val DWMWA_BORDER_COLOR = 34
    private const val DWMWCP_DONOTROUND = 1
    private const val DWMWCP_ROUND = 2
    private const val DWMWA_COLOR_NONE = 0xFFFFFFFE.toInt()

    fun applyWindowChromeAttributes(
        window: Window,
        isDark: Boolean,
        isFloating: Boolean,
        borderColor: Color,
    ): Boolean {
        val api = dwmNativeApi ?: return false
        if (!window.isDisplayable) return false
        val hwnd = runCatching { Native.getComponentPointer(window) }.getOrNull() ?: return false
        return runCatching {
            val darkRef = IntByReference(if (isDark) 1 else 0)
            api.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkRef.pointer, 4)

            val cornerRef = IntByReference(if (isFloating) DWMWCP_ROUND else DWMWCP_DONOTROUND)
            api.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, cornerRef.pointer, 4)

            val borderRef = IntByReference(
                if (isFloating) toWin32ColorRef(borderColor) else DWMWA_COLOR_NONE,
            )
            val hr = api.DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, borderRef.pointer, 4)
            hr == 0
        }.getOrDefault(false)
    }
}

class WindowHitTestState {
    @Volatile var titleBarHeightPx: Int = 0

    @Volatile var isFullscreen: Boolean = false

    @Volatile var maximizeButtonRect: IntRect? = null

    val interactiveRects = ConcurrentHashMap<String, IntRect>()
    val maximizeHovered = MutableStateFlow(false)
    val maximizePressed = MutableStateFlow(false)
}

class WindowsCustomFrameController {
    companion object {
        val isSupported: Boolean
            get() = isWindowsOs && user32Api != null
    }

    private data class SubclassHook(
        val hwnd: Pointer,
        val prevProc: Pointer,
        val proc: WinWndProc,
    )

    @Volatile private var parentHook: SubclassHook? = null

    @Volatile private var hitTestState: WindowHitTestState? = null

    // Keep strong references to callbacks so GC never collects live native procs
    private val childHooks = ConcurrentHashMap<Long, SubclassHook>()

    private fun installWndProc(user32: User32Api, hwnd: Pointer, proc: WinWndProc): Pointer? = runCatching {
        val prevAddr = if (Native.POINTER_SIZE == 8) {
            user32.SetWindowLongPtrW(hwnd, GWLP_WNDPROC, proc).toLong()
        } else {
            user32.SetWindowLongW(hwnd, GWLP_WNDPROC, proc).toLong() and 0xFFFFFFFFL
        }
        if (prevAddr == 0L) null else Pointer(prevAddr)
    }.getOrNull()

    private fun restoreWndProc(user32: User32Api, hwnd: Pointer, prevProc: Pointer) {
        runCatching {
            if (Native.POINTER_SIZE == 8) {
                user32.SetWindowLongPtrW(hwnd, GWLP_WNDPROC, prevProc)
            } else {
                user32.SetWindowLongW(hwnd, GWLP_WNDPROC, prevProc)
            }
        }
    }

    private fun callPrev(
        user32: User32Api,
        prevProc: Pointer?,
        hWnd: Pointer,
        uMsg: Int,
        wParam: WinPtrInt,
        lParam: WinPtrInt,
    ): WinPtrInt = if (prevProc != null && Pointer.nativeValue(prevProc) != 0L) {
        user32.CallWindowProcW(prevProc, hWnd, uMsg, wParam, lParam)
    } else {
        user32.DefWindowProcW(hWnd, uMsg, wParam, lParam)
    }

    private fun isResizeBorderHit(hit: Int): Boolean = hit == HTLEFT ||
        hit == HTRIGHT ||
        hit == HTTOP ||
        hit == HTTOPLEFT ||
        hit == HTTOPRIGHT ||
        hit == HTBOTTOM ||
        hit == HTBOTTOMLEFT ||
        hit == HTBOTTOMRIGHT

    private fun computeHitForScreenCoords(parent: Pointer, lParam: Long): Int {
        val state = hitTestState ?: return HTCLIENT
        val user32 = user32Api ?: return HTCLIENT
        if (state.isFullscreen) return HTCLIENT

        val pt = WinPoint(unpackSignedLowWord(lParam), unpackSignedHighWord(lParam))
        if (!user32.ScreenToClient(parent, pt)) return HTCLIENT

        val rect = WinRect()
        if (!user32.GetClientRect(parent, rect)) return HTCLIENT
        val dpi = runCatching { user32.GetDpiForWindow(parent) }.getOrDefault(96).takeIf { it > 0 } ?: 96
        val zoomed = runCatching { user32.IsZoomed(parent) }.getOrDefault(false)

        return resolveTitleBarHitTest(
            clientX = pt.x,
            clientY = pt.y,
            clientWidth = rect.right - rect.left,
            isMaximized = zoomed,
            isFullscreen = false,
            dpi = dpi,
            titleBarHeightPx = state.titleBarHeightPx,
            maximizeButtonRect = state.maximizeButtonRect,
            interactiveRects = state.interactiveRects.values,
        )
    }

    private fun updateDwmFrameMargins(hwnd: Pointer, isFullscreen: Boolean) {
        runCatching {
            val topMargin = if (isFullscreen) 0 else 1
            dwmNativeApi?.DwmExtendFrameIntoClientArea(hwnd, DwmMargins(0, 0, topMargin, 0))
        }
    }

    fun attach(window: Window, state: WindowHitTestState): Boolean {
        if (!isSupported || !window.isDisplayable) return false
        val user32 = user32Api ?: return false
        val hwnd = runCatching { Native.getComponentPointer(window) }.getOrNull() ?: return false

        val existing = parentHook
        if (existing != null && Pointer.nativeValue(existing.hwnd) == Pointer.nativeValue(hwnd)) {
            hitTestState = state
            refreshChildSubclasses()
            return true
        }
        detach()

        hitTestState = state
        val prevRef = AtomicReference<Pointer?>(null)

        // Uses SetWindowLongPtrW instead of SetWindowSubclass because AWT HWNDs belong
        // to the AWT-Windows toolkit thread, and SetWindowSubclass rejects cross-thread calls.
        val proc = object : WinWndProc {
            override fun callback(
                hWnd: Pointer,
                uMsg: Int,
                wParam: WinPtrInt,
                lParam: WinPtrInt,
            ): WinPtrInt {
                val prev = prevRef.get()
                when (uMsg) {
                    WM_NCCALCSIZE -> {
                        if (wParam.toLong() != 0L) {
                            if (state.isFullscreen) {
                                return WinPtrInt(0L)
                            }
                            val paramsPtr = Pointer(lParam.toLong())
                            val origLeft = paramsPtr.getInt(0)
                            val origTop = paramsPtr.getInt(4)
                            callPrev(user32, prev, hWnd, uMsg, wParam, lParam)
                            val defLeft = paramsPtr.getInt(0)
                            val zoomed = runCatching { user32.IsZoomed(hWnd) }.getOrDefault(false)
                            val newTop = computeNcCalcSizeTop(origLeft, origTop, defLeft, zoomed)
                            paramsPtr.setInt(4, newTop)
                            return WinPtrInt(0L)
                        }
                    }

                    WM_NCHITTEST -> {
                        if (!state.isFullscreen) {
                            val defHit = callPrev(user32, prev, hWnd, uMsg, wParam, lParam).toLong().toInt()
                            if (isResizeBorderHit(defHit)) {
                                return WinPtrInt(defHit.toLong())
                            }
                            return WinPtrInt(computeHitForScreenCoords(hWnd, lParam.toLong()).toLong())
                        }
                    }

                    WM_NCMOUSEMOVE -> {
                        val overMax = wParam.toLong().toInt() == HTMAXBUTTON
                        state.maximizeHovered.value = overMax
                        if (overMax) {
                            runCatching {
                                val tme = WinTrackMouseEvent().apply {
                                    dwFlags = TME_NONCLIENT or TME_LEAVE
                                    hwndTrack = hWnd
                                    dwHoverTime = 0
                                }
                                user32.TrackMouseEvent(tme)
                            }
                        }
                    }

                    WM_NCMOUSELEAVE, WM_CAPTURECHANGED -> {
                        state.maximizeHovered.value = false
                        state.maximizePressed.value = false
                    }

                    WM_NCLBUTTONDOWN -> {
                        if (wParam.toLong().toInt() == HTMAXBUTTON) {
                            state.maximizePressed.value = true
                            return WinPtrInt(0L)
                        }
                    }

                    WM_NCLBUTTONUP -> {
                        if (wParam.toLong().toInt() == HTMAXBUTTON) {
                            val wasPressed = state.maximizePressed.value
                            state.maximizePressed.value = false
                            if (wasPressed) {
                                val zoomed = runCatching { user32.IsZoomed(hWnd) }.getOrDefault(false)
                                val cmd = if (zoomed) SC_RESTORE else SC_MAXIMIZE
                                user32.PostMessageW(hWnd, WM_SYSCOMMAND, WinPtrInt(cmd), WinPtrInt(0L))
                            }
                            return WinPtrInt(0L)
                        } else {
                            state.maximizePressed.value = false
                        }
                    }

                    WM_PARENTNOTIFY -> {
                        if ((wParam.toLong().toInt() and 0xFFFF) == WM_CREATE) {
                            refreshChildSubclasses()
                        }
                    }

                    WM_NCDESTROY -> {
                        val res = callPrev(user32, prev, hWnd, uMsg, wParam, lParam)
                        detach()
                        return res
                    }
                }
                return callPrev(user32, prev, hWnd, uMsg, wParam, lParam)
            }
        }

        val prev = installWndProc(user32, hwnd, proc)
        if (prev == null) {
            hitTestState = null
            return false
        }
        prevRef.set(prev)
        parentHook = SubclassHook(hwnd, prev, proc)

        refreshChildSubclasses()
        updateDwmFrameMargins(hwnd, state.isFullscreen)
        notifyFrameChanged()
        return true
    }

    fun refreshChildSubclasses() {
        val parent = parentHook?.hwnd ?: return
        val user32 = user32Api ?: return

        runCatching {
            user32.EnumChildWindows(
                parent,
                object : EnumChildProc {
                    override fun callback(hWnd: Pointer, lParam: WinPtrInt): Boolean {
                        val key = Pointer.nativeValue(hWnd)
                        if (!childHooks.containsKey(key)) {
                            val childPrevRef = AtomicReference<Pointer?>(null)
                            val childProc = object : WinWndProc {
                                override fun callback(
                                    hWnd: Pointer,
                                    uMsg: Int,
                                    wParam: WinPtrInt,
                                    lParam: WinPtrInt,
                                ): WinPtrInt {
                                    val prev = childPrevRef.get()
                                    when (uMsg) {
                                        WM_NCHITTEST -> {
                                            val state = hitTestState
                                            if (state != null && !state.isFullscreen) {
                                                val hit = computeHitForScreenCoords(parent, lParam.toLong())
                                                if (hit != HTCLIENT) {
                                                    return WinPtrInt(HTTRANSPARENT.toLong())
                                                }
                                            }
                                        }

                                        WM_MOUSEMOVE -> {
                                            val state = hitTestState
                                            if (state != null && state.maximizeHovered.value) {
                                                state.maximizeHovered.value = false
                                            }
                                        }

                                        WM_NCDESTROY -> {
                                            val res = callPrev(user32, prev, hWnd, uMsg, wParam, lParam)
                                            childHooks.remove(key)
                                            if (prev != null) {
                                                restoreWndProc(user32, hWnd, prev)
                                            }
                                            return res
                                        }
                                    }
                                    return callPrev(user32, prev, hWnd, uMsg, wParam, lParam)
                                }
                            }
                            val prev = installWndProc(user32, hWnd, childProc)
                            if (prev != null) {
                                childPrevRef.set(prev)
                                childHooks[key] = SubclassHook(hWnd, prev, childProc)
                            }
                        }
                        return true
                    }
                },
                WinPtrInt(0L),
            )
        }
    }

    fun notifyFrameChanged() {
        val parent = parentHook?.hwnd ?: return
        val user32 = user32Api ?: return
        updateDwmFrameMargins(parent, hitTestState?.isFullscreen == true)
        runCatching {
            user32.SetWindowPos(
                parent,
                null,
                0,
                0,
                0,
                0,
                SWP_FRAMECHANGED or SWP_NOMOVE or SWP_NOSIZE or SWP_NOZORDER or SWP_NOACTIVATE,
            )
        }
        refreshChildSubclasses()
    }

    fun detach() {
        val user32 = user32Api
        childHooks.values.forEach { hook ->
            if (user32 != null) {
                restoreWndProc(user32, hook.hwnd, hook.prevProc)
            }
        }
        childHooks.clear()

        val hook = parentHook
        if (hook != null && user32 != null) {
            restoreWndProc(user32, hook.hwnd, hook.prevProc)
        }
        parentHook = null
        hitTestState = null
    }
}

internal fun computeUsableMonitorBounds(
    monitorBounds: Rectangle,
    screenInsets: Insets,
): Rectangle {
    val x = monitorBounds.x + screenInsets.left
    val y = monitorBounds.y + screenInsets.top
    val width = (monitorBounds.width - screenInsets.left - screenInsets.right)
        .coerceAtLeast(WindowBoundsState.MIN_WIDTH)
    val height = (monitorBounds.height - screenInsets.top - screenInsets.bottom)
        .coerceAtLeast(WindowBoundsState.MIN_HEIGHT)
    return Rectangle(x, y, width, height)
}

fun syncWindowMaximizedBounds(window: Frame) {
    runCatching {
        val gc = window.graphicsConfiguration ?: return
        val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
        window.maximizedBounds = computeUsableMonitorBounds(gc.bounds, insets)
    }
}

internal enum class ResizeEdge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

internal fun computeResizedBounds(
    startBounds: Rectangle,
    dx: Int,
    dy: Int,
    edge: ResizeEdge,
    minWidth: Int = WindowBoundsState.MIN_WIDTH,
    minHeight: Int = WindowBoundsState.MIN_HEIGHT,
): Rectangle {
    var left = startBounds.x
    var top = startBounds.y
    var right = startBounds.x + startBounds.width
    var bottom = startBounds.y + startBounds.height

    val adjustLeft = edge == ResizeEdge.LEFT || edge == ResizeEdge.TOP_LEFT || edge == ResizeEdge.BOTTOM_LEFT
    val adjustRight = edge == ResizeEdge.RIGHT || edge == ResizeEdge.TOP_RIGHT || edge == ResizeEdge.BOTTOM_RIGHT
    val adjustTop = edge == ResizeEdge.TOP || edge == ResizeEdge.TOP_LEFT || edge == ResizeEdge.TOP_RIGHT
    val adjustBottom = edge == ResizeEdge.BOTTOM || edge == ResizeEdge.BOTTOM_LEFT || edge == ResizeEdge.BOTTOM_RIGHT

    if (adjustLeft) {
        left = (startBounds.x + dx).coerceAtMost(right - minWidth)
    }
    if (adjustRight) {
        right = (startBounds.x + startBounds.width + dx).coerceAtLeast(left + minWidth)
    }
    if (adjustTop) {
        top = (startBounds.y + dy).coerceAtMost(bottom - minHeight)
    }
    if (adjustBottom) {
        bottom = (startBounds.y + startBounds.height + dy).coerceAtLeast(top + minHeight)
    }

    return Rectangle(left, top, right - left, bottom - top)
}

private fun currentScreenBoundsAt(x: Int, y: Int, fallback: Frame): Rectangle = runCatching {
    val devices = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices
    devices.firstOrNull { it.defaultConfiguration.bounds.contains(x, y) }?.defaultConfiguration?.bounds
        ?: fallback.graphicsConfiguration?.bounds
        ?: Rectangle(0, 0, 1920, 1080)
}.getOrDefault(Rectangle(0, 0, 1920, 1080))

private fun Modifier.titleBarInteractiveBounds(
    key: String,
    hitTestState: WindowHitTestState?,
): Modifier = composed {
    if (hitTestState == null) return@composed this
    DisposableEffect(key, hitTestState) {
        onDispose {
            hitTestState.interactiveRects.remove(key)
        }
    }
    this.onGloballyPositioned { coords ->
        val b = coords.boundsInWindow()
        hitTestState.interactiveRects[key] = IntRect(
            left = b.left.roundToInt(),
            top = b.top.roundToInt(),
            right = b.right.roundToInt(),
            bottom = b.bottom.roundToInt(),
        )
    }
}

@Composable
fun DesktopWindowFrame(
    window: Frame,
    windowState: WindowState,
    appState: DesktopAppState,
    settings: AppSettings,
    isDarkTheme: Boolean,
    isFullscreen: Boolean,
    isWindowVisible: Boolean,
    lastFloatingBounds: WindowBoundsState,
    useNativeWindowsFrame: Boolean = false,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val isFloating = windowState.placement == WindowPlacement.Floating
    val isMaximized = windowState.placement == WindowPlacement.Maximized
    val isEffectiveFullscreen = isFullscreen || windowState.placement == WindowPlacement.Fullscreen
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    var windowFocused by remember(window) { mutableStateOf(window.isFocused) }
    var windowOpenedTick by remember(window) { mutableIntStateOf(0) }
    var hasNativeDwmBorder by remember { mutableStateOf(false) }

    val hitTestState = remember(window, useNativeWindowsFrame) {
        if (useNativeWindowsFrame) WindowHitTestState() else null
    }
    val frameController = remember(window, useNativeWindowsFrame) {
        if (useNativeWindowsFrame) WindowsCustomFrameController() else null
    }

    DisposableEffect(window, useNativeWindowsFrame, frameController, hitTestState) {
        if (useNativeWindowsFrame && frameController != null && hitTestState != null) {
            SwingUtilities.invokeLater {
                if (window.isDisplayable) {
                    frameController.attach(window, hitTestState)
                }
            }
        }
        val focusListener = object : WindowFocusListener {
            override fun windowGainedFocus(e: WindowEvent?) {
                windowFocused = true
            }

            override fun windowLostFocus(e: WindowEvent?) {
                windowFocused = false
            }
        }
        val windowListener = object : WindowAdapter() {
            override fun windowOpened(e: WindowEvent?) {
                if (useNativeWindowsFrame && frameController != null && hitTestState != null) {
                    frameController.attach(window, hitTestState)
                    frameController.notifyFrameChanged()
                } else if (windowState.placement != WindowPlacement.Fullscreen) {
                    syncWindowMaximizedBounds(window)
                }
                windowOpenedTick++
            }
        }
        val componentListener = object : ComponentAdapter() {
            override fun componentMoved(e: ComponentEvent?) {
                if (!useNativeWindowsFrame && windowState.placement != WindowPlacement.Fullscreen) {
                    syncWindowMaximizedBounds(window)
                }
            }

            override fun componentResized(e: ComponentEvent?) {
                if (useNativeWindowsFrame && frameController != null) {
                    frameController.refreshChildSubclasses()
                }
            }
        }
        window.addWindowFocusListener(focusListener)
        window.addWindowListener(windowListener)
        window.addComponentListener(componentListener)
        onDispose {
            window.removeWindowFocusListener(focusListener)
            window.removeWindowListener(windowListener)
            window.removeComponentListener(componentListener)
            frameController?.detach()
        }
    }

    LaunchedEffect(window, isEffectiveFullscreen, useNativeWindowsFrame, frameController, hitTestState) {
        if (useNativeWindowsFrame) {
            hitTestState?.isFullscreen = isEffectiveFullscreen
            frameController?.notifyFrameChanged()
        } else {
            if (isEffectiveFullscreen) {
                runCatching { window.maximizedBounds = null }
            } else {
                syncWindowMaximizedBounds(window)
            }
        }
    }

    LaunchedEffect(window, isDarkTheme, isFloating, borderColor, isWindowVisible, windowOpenedTick) {
        if (isWindowVisible && window.isDisplayable) {
            hasNativeDwmBorder = WindowsDwmHelper.applyWindowChromeAttributes(
                window = window,
                isDark = isDarkTheme,
                isFloating = isFloating,
                borderColor = borderColor,
            )
            if (useNativeWindowsFrame && frameController != null && hitTestState != null) {
                frameController.attach(window, hitTestState)
                frameController.notifyFrameChanged()
            }
        }
    }

    val toggleMaximize = {
        if (windowState.placement == WindowPlacement.Maximized) {
            windowState.placement = WindowPlacement.Floating
        } else {
            if (!useNativeWindowsFrame) syncWindowMaximizedBounds(window)
            windowState.placement = WindowPlacement.Maximized
        }
    }

    val maximizeWindow = {
        if (windowState.placement != WindowPlacement.Maximized) {
            if (!useNativeWindowsFrame) syncWindowMaximizedBounds(window)
            windowState.placement = WindowPlacement.Maximized
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        border = if (!useNativeWindowsFrame && isFloating && !hasNativeDwmBorder) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        } else {
            null
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isEffectiveFullscreen) {
                    DesktopCustomTitleBar(
                        window = window,
                        windowState = windowState,
                        appState = appState,
                        settings = settings,
                        windowFocused = windowFocused,
                        isMaximized = isMaximized,
                        lastFloatingBounds = lastFloatingBounds,
                        useNativeWindowsFrame = useNativeWindowsFrame,
                        hitTestState = hitTestState,
                        onMinimize = { windowState.isMinimized = true },
                        onToggleMaximize = toggleMaximize,
                        onMaximize = maximizeWindow,
                        onCloseRequest = onCloseRequest,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                        thickness = 1.dp,
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }

            if (!useNativeWindowsFrame && isFloating) {
                UndecoratedWindowResizeHandles(window)
            }
        }
    }
}

private fun routeBreadcrumbIcon(route: DesktopRoute): ImageVector = when (route) {
    is DesktopRoute.Home -> Icons.Default.Home

    is DesktopRoute.Library -> if (route.mediaType == MediaType.ANIME) {
        Icons.Default.VideoLibrary
    } else {
        Icons.Default.CollectionsBookmark
    }

    is DesktopRoute.Updates -> Icons.Default.NewReleases

    is DesktopRoute.Browse -> Icons.Default.Explore

    is DesktopRoute.History -> Icons.Default.History

    is DesktopRoute.More -> Icons.Default.MoreHoriz

    is DesktopRoute.Settings -> Icons.Default.Settings

    is DesktopRoute.Stats -> Icons.Default.QueryStats

    is DesktopRoute.Storage -> Icons.Default.Storage

    is DesktopRoute.DownloadQueue, is DesktopRoute.DownloadsLibrary -> Icons.Default.Download

    is DesktopRoute.LibraryUpdateErrors -> MaterialSymbols.Rounded.Sync

    is DesktopRoute.Migration -> Icons.Default.SwapHoriz

    is DesktopRoute.CategoriesManager -> Icons.Default.Category

    is DesktopRoute.NewUpdate -> Icons.Default.NewReleases

    is DesktopRoute.NetworkStream -> MaterialSymbols.RoundedFilled.PlayArrow

    is DesktopRoute.CustomButtons -> Icons.Default.Settings

    is DesktopRoute.ExtensionStores -> Icons.Default.Explore

    is DesktopRoute.MpvEditor -> Icons.Default.Settings

    is DesktopRoute.DeepLink -> Icons.Default.Search

    is DesktopRoute.SourceCatalog, is DesktopRoute.SourceFeed -> Icons.Default.Explore

    is DesktopRoute.Detail -> if (route.entry.mediaType == MediaType.ANIME) {
        Icons.Default.VideoLibrary
    } else {
        Icons.Default.CollectionsBookmark
    }

    is DesktopRoute.Player -> MaterialSymbols.RoundedFilled.PlayArrow

    is DesktopRoute.Reader -> Icons.AutoMirrored.Filled.MenuBook
}

// Non-Windows (Linux/macOS) undecorated fallback drag/snap modifier
@Composable
private fun Modifier.fallbackTitleBarDragAndSnap(
    enabled: Boolean,
    window: Frame,
    windowState: WindowState,
    lastFloatingBounds: WindowBoundsState,
    onToggleMaximize: () -> Unit,
    onMaximize: () -> Unit,
): Modifier {
    if (!enabled) return this
    val currentFloatingBounds by rememberUpdatedState(lastFloatingBounds)
    val currentOnToggleMaximize by rememberUpdatedState(onToggleMaximize)
    val currentOnMaximize by rememberUpdatedState(onMaximize)

    return this.pointerInput(window, windowState) {
        var lastTapTimeMs = 0L
        var lastTapScreenX = 0
        var lastTapScreenY = 0

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val pressPointer = MouseInfo.getPointerInfo()?.location ?: return@awaitEachGesture
            val startMouseX = pressPointer.x
            val startMouseY = pressPointer.y
            var startWinX = window.x
            var startWinY = window.y
            var dragging = false
            var restoredFromMax = false
            val startedMaximized = windowState.placement == WindowPlacement.Maximized

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        val now = System.currentTimeMillis()
                        if (!dragging) {
                            val dt = now - lastTapTimeMs
                            val dist = maxOf(abs(startMouseX - lastTapScreenX), abs(startMouseY - lastTapScreenY))
                            if (dt in 1L..350L && dist <= 6) {
                                lastTapTimeMs = 0L
                                currentOnToggleMaximize()
                            } else {
                                lastTapTimeMs = now
                                lastTapScreenX = startMouseX
                                lastTapScreenY = startMouseY
                            }
                        } else {
                            lastTapTimeMs = 0L
                            val releasePointer = MouseInfo.getPointerInfo()?.location
                            if (releasePointer != null) {
                                val screen = currentScreenBoundsAt(releasePointer.x, releasePointer.y, window)
                                if (releasePointer.y <= screen.y + 4) {
                                    currentOnMaximize()
                                }
                            }
                        }
                        break
                    }

                    val currentPointer = MouseInfo.getPointerInfo()?.location ?: continue
                    val dx = currentPointer.x - startMouseX
                    val dy = currentPointer.y - startMouseY

                    if (!dragging && (abs(dx) > 4 || abs(dy) > 4)) {
                        dragging = true
                        if (startedMaximized && !restoredFromMax) {
                            restoredFromMax = true
                            val maxBounds = window.bounds
                            val ratio = if (maxBounds.width > 0) {
                                ((startMouseX - maxBounds.x).toFloat() / maxBounds.width.toFloat()).coerceIn(0.1f, 0.9f)
                            } else {
                                0.5f
                            }
                            val restoredW = currentFloatingBounds.width.coerceAtLeast(WindowBoundsState.MIN_WIDTH)
                            val newX = currentPointer.x - (restoredW * ratio).roundToInt()
                            val newY = currentPointer.y - 18
                            windowState.placement = WindowPlacement.Floating
                            windowState.position = WindowPosition.Absolute(newX.dp, newY.dp)
                            window.setLocation(newX, newY)
                            startWinX = newX - dx
                            startWinY = newY - dy
                        }
                    }

                    if (dragging) {
                        val targetX = startWinX + dx
                        val targetY = startWinY + dy
                        window.setLocation(targetX, targetY)
                        change.consume()
                    }
                }
            } catch (_: Throwable) {
                // Safely ignore if window disposes mid-gesture
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopCustomTitleBar(
    window: Frame,
    windowState: WindowState,
    appState: DesktopAppState,
    settings: AppSettings,
    windowFocused: Boolean,
    isMaximized: Boolean,
    lastFloatingBounds: WindowBoundsState,
    useNativeWindowsFrame: Boolean,
    hitTestState: WindowHitTestState?,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onMaximize: () -> Unit,
    onCloseRequest: () -> Unit,
) {
    val strings = LocalStrings.current
    val route by appState.currentRoute.collectAsState()
    val canPop by appState.canPopState.collectAsState()
    val alwaysOnTop by appState.alwaysOnTop.collectAsState()
    val isAppLocked by appState.isAppLocked.collectAsState()
    val activeDownloads by appState.downloadManager.activeCount.collectAsState()
    val updateProgress by appState.updateProgress.collectAsState()

    val nativeMaxHovered = if (hitTestState != null) {
        hitTestState.maximizeHovered.collectAsState().value
    } else {
        false
    }
    val nativeMaxPressed = if (hitTestState != null) {
        hitTestState.maximizePressed.collectAsState().value
    } else {
        false
    }

    val showAppTools = !isAppLocked && settings.onboardingCompleted
    val contentAlpha by animateFloatAsState(
        targetValue = if (windowFocused) 1f else 0.68f,
        animationSpec = tween(durationMillis = 160),
    )

    val sectionLabel = remember(route, strings) { routeDisplayLabel(route, strings) }
    val appTitle = stringRes("desktop_app_title", "Animetail Desktop")
    val backLabel = "${stringRes("action_bar_up_description", "Navigate up")} (Alt+←)"
    val searchLabel = stringRes("action_search", "Search")
    val pinLabel = stringRes("desktop_always_on_top", "Always on top")
    val settingsLabel = stringRes("label_settings", "Settings")
    val minimizeLabel = stringRes("desktop_window_minimize", "Minimize")
    val maximizeLabel = if (isMaximized) {
        stringRes("desktop_window_restore", "Restore")
    } else {
        stringRes("desktop_window_maximize", "Maximize")
    }
    val closeLabel = stringRes("action_close", "Close")
    val themeTooltip = settings.themeMode.localizedLabel(strings)
    val themeIcon = when (settings.themeMode) {
        DesktopThemeMode.DARK -> Icons.Outlined.DarkMode
        DesktopThemeMode.LIGHT -> Icons.Outlined.LightMode
        DesktopThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
    }

    val barBaseColor = MaterialTheme.colorScheme.surfaceContainerLow
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = if (windowFocused) 0.08f else 0.03f)

    DisposableEffect(hitTestState) {
        onDispose {
            hitTestState?.maximizeButtonRect = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(barBaseColor)
            .onGloballyPositioned { coords ->
                hitTestState?.titleBarHeightPx = coords.boundsInWindow().bottom.roundToInt()
            },
    ) {
        // Subtle left-to-right primary accent glow
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(260.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                    ),
                ),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left brand cluster (native HTCAPTION on Windows, fallback drag on Linux/macOS)
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .fallbackTitleBarDragAndSnap(
                        enabled = !useNativeWindowsFrame,
                        window = window,
                        windowState = windowState,
                        lastFloatingBounds = lastFloatingBounds,
                        onToggleMaximize = onToggleMaximize,
                        onMaximize = onMaximize,
                    )
                    .alpha(contentAlpha)
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(7.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AnimetailLogoVector,
                        contentDescription = appTitle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = "Animetail",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }

            // Contextual back button
            AnimatedVisibility(
                visible = showAppTools && canPop,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(120)),
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp, end = 2.dp)
                        .alpha(contentAlpha)
                        .titleBarInteractiveBounds("back", hitTestState),
                ) {
                    TitleBarActionButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        tooltip = backLabel,
                        onClick = { appState.pop() },
                    )
                }
            }

            // Route breadcrumb pill (native HTCAPTION on Windows, fallback drag on Linux/macOS)
            if (showAppTools && sectionLabel.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fallbackTitleBarDragAndSnap(
                            enabled = !useNativeWindowsFrame,
                            window = window,
                            windowState = windowState,
                            lastFloatingBounds = lastFloatingBounds,
                            onToggleMaximize = onToggleMaximize,
                            onMaximize = onMaximize,
                        )
                        .alpha(contentAlpha)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .widthIn(max = 320.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = routeBreadcrumbIcon(route),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = sectionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Center flexible draggable spacer
            Spacer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .fallbackTitleBarDragAndSnap(
                        enabled = !useNativeWindowsFrame,
                        window = window,
                        windowState = windowState,
                        lastFloatingBounds = lastFloatingBounds,
                        onToggleMaximize = onToggleMaximize,
                        onMaximize = onMaximize,
                    ),
            )

            // Live status chips
            if (showAppTools) {
                Row(
                    modifier = Modifier.alpha(contentAlpha),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (activeDownloads > 0) {
                        StatusChip(
                            icon = Icons.Default.Download,
                            label = activeDownloads.toString(),
                            tooltip = stringRes("label_download_queue", "Download queue"),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.titleBarInteractiveBounds("downloads", hitTestState),
                            onClick = {
                                if (route !is DesktopRoute.DownloadQueue) {
                                    appState.push(DesktopRoute.DownloadQueue)
                                }
                            },
                        )
                    }
                    if (updateProgress.isRunning) {
                        StatusChip(
                            icon = MaterialSymbols.Rounded.Sync,
                            label = "${updateProgress.current}/${updateProgress.total}",
                            tooltip = stringRes("updating_library", "Updating library"),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.titleBarInteractiveBounds("updating", hitTestState),
                            onClick = {
                                if (route !is DesktopRoute.Updates) {
                                    appState.navigateRoot(DesktopRoute.Updates)
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Quick desktop actions cluster
                Row(
                    modifier = Modifier.alpha(contentAlpha),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TitleBarActionButton(
                        icon = Icons.Default.Search,
                        tooltip = searchLabel,
                        active = route is DesktopRoute.Browse,
                        modifier = Modifier.titleBarInteractiveBounds("search", hitTestState),
                        onClick = {
                            if (route !is DesktopRoute.Browse) {
                                appState.navigateRoot(DesktopRoute.Browse())
                            }
                        },
                    )
                    TitleBarActionButton(
                        icon = themeIcon,
                        tooltip = themeTooltip,
                        modifier = Modifier.titleBarInteractiveBounds("theme", hitTestState),
                        onClick = {
                            val next = when (settings.themeMode) {
                                DesktopThemeMode.DARK -> DesktopThemeMode.LIGHT
                                DesktopThemeMode.LIGHT -> DesktopThemeMode.SYSTEM
                                DesktopThemeMode.SYSTEM -> DesktopThemeMode.DARK
                            }
                            appState.settingsStore.update { it.copy(themeMode = next) }
                        },
                    )
                    TitleBarActionButton(
                        icon = if (alwaysOnTop) {
                            MaterialSymbols.RoundedFilled.PushPin
                        } else {
                            MaterialSymbols.RoundedFilled.PushPin
                        },
                        tooltip = pinLabel,
                        active = alwaysOnTop,
                        modifier = Modifier.titleBarInteractiveBounds("pin", hitTestState),
                        onClick = { appState.toggleAlwaysOnTop() },
                    )
                    TitleBarActionButton(
                        icon = Icons.Outlined.Settings,
                        tooltip = settingsLabel,
                        active = route is DesktopRoute.Settings,
                        modifier = Modifier.titleBarInteractiveBounds("settings", hitTestState),
                        onClick = {
                            if (route !is DesktopRoute.Settings) {
                                appState.push(DesktopRoute.Settings())
                            }
                        },
                    )
                }

                // Subtle divider before window controls
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .width(1.dp)
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                )
            }

            // Crisp custom-drawn window controls
            Row(
                modifier = Modifier.fillMaxHeight().alpha(contentAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WindowControlButton(
                    tooltip = minimizeLabel,
                    isClose = false,
                    modifier = Modifier.titleBarInteractiveBounds("minimize", hitTestState),
                    onClick = onMinimize,
                ) { color ->
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val stroke = 1.25.dp.toPx()
                        val y = size.height / 2f
                        drawLine(
                            color = color,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                WindowControlButton(
                    tooltip = maximizeLabel,
                    isClose = false,
                    externalHovered = if (useNativeWindowsFrame) nativeMaxHovered else null,
                    externalPressed = if (useNativeWindowsFrame) nativeMaxPressed else null,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        if (hitTestState != null) {
                            val b = coords.boundsInWindow()
                            hitTestState.maximizeButtonRect = IntRect(
                                left = b.left.roundToInt(),
                                top = b.top.roundToInt(),
                                right = b.right.roundToInt(),
                                bottom = b.bottom.roundToInt(),
                            )
                        }
                    },
                    onClick = onToggleMaximize,
                ) { color ->
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val stroke = 1.25.dp.toPx()
                        if (isMaximized) {
                            val boxSize = size.width * 0.72f
                            // Back offset square (top-right)
                            val backLeft = size.width - boxSize
                            drawLine(
                                color = color,
                                start = Offset(backLeft, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = color,
                                start = Offset(size.width, 0f),
                                end = Offset(size.width, boxSize),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                            // Front square (bottom-left)
                            drawRect(
                                color = color,
                                topLeft = Offset(0f, size.height - boxSize),
                                size = Size(boxSize, boxSize),
                                style = Stroke(width = stroke),
                            )
                        } else {
                            drawRect(
                                color = color,
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke),
                            )
                        }
                    }
                }
                WindowControlButton(
                    tooltip = closeLabel,
                    isClose = true,
                    modifier = Modifier.titleBarInteractiveBounds("close", hitTestState),
                    onClick = onCloseRequest,
                ) { color ->
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val stroke = 1.25.dp.toPx()
                        drawLine(
                            color = color,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color,
                            start = Offset(size.width, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TitleBarActionButton(
    icon: ImageVector,
    tooltip: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        when {
            active -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(120),
    )
    val iconColor by animateColorAsState(
        when {
            active -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(120),
    )

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier = modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .hoverable(interaction)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tooltip,
                tint = iconColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusChip(
    icon: ImageVector,
    label: String,
    tooltip: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = containerColor,
            modifier = modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tooltip,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowControlButton(
    tooltip: String,
    isClose: Boolean,
    externalHovered: Boolean? = null,
    externalPressed: Boolean? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable (Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val composeHovered by interaction.collectIsHoveredAsState()
    val hovered = externalHovered ?: composeHovered
    val pressed = externalPressed ?: false
    val bgColor by animateColorAsState(
        when {
            pressed && !isClose -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
            hovered && isClose -> Color(0xFFE81123)
            hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(120),
    )
    val iconColor by animateColorAsState(
        when {
            hovered && isClose -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(120),
    )

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier = modifier
                .width(44.dp)
                .height(40.dp)
                .background(bgColor)
                .hoverable(interaction)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            iconContent(iconColor)
        }
    }
}

@Composable
private fun BoxScope.UndecoratedWindowResizeHandles(window: Frame) {
    val edgeSize = 5.dp
    val topEdgeSize = 4.dp
    val cornerSize = 10.dp
    val topRightCornerSize = 6.dp

    // Edges
    ResizeHandle(
        window,
        ResizeEdge.LEFT,
        Cursor.W_RESIZE_CURSOR,
        Modifier.align(Alignment.CenterStart).fillMaxHeight().width(edgeSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.RIGHT,
        Cursor.E_RESIZE_CURSOR,
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(edgeSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.TOP,
        Cursor.N_RESIZE_CURSOR,
        Modifier.align(Alignment.TopCenter).fillMaxWidth().height(topEdgeSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.BOTTOM,
        Cursor.S_RESIZE_CURSOR,
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(edgeSize),
    )

    // Corners (above edges)
    ResizeHandle(
        window,
        ResizeEdge.TOP_LEFT,
        Cursor.NW_RESIZE_CURSOR,
        Modifier.align(Alignment.TopStart).size(cornerSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.TOP_RIGHT,
        Cursor.NE_RESIZE_CURSOR,
        Modifier.align(Alignment.TopEnd).size(topRightCornerSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.BOTTOM_LEFT,
        Cursor.SW_RESIZE_CURSOR,
        Modifier.align(Alignment.BottomStart).size(cornerSize),
    )
    ResizeHandle(
        window,
        ResizeEdge.BOTTOM_RIGHT,
        Cursor.SE_RESIZE_CURSOR,
        Modifier.align(Alignment.BottomEnd).size(cornerSize),
    )
}

@Composable
private fun ResizeHandle(
    window: Frame,
    edge: ResizeEdge,
    cursorType: Int,
    modifier: Modifier,
) {
    val pointerIcon = remember(cursorType) {
        PointerIcon(Cursor.getPredefinedCursor(cursorType))
    }
    Box(
        modifier = modifier
            .pointerHoverIcon(pointerIcon)
            .pointerInput(window, edge) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                    val startPointer = MouseInfo.getPointerInfo()?.location ?: return@awaitEachGesture
                    val startBounds = window.bounds
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val currentPointer = MouseInfo.getPointerInfo()?.location ?: continue
                            val dx = currentPointer.x - startPointer.x
                            val dy = currentPointer.y - startPointer.y
                            val next = computeResizedBounds(startBounds, dx, dy, edge)
                            window.setBounds(next.x, next.y, next.width, next.height)
                            change.consume()
                        }
                    } catch (_: Throwable) {
                        // Safely ignore if window disposes mid-resize
                    }
                }
            },
    )
}
