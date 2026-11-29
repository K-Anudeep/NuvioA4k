package com.nuvio.app.features.mdblist

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object PlatformMdbListSyncStorage : MdbListSyncStorage {
    private val store = DesktopKeyValueStore.forNamespace("mdblist_sync")
    private const val keyPrefix = "mdblist_sync_profile_"

    actual override suspend fun load(profileId: Int): String? = store.getString("$keyPrefix$profileId")

    actual override suspend fun save(profileId: Int, payload: String, checkScope: () -> Unit) {
        checkScope()
        store.putString("$keyPrefix$profileId", payload)
    }

    actual override suspend fun remove(profileId: Int, checkScope: () -> Unit) {
        checkScope()
        store.remove("$keyPrefix$profileId")
    }

    actual fun clearAll() {
        store.clear()
    }
}
