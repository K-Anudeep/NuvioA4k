package com.nuvio.app.features.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun LockPlayerToLandscape() {
    // Desktop windows are landscape/resizable; no orientation lock needed.
}

@Composable
actual fun FullscreenPlayerDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
actual fun HidePlayerSystemBars() {
    // No mobile system bars on desktop.
}

@Composable
actual fun EnterImmersivePlayerMode(keepScreenAwake: Boolean) {
    DisposableEffect(keepScreenAwake) {
        if (keepScreenAwake) {
            DesktopScreenAwake.acquire()
        }
        onDispose {
            if (keepScreenAwake) {
                DesktopScreenAwake.release()
            }
        }
    }
}

@Composable
actual fun ManagePlayerPictureInPicture(
    isPlaying: Boolean,
    videoSize: IntSize,
) {
    // Picture-in-Picture is not used on desktop.
}

@Composable
actual fun rememberIsInPictureInPicture(): Boolean = false

@Composable
internal actual fun rememberAudioOutputKey(enabled: Boolean): String? {
    if (!enabled) return null
    val audioSettings by DesktopAudioPassthrough.settings.collectAsState()
    return audioSettings.outputDevice.ifBlank { "wasapi:default" }
}

@Composable
internal actual fun rememberPlatformPlayerGestureController(): PlayerGestureController? =
    remember {
        object : PlayerGestureController {
            override fun currentBrightness(): Float? = null
            override fun setBrightness(level: Float): Float? = null
            override fun currentVolume(): PlayerAudioLevel? = DesktopActiveMpvAudio.currentVolume()
            override fun setVolume(level: Float): PlayerAudioLevel? = DesktopActiveMpvAudio.setVolume(level)
        }
    }
