package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object StreamLinkCacheStorage {
    private val store = DesktopKeyValueStore.forNamespace("stream_link_cache")
    private const val keyPrefix = "stream_link_cache_"

    actual fun loadEntry(hashedKey: String): String? =
        store.getString(ProfileScopedKey.of("$keyPrefix$hashedKey"))

    actual fun saveEntry(hashedKey: String, payload: String) {
        store.putString(ProfileScopedKey.of("$keyPrefix$hashedKey"), payload)
    }

    actual fun removeEntry(hashedKey: String) {
        store.remove(ProfileScopedKey.of("$keyPrefix$hashedKey"))
    }
}
