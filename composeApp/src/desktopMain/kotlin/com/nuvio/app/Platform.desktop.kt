package com.nuvio.app

class DesktopPlatform : Platform {
    override val name: String = buildString {
        append("Desktop (")
        append(System.getProperty("os.name") ?: "Desktop")
        val version = System.getProperty("os.version")
        if (!version.isNullOrBlank()) {
            append(' ')
            append(version)
        }
        append(')')
    }
}

actual fun getPlatform(): Platform = DesktopPlatform()

internal actual val isIos: Boolean = false

internal actual val isDesktop: Boolean = true

internal actual val supportsPosterNavigationMotion: Boolean = false
