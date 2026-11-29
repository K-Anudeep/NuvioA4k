package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object BingeGroupCacheStorage {
    private val store = DesktopKeyValueStore.forNamespace("binge_group_cache")
    private const val keyPrefix = "binge_group_cache_"

    actual fun load(hashedKey: String): String? =
        store.getString(ProfileScopedKey.of("$keyPrefix$hashedKey"))

    actual fun save(hashedKey: String, value: String) {
        store.putString(ProfileScopedKey.of("$keyPrefix$hashedKey"), value)
    }

    actual fun remove(hashedKey: String) {
        store.remove(ProfileScopedKey.of("$keyPrefix$hashedKey"))
    }
}
