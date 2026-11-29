package com.nuvio.app.features.collection

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object CollectionStorage {
    private val store = DesktopKeyValueStore.forNamespace("collections")
    private const val payloadKey = "collections_payload"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(payloadKey))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(payloadKey), payload)
    }
}
