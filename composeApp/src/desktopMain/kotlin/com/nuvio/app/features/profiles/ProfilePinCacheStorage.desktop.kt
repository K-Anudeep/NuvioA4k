package com.nuvio.app.features.profiles

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object ProfilePinCacheStorage {
    private val store = DesktopKeyValueStore.forNamespace("profile_pin_cache")

    actual fun loadPayload(profileIndex: Int): String? =
        store.getString(payloadKey(profileIndex))

    actual fun savePayload(profileIndex: Int, payload: String) {
        store.putString(payloadKey(profileIndex), payload)
    }

    actual fun removePayload(profileIndex: Int) {
        store.remove(payloadKey(profileIndex))
    }

    private fun payloadKey(profileIndex: Int): String = "profile_pin_cache_$profileIndex"
}
