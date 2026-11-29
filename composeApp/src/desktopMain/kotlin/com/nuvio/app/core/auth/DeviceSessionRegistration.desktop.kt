package com.nuvio.app.core.auth

import java.net.InetAddress

internal actual fun currentDeviceClientMetadata(): DeviceClientMetadata {
    val hostName = runCatching { InetAddress.getLocalHost().hostName }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() }
        ?: "Windows Desktop"

    val osName = System.getProperty("os.name")?.lowercase().orEmpty()
    val platform = when {
        osName.contains("win") -> "windows"
        osName.contains("mac") -> "macos"
        else -> "linux"
    }

    return DeviceClientMetadata(
        deviceName = hostName,
        platform = platform,
    )
}
