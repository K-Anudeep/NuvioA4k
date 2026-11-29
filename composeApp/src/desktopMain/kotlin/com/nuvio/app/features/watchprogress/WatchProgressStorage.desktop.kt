package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object WatchProgressStorage {
    private val store = DesktopKeyValueStore.forNamespace("watch_progress")
    private const val keyPrefix = "watch_progress_payload_"

    actual fun loadPayload(profileId: Int): String? =
        store.getString("$keyPrefix$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("$keyPrefix$profileId", payload)
    }
}
