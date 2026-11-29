package com.nuvio.app.features.search

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object SearchHistoryStorage {
    private val store = DesktopKeyValueStore.forNamespace("search_history")
    private const val payloadKey = "search_history_payload"
    private const val enabledKey = "search_history_enabled"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(payloadKey))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(payloadKey), payload)
    }

    actual fun loadEnabled(): Boolean? =
        store.getString(ProfileScopedKey.of(enabledKey))?.toBooleanStrictOrNull()

    actual fun saveEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(enabledKey), enabled)
    }
}
