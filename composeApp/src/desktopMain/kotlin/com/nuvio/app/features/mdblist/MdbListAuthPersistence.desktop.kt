package com.nuvio.app.features.mdblist

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object PlatformMdbListAuthPersistence : MdbListAuthPersistence {
    private val store = DesktopKeyValueStore.forNamespace("mdblist_auth")
    private const val keyPrefix = "mdblist_auth_profile_"

    actual override fun read(profileId: Int): String? = store.getString("$keyPrefix$profileId")

    actual override fun write(profileId: Int, value: String?) {
        val key = "$keyPrefix$profileId"
        if (value == null) {
            store.remove(key)
        } else {
            store.putString(key, value)
        }
    }

    actual override fun clear() {
        store.clear()
    }
}
