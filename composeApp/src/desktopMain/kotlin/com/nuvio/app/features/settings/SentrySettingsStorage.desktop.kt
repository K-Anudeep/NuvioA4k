package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object SentrySettingsPlatform {
    actual val crashReportsSupported: Boolean = false
}

internal actual object SentrySettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("sentry_settings")
    private const val enabledKey = "sentry_enabled"

    actual fun loadEnabled(): Boolean? =
        store.getString(enabledKey)?.toBooleanStrictOrNull()

    actual fun saveEnabled(enabled: Boolean) {
        store.putBoolean(enabledKey, enabled)
    }
}
