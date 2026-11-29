package com.nuvio.app.features.details

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object MetaScreenSettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("meta_screen_settings")
    private const val payloadKey = "meta_screen_settings_payload"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(payloadKey))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(payloadKey), payload)
    }
}
