package com.nuvio.app.core.window

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.BaseTSD
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.Window
import javax.swing.SwingUtilities

internal object DesktopAppFullscreen {
    private const val GWL_STYLE = WinUser.GWL_STYLE
    private const val GWL_EXSTYLE = WinUser.GWL_EXSTYLE

    private const val WS_CAPTION = 0x00C00000L
    private const val WS_THICKFRAME = 0x00040000L
    private const val WS_MINIMIZEBOX = 0x00020000L
    private const val WS_MAXIMIZEBOX = 0x00010000L
    private const val WS_SYSMENU = 0x00080000L

    private const val WS_EX_DLGMODALFRAME = 0x00000001L
    private const val WS_EX_WINDOWEDGE = 0x00000100L
    private const val WS_EX_CLIENTEDGE = 0x00000200L
    private const val WS_EX_STATICEDGE = 0x00020000L

    private const val SWP_NOSIZE = 0x0001
    private const val SWP_NOMOVE = 0x0002
    private const val SWP_NOZORDER = 0x0004
    private const val SWP_NOOWNERZORDER = 0x0200
    private const val SWP_FRAMECHANGED = 0x0020
    private const val SWP_SHOWWINDOW = 0x0040

    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_CAPTION_COLOR = 35
    private const val DWM_DARK_CAPTION_COLOR_BGR = 0x000D0D0D

    private interface Dwmapi : StdCallLibrary {
        fun DwmSetWindowAttribute(
            hwnd: WinDef.HWND,
            dwAttribute: Int,
            pvAttribute: Pointer,
            cbAttribute: Int,
        ): Int

        companion object {
            val INSTANCE: Dwmapi? by lazy {
                runCatching {
                    Native.load("dwmapi", Dwmapi::class.java, W32APIOptions.DEFAULT_OPTIONS)
                }.getOrNull()
            }
        }
    }

    private data class SavedWindowState(
        val style: Long,
        val exStyle: Long,
        val placement: WinUser.WINDOWPLACEMENT,
    )

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    @Volatile
    private var attachedWindow: Window? = null

    @Volatile
    private var fallbackToggle: (() -> Unit)? = null

    @Volatile
    private var savedWindowState: SavedWindowState? = null

