package com.nuvio.app.features.watched

import com.nuvio.app.core.storage.DesktopKeyValueStore

actual object WatchedStorage {
    private val store = DesktopKeyValueStore.forNamespace("watched")
    private const val keyPrefix = "watched_payload_"

    actual fun loadPayload(profileId: Int): String? =
        store.getString("$keyPrefix$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("$keyPrefix$profileId", payload)
    }
}
