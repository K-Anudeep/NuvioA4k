package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopAppPaths
import java.io.File

internal actual fun applyExoPlayerNativeMemory(enabled: Boolean) {
    // Desktop uses libmpv; ExoPlayer native memory is an Android-only setting.
}

internal actual fun isExoNativeMemorySupported(): Boolean = false

internal actual fun exoNativeMemoryInfo(): ExoNativeMemoryInfo? = null

internal actual fun playbackCacheUsableSpaceBytes(): Long {
    val dir: File = DesktopAppPaths.cacheDir
    return runCatching { dir.usableSpace }.getOrDefault(0L)
}