    private val isWindows: Boolean =
        System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)

    fun attach(window: Window, fallback: () -> Unit) {
        attachedWindow = window
        fallbackToggle = fallback
    }

    fun detach(window: Window) {
        if (attachedWindow === window) {
            attachedWindow = null
            fallbackToggle = null
            savedWindowState = null
            _isFullscreen.value = false
        }
    }

    fun toggle() {
        runOnEdt {
            if (_isFullscreen.value) {
                exitFullscreenOnEdt()
            } else {
                enterFullscreenOnEdt()
            }
        }
    }

    fun exitFullscreen(): Boolean {
        if (!_isFullscreen.value) return false
        runOnEdt { exitFullscreenOnEdt() }
        return true
    }

    fun applyDarkWindowChrome(window: Window) {
        if (!isWindows) return
        runOnEdt {
            runCatching {
                val ptr = Native.getComponentPointer(window) ?: return@runCatching
                val hwnd = WinDef.HWND(ptr)
                val dwm = Dwmapi.INSTANCE ?: return@runCatching
                val darkEnabled = IntByReference(1)
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkEnabled.pointer, 4)
                val captionColor = IntByReference(DWM_DARK_CAPTION_COLOR_BGR)
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_CAPTION_COLOR, captionColor.pointer, 4)
            }
        }
    }

    internal fun stripWindowedStyleFlags(style: Long): Long =
        style and (WS_CAPTION or WS_THICKFRAME or WS_MINIMIZEBOX or WS_MAXIMIZEBOX or WS_SYSMENU).inv()

    internal fun stripWindowedExStyleFlags(exStyle: Long): Long =
        exStyle and (WS_EX_DLGMODALFRAME or WS_EX_WINDOWEDGE or WS_EX_CLIENTEDGE or WS_EX_STATICEDGE).inv()

    private fun enterFullscreenOnEdt() {
        val window = attachedWindow
        if (window == null || !isWindows) {
            fallbackToggle?.invoke()
            _isFullscreen.value = !_isFullscreen.value
            return
        }
        val hwnd = runCatching {
            Native.getComponentPointer(window)?.let { WinDef.HWND(it) }
        }.getOrNull()
        if (hwnd == null) {
            fallbackToggle?.invoke()
            _isFullscreen.value = true
            return
        }

        val user32 = User32.INSTANCE
        val style = user32.GetWindowLongPtr(hwnd, GWL_STYLE).toLong()
        val exStyle = user32.GetWindowLongPtr(hwnd, GWL_EXSTYLE).toLong()
        val placement = WinUser.WINDOWPLACEMENT()
        user32.GetWindowPlacement(hwnd, placement)

        val hMonitor = user32.MonitorFromWindow(hwnd, WinUser.MONITOR_DEFAULTTONEAREST)
        val monitorInfo = WinUser.MONITORINFO()
        if (!user32.GetMonitorInfo(hMonitor, monitorInfo).booleanValue()) {
            fallbackToggle?.invoke()
            _isFullscreen.value = true
            return
        }
        val rc = monitorInfo.rcMonitor
        val width = rc.right - rc.left
        val height = rc.bottom - rc.top
        if (width <= 0 || height <= 0) {
            fallbackToggle?.invoke()
            _isFullscreen.value = true
            return
        }

        savedWindowState = SavedWindowState(
            style = style,
            exStyle = exStyle,
            placement = placement,
        )

        val borderlessStyle = stripWindowedStyleFlags(style)
        val borderlessExStyle = stripWindowedExStyleFlags(exStyle)

        user32.SetWindowLongPtr(hwnd, GWL_STYLE, Pointer.createConstant(borderlessStyle))
        user32.SetWindowLongPtr(hwnd, GWL_EXSTYLE, Pointer.createConstant(borderlessExStyle))
        user32.SetWindowPos(
            hwnd,
            null,
            rc.left,
            rc.top,
            width,
            height,
            SWP_NOZORDER or SWP_NOOWNERZORDER or SWP_FRAMECHANGED or SWP_SHOWWINDOW,
        )
        _isFullscreen.value = true
        window.invalidate()
        window.validate()
        window.repaint()
    }

    private fun exitFullscreenOnEdt() {
        val window = attachedWindow
        val saved = savedWindowState
        if (window == null || !isWindows || saved == null) {
            if (_isFullscreen.value) {
                fallbackToggle?.invoke()
            }
            savedWindowState = null
            _isFullscreen.value = false
            return
        }
        val hwnd = runCatching {
            Native.getComponentPointer(window)?.let { WinDef.HWND(it) }
        }.getOrNull()
        if (hwnd == null) {
            savedWindowState = null
            _isFullscreen.value = false
            return
        }

        val user32 = User32.INSTANCE
        user32.SetWindowLongPtr(hwnd, GWL_STYLE, Pointer.createConstant(saved.style))
        user32.SetWindowLongPtr(hwnd, GWL_EXSTYLE, Pointer.createConstant(saved.exStyle))
        user32.SetWindowPlacement(hwnd, saved.placement)
        user32.SetWindowPos(
            hwnd,
            null,
            0,
            0,
            0,
            0,
            SWP_NOMOVE or SWP_NOSIZE or SWP_NOZORDER or SWP_NOOWNERZORDER or SWP_FRAMECHANGED,
        )
        savedWindowState = null
        _isFullscreen.value = false
        window.invalidate()
        window.validate()
        window.repaint()
    }

    private fun runOnEdt(block: () -> Unit) {
        if (SwingUtilities.isEventDispatchThread()) {
            block()
        } else {
            SwingUtilities.invokeLater(block)
        }
    }
}
