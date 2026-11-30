package com.nuvio.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import javax.swing.SwingUtilities
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.nuvio.app.core.deeplink.DesktopDeepLinkHandler
import com.nuvio.app.core.deeplink.handleAppUrl
import com.nuvio.app.core.ui.DesktopDisplaySettings
import com.nuvio.app.core.ui.DesktopNavigationShortcuts
import com.nuvio.app.core.window.DesktopAppFullscreen
import com.nuvio.app.features.player.DesktopAnime4kPreset
import com.nuvio.app.features.player.DesktopAnime4kState
import com.nuvio.app.features.player.DesktopAnime4kTier
import com.nuvio.app.features.player.DesktopPlayerShortcutRegistry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_icon_original
import org.jetbrains.compose.resources.painterResource

object DesktopKeyboardShortcuts {
    private val _anime4kPresetRequests = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val anime4kPresetRequests: SharedFlow<Int> = _anime4kPresetRequests.asSharedFlow()

    internal fun dispatchAnime4kPreset(preset: Int) {
        _anime4kPresetRequests.tryEmit(preset)
        val tier = DesktopAnime4kState.config.value.tier
        val target = when (preset) {
            0 -> DesktopAnime4kPreset.Off
            1 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeAHq else DesktopAnime4kPreset.ModeAFast
            2 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeBHq else DesktopAnime4kPreset.ModeBFast
            3 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeCHq else DesktopAnime4kPreset.ModeCFast
            4 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeAAHq else DesktopAnime4kPreset.ModeAAFast
            5 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeBBHq else DesktopAnime4kPreset.ModeBBFast
            6 -> if (tier == DesktopAnime4kTier.Hq) DesktopAnime4kPreset.ModeCAHq else DesktopAnime4kPreset.ModeCAFast
            else -> null
        }
        if (target != null) {
            DesktopAnime4kState.setActivePreset(target)
        }
    }
}

fun main(args: Array<String>) {
    if (DesktopDeepLinkHandler.tryForwardToRunningInstance(args)) {
        return
    }
    val initialDeepLink = DesktopDeepLinkHandler.extractInitialDeepLink(args)

    application {
    val windowState = rememberWindowState(
        width = 1440.dp,
        height = 900.dp,
        position = WindowPosition(Alignment.Center),
    )

    Window(
        onCloseRequest = ::exitApplication,
        title = "NuvioA4k - Windows",
        icon = painterResource(Res.drawable.app_icon_original),
        state = windowState,
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown) return@Window false

            if (event.key == Key.F11) {
                DesktopAppFullscreen.toggle()
                return@Window true
            }

            if (event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                if (DesktopPlayerShortcutRegistry.active == null) {
                    if (event.key == Key.K) {
                        DesktopNavigationShortcuts.requestTab(AppScreenTab.Search)
                        return@Window true
                    }
                    val tabRequest = when (event.key) {
                        Key.One, Key.NumPad1 -> AppScreenTab.Home
                        Key.Two, Key.NumPad2 -> AppScreenTab.Search
                        Key.Three, Key.NumPad3 -> AppScreenTab.Library
                        Key.Four, Key.NumPad4 -> AppScreenTab.Settings
                        else -> null
                    }
                    if (tabRequest != null && !event.isShiftPressed) {
                        DesktopNavigationShortcuts.requestTab(tabRequest)
                        return@Window true
                    }
                }

                val preset = when (event.key) {
                    Key.Zero, Key.NumPad0 -> 0
                    Key.One, Key.NumPad1 -> 1
                    Key.Two, Key.NumPad2 -> 2
                    Key.Three, Key.NumPad3 -> 3
                    Key.Four, Key.NumPad4 -> 4
                    Key.Five, Key.NumPad5 -> 5
                    Key.Six, Key.NumPad6 -> 6
                    else -> null
                }
                if (preset != null) {
                    DesktopKeyboardShortcuts.dispatchAnime4kPreset(preset)
                    return@Window true
                }
            }

            val playerCallbacks = DesktopPlayerShortcutRegistry.active
            if (playerCallbacks != null) {
                if (event.key == Key.Escape) {
                    if (DesktopAppFullscreen.exitFullscreen()) {
                        return@Window true
                    }
                    if (!playerCallbacks.isControlsLocked()) {
                        playerCallbacks.onEscape()
                        return@Window true
                    }
                    return@Window false
                }

                if (!playerCallbacks.isControlsLocked() &&
                    !playerCallbacks.isTextInputOverlayOpen() &&
                    !event.isCtrlPressed &&
                    !event.isAltPressed &&
                    !event.isMetaPressed
                ) {
                    when (event.key) {
                        Key.Spacebar, Key.K -> {
                            playerCallbacks.onTogglePlayback()
                            return@Window true
                        }
                        Key.DirectionLeft, Key.J -> {
                            playerCallbacks.onSeekBy(if (event.isShiftPressed) -30_000L else -10_000L)
                            return@Window true
                        }
                        Key.DirectionRight, Key.L -> {
                            playerCallbacks.onSeekBy(if (event.isShiftPressed) 30_000L else 10_000L)
                            return@Window true
                        }
                        Key.DirectionUp -> {
                            playerCallbacks.onChangeVolumeBy(0.05f)
                            return@Window true
                        }
                        Key.DirectionDown -> {
                            playerCallbacks.onChangeVolumeBy(-0.05f)
                            return@Window true
                        }
                        Key.M -> {
                            playerCallbacks.onToggleMute()
                            return@Window true
                        }
                        Key.F -> {
                            DesktopAppFullscreen.toggle()
                            return@Window true
                        }
                        else -> Unit
                    }
                }
            } else if (event.key == Key.Escape && DesktopAppFullscreen.exitFullscreen()) {
                return@Window true
            }

            false
        },
    ) {
        DisposableEffect(window) {
            DesktopAppFullscreen.applyDarkWindowChrome(window)
            DesktopDeepLinkHandler.registerWindowsProtocolIfPackaged()
            DesktopDeepLinkHandler.startListener { url ->
                handleAppUrl(url)
                SwingUtilities.invokeLater {
                    if (window is java.awt.Frame) {
                        window.extendedState = window.extendedState and java.awt.Frame.ICONIFIED.inv()
                    }
                    window.toFront()
                    window.requestFocus()
                }
            }
            DesktopAppFullscreen.attach(window) {
                val targetFullscreen = if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) {
                    WindowPlacement.Maximized
                } else {
                    WindowPlacement.Fullscreen
                }
                windowState.placement = if (windowState.placement == targetFullscreen) {
                    WindowPlacement.Floating
                } else {
                    targetFullscreen
                }
            }
            onDispose {
                DesktopAppFullscreen.detach(window)
            }
        }

        LaunchedEffect(initialDeepLink) {
            initialDeepLink?.let(::handleAppUrl)
        }

        val uiScale by DesktopDisplaySettings.uiScale.collectAsState()
        val baseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = baseDensity.density * uiScale,
                fontScale = baseDensity.fontScale,
            ),
        ) {
            App()
        }
    }
    }
}
