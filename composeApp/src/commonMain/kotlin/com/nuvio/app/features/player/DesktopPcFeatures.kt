package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

internal data class DesktopPlayerShortcutCallbacks(
    val onTogglePlayback: () -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onChangeVolumeBy: (Float) -> Unit,
    val onToggleMute: () -> Unit,
    val onEscape: () -> Unit,
    val isControlsLocked: () -> Boolean,
    val isPlaybackReady: () -> Boolean,
    val isTextInputOverlayOpen: () -> Boolean,
)

internal expect fun registerDesktopPlayerShortcuts(callbacks: DesktopPlayerShortcutCallbacks?)

internal expect fun toggleDesktopFullscreen()

internal expect fun toggleDesktopMute(): PlayerAudioLevel?

internal expect fun Modifier.desktopPlayerHideCursor(hideCursor: Boolean): Modifier

@Composable
internal expect fun rememberDesktopPcDialogOpen(): Boolean

@Composable
internal expect fun DesktopPlayerVolumeControl(onInteraction: () -> Unit)

@Composable
internal expect fun DesktopPlayerFullscreenButton(onInteraction: () -> Unit)

@Composable
internal expect fun DesktopAppearanceDisplaySettings(isTablet: Boolean)

@Composable
internal expect fun DesktopPcVideoSettingsSection(isTablet: Boolean)

@Composable
internal expect fun DesktopPcAudioSettingsSection(isTablet: Boolean)

@Composable
internal expect fun DesktopPlayerPcControlsOverlay(
    controlsVisible: Boolean,
    onInteraction: () -> Unit,
)
