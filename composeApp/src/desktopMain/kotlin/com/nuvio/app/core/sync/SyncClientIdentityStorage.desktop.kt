package com.nuvio.app.core.sync

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object SyncClientIdentityStorage {
    private const val KEY_CLIENT_ID = "sync_client_id"
    private val store = DesktopKeyValueStore.forNamespace("sync_identity")

    actual fun loadClientId(): String? =
        store.getString(KEY_CLIENT_ID)

    actual fun saveClientId(clientId: String) {
        store.putString(KEY_CLIENT_ID, clientId)
    }
}
