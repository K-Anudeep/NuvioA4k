package com.nuvio.app.features.library

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object LibraryStorage {
    private val store = DesktopKeyValueStore.forNamespace("library")
    private const val payloadKeyPrefix = "library_payload_"

    actual fun loadPayload(profileId: Int): String? = store.getString("$payloadKeyPrefix$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("$payloadKeyPrefix$profileId", payload)
    }
}
