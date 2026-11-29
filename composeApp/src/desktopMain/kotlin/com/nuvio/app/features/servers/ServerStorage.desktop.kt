package com.nuvio.app.features.servers

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object ServerStorage {
    private val store = DesktopKeyValueStore.forNamespace("servers")

    actual fun read(key: String): String? = store.getString(key)

    actual fun write(key: String, value: String?) {
        if (value == null) {
            store.remove(key)
        } else {
            store.putString(key, value)
        }
    }

    actual fun clear() {
        store.clear()
    }
}
