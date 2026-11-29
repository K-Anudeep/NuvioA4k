package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object ProfileStorage {
    private val store = DesktopKeyValueStore.forNamespace("profiles")
    private const val payloadKey = "profiles_payload"

    actual fun loadPayload(): String? = store.getString(payloadKey)

    actual fun savePayload(payload: String) {
        store.putString(payloadKey, payload)
    }
}
