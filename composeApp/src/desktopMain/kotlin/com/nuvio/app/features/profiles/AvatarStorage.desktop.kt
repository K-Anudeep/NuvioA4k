package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object AvatarStorage {
    private val store = DesktopKeyValueStore.forNamespace("avatars")
    private const val payloadKey = "avatars_payload"

    actual fun loadPayload(): String? = store.getString(payloadKey)

    actual fun savePayload(payload: String) {
        store.putString(payloadKey, payload)
    }
}
