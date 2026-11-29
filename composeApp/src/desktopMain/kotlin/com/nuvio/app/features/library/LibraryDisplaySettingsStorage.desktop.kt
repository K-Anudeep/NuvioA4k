package com.nuvio.app.features.library

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object LibraryDisplaySettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("library_display_settings")
    private const val payloadKey = "library_display_settings_payload"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(payloadKey))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(payloadKey), payload)
    }
}
