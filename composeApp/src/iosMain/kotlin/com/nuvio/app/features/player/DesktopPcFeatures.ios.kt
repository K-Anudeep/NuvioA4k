package com.nuvio.app.features.player

import androidx.compose.runtime.Composable

internal actual fun registerDesktopPlayerShortcuts(callbacks: DesktopPlayerShortcutCallbacks?) {}

internal actual fun toggleDesktopFullscreen() {}

internal actual fun toggleDesktopMute(): PlayerAudioLevel? = null

@Composable
internal actual fun DesktopPlayerVolumeControl(onInteraction: () -> Unit) {}

@Composable
internal actual fun DesktopPlayerFullscreenButton(onInteraction: () -> Unit) {}

@Composable
internal actual fun DesktopAppearanceDisplaySettings(isTablet: Boolean) {}

@Composable
internal actual fun DesktopPcVideoSettingsSection(isTablet: Boolean) {}

@Composable
internal actual fun DesktopPcAudioSettingsSection(isTablet: Boolean) {}

@Composable
internal actual fun DesktopPlayerPcControlsOverlay(
    controlsVisible: Boolean,
    onInteraction: () -> Unit,
) {}
