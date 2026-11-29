package com.nuvio.app.core.sync

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal actual object AppForegroundMonitor {
    private val visibility = MutableStateFlow(AppVisibility.Foreground)

    actual fun events(): Flow<AppVisibility> = visibility.asStateFlow()

    internal fun setForeground(isForeground: Boolean) {
        visibility.value = if (isForeground) AppVisibility.Foreground else AppVisibility.Background
    }
}
